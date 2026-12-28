package com.example.data.ai

import android.util.Log
import com.example.browser.DomInspector
import com.google.firebase.Firebase
import com.google.firebase.ai.GenerativeModel
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.QuotaExceededException
import com.google.firebase.ai.type.RequestTimeoutException
import com.google.firebase.ai.type.Schema
import com.google.firebase.ai.type.ServerException
import com.google.firebase.ai.type.ThinkingLevel
import com.google.firebase.ai.type.content
import com.google.firebase.ai.type.generationConfig
import com.google.firebase.ai.type.thinkingConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withTimeout
import org.json.JSONObject

private const val TAG = "AutomationAgent"
private const val PRIMARY_MODEL = "gemini-4-hydrogen"
private const val FALLBACK_MODEL = "gemini-3.5-flash-lite"
private const val PRIMARY_TIMEOUT_MS = 25_000L
private const val FALLBACK_TIMEOUT_MS = 35_000L

private val TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:429|503|504)\\b")
private val NON_TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:400|401|403)\\b")
private val TRANSIENT_SERVER_ERROR_PHRASES = listOf(
    "unavailable",
    "overloaded",
    "high demand",
    "resource exhausted",
    "resource_exhausted",
    "quota",
    "rate limit",
    "too many requests",
    "deadline exceeded",
)

private const val AGENT_SYSTEM_PROMPT = """
You are PilotTab, a precise, security-first Chrome-style browser automation agent.
Given a sanitized DOM snapshot of the currently open webpage and the user's task goal, return a minimal, ordered list of executable browser actions using the EXACT CSS selectors provided in INTERACTIVE_ELEMENTS.

Security rules (mandatory):
1. NEVER target selectors marked "[REDACTED]" or attempt to fill password, payment, CVV, token, or secret fields.
2. Mark any final submit, grade, purchase, send, delete, transfer, or account-modifying action with "sensitive": true so the user's security gate pauses for explicit confirmation.
3. For assessments and quizzes, read the visible question text carefully, reason accurately, and choose the correct answers for radio/checkbox/select/text inputs.
4. For SELECT actions, set "value" to an exact option text from the element's options list.
5. For CLICK, CHECK, UNCHECK, SCROLL_DOWN, SCROLL_UP, WAIT, EXTRACT_TEXT, set "value" to "".
6. Keep selectors verbatim from the DOM snapshot. Do not invent selectors.
7. Provide a brief, clear "reason" for each action so the user can audit every step.
"""

class AutomationAgent {

    private val actionItemSchema = Schema.obj(
        properties = mapOf(
            "type" to Schema.enumeration(
                values = ActionType.entries.map { it.wireName },
                description = "Browser action type to execute"
            ),
            "selector" to Schema.string(
                description = "Exact CSS selector from INTERACTIVE_ELEMENTS, or empty for SCROLL/WAIT"
            ),
            "value" to Schema.string(
                description = "Text to type or exact option text to select, otherwise empty string"
            ),
            "reason" to Schema.string(
                description = "Short explanation of why this step helps accomplish the goal"
            ),
            "sensitive" to Schema.boolean(
                description = "True for final submissions, grading, deletes, sends, or high-impact clicks"
            )
        )
    )

    private val planSchema = Schema.obj(
        properties = mapOf(
            "summary" to Schema.string(
                description = "Concise 1-2 sentence summary of the automation plan"
            ),
            "actions" to Schema.array(
                items = actionItemSchema,
                description = "Ordered sequence of browser automation actions"
            )
        )
    )

    private fun buildModel(modelName: String, level: ThinkingLevel): GenerativeModel {
        return Firebase.ai.generativeModel(
            modelName = modelName,
            systemInstruction = content { text(AGENT_SYSTEM_PROMPT) },
            generationConfig = generationConfig {
                responseMimeType = "application/json"
                responseSchema = planSchema
                maxOutputTokens = 4096
                thinkingConfig = thinkingConfig {
                    thinkingLevel = level
                }
            }
        )
    }

    private val primaryModel by lazy {
        // gemini-4-hydrogen defaults to HIGH and rejects MINIMAL with HTTP 400.
        buildModel(modelName = PRIMARY_MODEL, level = ThinkingLevel.LOW)
    }

    private val fallbackModel by lazy {
        buildModel(modelName = FALLBACK_MODEL, level = ThinkingLevel.MINIMAL)
    }

    private fun isTransientAiFailure(e: Exception): Boolean {
        if (e is RequestTimeoutException || e is QuotaExceededException) {
            return true
        }
        if (e is ServerException) {
            val message = e.message.orEmpty().lowercase()
            if ("app check" in message || NON_TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message)) {
                return false
            }
            return TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message) ||
                TRANSIENT_SERVER_ERROR_PHRASES.any { phrase -> phrase in message }
        }
        return false
    }

    suspend fun generatePlan(
        goal: String,
        snapshot: DomSnapshot,
        profile: AutofillProfile,
        onStreamProgress: (Int) -> Unit = {}
    ): ActionPlan {
        val profileBlock = buildString {
            if (profile.displayName.isNotBlank() || profile.email.isNotBlank() ||
                profile.organization.isNotBlank() || profile.roleTitle.isNotBlank()
            ) {
                appendLine("USER_NON_SENSITIVE_PROFILE:")
                if (profile.displayName.isNotBlank()) appendLine("- Name: ${profile.displayName}")
                if (profile.email.isNotBlank()) appendLine("- Email: ${profile.email}")
                if (profile.organization.isNotBlank()) appendLine("- Organization: ${profile.organization}")
                if (profile.roleTitle.isNotBlank()) appendLine("- Role: ${profile.roleTitle}")
            }
        }

        val prompt = buildString {
            appendLine("USER_GOAL: ${goal.trim()}")
            if (profileBlock.isNotBlank()) {
                appendLine()
                append(profileBlock)
            }
            appendLine()
            appendLine("DOM_SNAPSHOT:")
            append(DomInspector.summarizeSnapshotForPrompt(snapshot))
        }

        val (rawJson, modelUsed) = executeWithFallback(prompt, onStreamProgress)
        if (rawJson.isBlank()) {
            throw IllegalStateException("AI returned an empty automation plan.")
        }

        val json = JSONObject(rawJson)
        val summary = json.optString("summary", "Generated automation plan.")
        val actionsArr = json.optJSONArray("actions")
        val actions = buildList {
            if (actionsArr != null) {
                for (i in 0 until actionsArr.length()) {
                    val obj = actionsArr.getJSONObject(i)
                    val selector = obj.optString("selector", "").trim()
                    if (selector == "[REDACTED]") continue
                    add(
                        PlannedAction(
                            type = ActionType.fromWire(obj.optString("type", "WAIT")),
                            selector = selector,
                            value = obj.optString("value", ""),
                            reason = obj.optString("reason", "Execute step ${i + 1}"),
                            sensitive = obj.optBoolean("sensitive", false)
                        )
                    )
                }
            }
        }

        return ActionPlan(
            goal = goal.trim(),
            summary = summary,
            actions = actions,
            modelUsed = modelUsed
        )
    }

    private suspend fun executeWithFallback(
        prompt: String,
        onStreamProgress: (Int) -> Unit
    ): Pair<String, String> {
        try {
            val text = withTimeout(PRIMARY_TIMEOUT_MS) {
                streamModelText(primaryModel, prompt, onStreamProgress)
            }
            return text to PRIMARY_MODEL
        } catch (e: TimeoutCancellationException) {
            currentCoroutineContext().ensureActive()
            Log.w(TAG, "Primary model timed out after ${PRIMARY_TIMEOUT_MS}ms; falling back", e)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (!isTransientAiFailure(e)) {
                throw e
            }
            Log.w(TAG, "Primary model hit transient error; falling back to $FALLBACK_MODEL", e)
        }

        val fallbackText = withTimeout(FALLBACK_TIMEOUT_MS) {
            streamModelText(fallbackModel, prompt, onStreamProgress)
        }
        return fallbackText to FALLBACK_MODEL
    }

    private suspend fun streamModelText(
        model: GenerativeModel,
        prompt: String,
        onStreamProgress: (Int) -> Unit
    ): String {
        val buffer = StringBuilder()
        model.generateContentStream(prompt).collect { chunk ->
            val delta = chunk.text
            if (!delta.isNullOrEmpty()) {
                buffer.append(delta)
                onStreamProgress(buffer.length)
            }
        }
        return buffer.toString()
    }
}
