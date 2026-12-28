package com.example.data.ai

import java.util.UUID

enum class ActionType(val wireName: String, val displayLabel: String) {
    CLICK("CLICK", "Click"),
    TYPE("TYPE", "Type"),
    SELECT("SELECT", "Select"),
    CHECK("CHECK", "Check"),
    UNCHECK("UNCHECK", "Uncheck"),
    SCROLL_DOWN("SCROLL_DOWN", "Scroll Down"),
    SCROLL_UP("SCROLL_UP", "Scroll Up"),
    WAIT("WAIT", "Wait"),
    EXTRACT_TEXT("EXTRACT_TEXT", "Extract");

    companion object {
        fun fromWire(value: String): ActionType {
            return entries.firstOrNull { it.wireName.equals(value.trim(), ignoreCase = true) } ?: WAIT
        }
    }
}

enum class ActionStatus {
    PENDING, RUNNING, DONE, SKIPPED, FAILED, AWAITING_APPROVAL
}

data class DomElement(
    val index: Int,
    val tag: String,
    val type: String,
    val selector: String,
    val label: String,
    val value: String,
    val placeholder: String,
    val checked: Boolean,
    val options: List<String>,
    val sensitiveBlocked: Boolean
)

data class DomSnapshot(
    val title: String,
    val url: String,
    val domain: String,
    val headings: List<String>,
    val visibleText: String,
    val elements: List<DomElement>,
    val redactedCount: Int,
    val piiRedacted: Boolean,
    val capturedAt: Long = System.currentTimeMillis()
)

data class PlannedAction(
    val id: String = UUID.randomUUID().toString(),
    val type: ActionType,
    val selector: String,
    val value: String,
    val reason: String,
    val sensitive: Boolean,
    val status: ActionStatus = ActionStatus.PENDING,
    val resultNote: String = ""
)

data class ActionPlan(
    val goal: String,
    val summary: String,
    val actions: List<PlannedAction>,
    val generatedAt: Long = System.currentTimeMillis(),
    val modelUsed: String = ""
)

data class ExecutionLogEntry(
    val id: String = UUID.randomUUID().toString(),
    val timestamp: Long = System.currentTimeMillis(),
    val level: LogLevel,
    val message: String
)

enum class LogLevel {
    INFO, ACTION, SUCCESS, WARN, ERROR, SECURITY
}

enum class SecurityMode(val label: String, val subtitle: String) {
    ASK_EVERY_STEP(
        "Ask Every Step",
        "Pause and request explicit approval before running each website action."
    ),
    AUTO_SAFE_PAUSE_SENSITIVE(
        "Auto Safe + Gate Sensitive",
        "Run low-risk clicks and fills automatically; pause before submits or sensitive steps."
    ),
    INSPECT_ONLY(
        "Inspect Only (Read-Only)",
        "Scan pages and generate plans without executing any DOM changes."
    )
}

enum class PracticePageType(val url: String, val title: String, val subtitle: String) {
    HOME(
        "https://lab.pilottab.internal/home",
        "PilotTab Home",
        "Launch pad & practice sandbox"
    ),
    QUIZ(
        "https://lab.pilottab.internal/quiz",
        "Security Assessment Lab",
        "5-question interactive graded quiz"
    ),
    FORM(
        "https://lab.pilottab.internal/form",
        "Access Request Form",
        "Onboarding form with protected password field"
    ),
    TASKS(
        "https://lab.pilottab.internal/tasks",
        "Operations Checklist",
        "Filterable task board with live progress"
    )
}

data class BrowserTab(
    val id: String = UUID.randomUUID().toString(),
    val title: String = PracticePageType.HOME.title,
    val url: String = PracticePageType.HOME.url,
    val isPrivate: Boolean = false,
    val isLoading: Boolean = false,
    val progress: Int = 0,
    val canGoBack: Boolean = false,
    val canGoForward: Boolean = false
)

data class SiteSecurityInfo(
    val url: String,
    val domain: String,
    val isHttps: Boolean,
    val isLocalSandbox: Boolean,
    val isTrustedForAutomation: Boolean,
    val isPrivateSession: Boolean,
    val redactedFieldCount: Int
)

data class AutofillProfile(
    val displayName: String = "",
    val email: String = "",
    val organization: String = "",
    val roleTitle: String = ""
)

data class SavedWorkflowStep(
    val type: ActionType,
    val selector: String,
    val value: String,
    val reason: String,
    val sensitive: Boolean
)
