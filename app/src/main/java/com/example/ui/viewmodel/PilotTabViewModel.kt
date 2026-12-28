package com.example.ui.viewmodel

import android.util.Log
import android.webkit.CookieManager
import android.webkit.WebStorage
import android.webkit.WebView
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.browser.DomActionResult
import com.example.browser.DomInspector
import com.example.browser.PracticeLabPages
import com.example.data.AppContainer
import com.example.data.ai.ActionPlan
import com.example.data.ai.ActionStatus
import com.example.data.ai.ActionType
import com.example.data.ai.AutofillProfile
import com.example.data.ai.BrowserTab
import com.example.data.ai.DomSnapshot
import com.example.data.ai.ExecutionLogEntry
import com.example.data.ai.LogLevel
import com.example.data.ai.PlannedAction
import com.example.data.ai.PracticePageType
import com.example.data.ai.SavedWorkflowStep
import com.example.data.ai.SecurityMode
import com.example.data.ai.SiteSecurityInfo
import com.example.data.local.AuditLogEntity
import com.example.data.local.BookmarkEntity
import com.example.data.local.HistoryEntity
import com.example.data.local.PilotTabDatabase
import com.example.data.local.SecuritySettings
import com.example.data.local.TrustedDomainEntity
import com.example.data.local.WorkflowEntity
import com.example.ui.theme.ThemeMode
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Job
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlin.coroutines.resume

private const val TAG = "PilotTabViewModel"

enum class AppDestination {
    BROWSER, AUTOMATE, WORKFLOWS, SECURITY
}

sealed interface PlanUiState {
    data object Idle : PlanUiState
    data class Scanning(val message: String) : PlanUiState
    data class Generating(val bytesReceived: Int) : PlanUiState
    data class Ready(val plan: ActionPlan) : PlanUiState
    data class Error(val message: String) : PlanUiState
}

data class PendingDomainApproval(
    val domain: String,
    val url: String,
    val onApproved: () -> Unit
)

data class PendingActionApproval(
    val action: PlannedAction,
    val domain: String,
    val isSensitiveGate: Boolean
)

data class PilotTabUiState(
    val activeDestination: AppDestination = AppDestination.BROWSER,
    val tabs: List<BrowserTab> = listOf(BrowserTab()),
    val activeTabId: String = "",
    val omniboxText: String = PracticePageType.HOME.url,
    val isUnlocked: Boolean = true,
    val pinCheckInitialized: Boolean = false,
    val latestSnapshot: DomSnapshot? = null,
    val planState: PlanUiState = PlanUiState.Idle,
    val goalInput: String = "",
    val isExecutingPlan: Boolean = false,
    val executionLogs: List<ExecutionLogEntry> = emptyList(),
    val pendingDomainApproval: PendingDomainApproval? = null,
    val pendingActionApproval: PendingActionApproval? = null,
    val securitySettings: SecuritySettings = SecuritySettings(),
    val bookmarks: List<BookmarkEntity> = emptyList(),
    val history: List<HistoryEntity> = emptyList(),
    val workflows: List<WorkflowEntity> = emptyList(),
    val trustedDomains: List<TrustedDomainEntity> = emptyList(),
    val auditLogs: List<AuditLogEntity> = emptyList()
) {
    val activeTab: BrowserTab
        get() = tabs.firstOrNull { it.id == activeTabId } ?: tabs.first()

    val isCurrentBookmarked: Boolean
        get() = bookmarks.any { it.url == activeTab.url }

    val currentSiteSecurity: SiteSecurityInfo
        get() {
            val url = activeTab.url
            val domain = DomInspector.extractDomain(url)
            val isSandbox = DomInspector.isLocalSandbox(url)
            val isHttps = url.startsWith("https://", ignoreCase = true) || isSandbox
            val trusted = isSandbox || trustedDomains.any { it.domain.equals(domain, ignoreCase = true) }
            val redacted = if (latestSnapshot?.url == url) latestSnapshot?.redactedCount ?: 0 else 0
            return SiteSecurityInfo(
                url = url,
                domain = domain.ifBlank { "local" },
                isHttps = isHttps,
                isLocalSandbox = isSandbox,
                isTrustedForAutomation = trusted,
                isPrivateSession = activeTab.isPrivate,
                redactedFieldCount = redacted
            )
        }
}

class PilotTabViewModel(
    private val container: AppContainer
) : ViewModel() {

    private val initialTab = BrowserTab()
    private val _state = MutableStateFlow(
        PilotTabUiState(
            tabs = listOf(initialTab),
            activeTabId = initialTab.id,
            omniboxText = initialTab.url
        )
    )

    val uiState: StateFlow<PilotTabUiState> = combine(
        _state,
        container.securityPreferences.settingsFlow,
        container.dao.observeBookmarks(),
        container.dao.observeHistory(),
        combine(
            container.dao.observeWorkflows(),
            container.dao.observeTrustedDomains(),
            container.dao.observeAuditLogs()
        ) { wf, td, logs -> Triple(wf, td, logs) }
    ) { local, settings, bookmarks, history, triple ->
        val initialized = local.pinCheckInitialized
        val unlocked = if (!initialized) {
            !settings.pinLockEnabled
        } else {
            local.isUnlocked
        }
        local.copy(
            securitySettings = settings,
            isUnlocked = unlocked,
            pinCheckInitialized = true,
            bookmarks = bookmarks,
            history = history,
            workflows = triple.first,
            trustedDomains = triple.second,
            auditLogs = triple.third
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = _state.value
    )

    private val _snackbar = MutableSharedFlow<String>(extraBufferCapacity = 4)
    val snackbar = _snackbar.asSharedFlow()

    /** Weakly tracked active WebView instance managed by BrowserScreen. */
    @Volatile
    private var activeWebView: WebView? = null

    /** Callback so BrowserScreen loads a URL/HTML on the currently active tab's WebView. */
    private var executionJob: Job? = null
    private var approvalDeferred: CompletableDeferred<Boolean>? = null

    private val _navRequest = MutableSharedFlow<Pair<String, String>>(extraBufferCapacity = 4)
    /** Emits (tabId, url) whenever ViewModel initiates navigation. */
    val navRequest = _navRequest.asSharedFlow()

    fun attachWebView(webView: WebView?) {
        activeWebView = webView
    }

    fun navigateToDestination(destination: AppDestination) {
        _state.update { it.copy(activeDestination = destination) }
    }

    fun updateOmniboxText(text: String) {
        _state.update { it.copy(omniboxText = text) }
    }

    fun submitOmnibox(raw: String) {
        val target = normalizeUrlOrSearch(raw)
        loadUrlInActiveTab(target)
    }

    fun loadUrlInActiveTab(url: String) {
        val activeId = _state.value.activeTabId
        _state.update { state ->
            state.copy(
                activeDestination = AppDestination.BROWSER,
                omniboxText = url,
                tabs = state.tabs.map { tab ->
                    if (tab.id == activeId) tab.copy(url = url, isLoading = true, progress = 10) else tab
                }
            )
        }
        _navRequest.tryEmit(activeId to url)
    }

    fun openPracticePage(page: PracticePageType) {
        loadUrlInActiveTab(page.url)
    }

    fun onPageStarted(tabId: String, url: String) {
        _state.update { state ->
            val updatedTabs = state.tabs.map { tab ->
                if (tab.id == tabId) tab.copy(url = url, isLoading = true, progress = 15) else tab
            }
            val newOmnibox = if (tabId == state.activeTabId) url else state.omniboxText
            state.copy(tabs = updatedTabs, omniboxText = newOmnibox)
        }
    }

    fun onPageProgress(tabId: String, progress: Int) {
        _state.update { state ->
            state.copy(
                tabs = state.tabs.map { tab ->
                    if (tab.id == tabId) tab.copy(progress = progress, isLoading = progress < 100) else tab
                }
            )
        }
    }

    fun onPageFinished(
        tabId: String,
        url: String,
        title: String,
        canGoBack: Boolean,
        canGoForward: Boolean
    ) {
        val safeTitle = title.ifBlank { PracticeLabPages.resolvePracticePage(url)?.title ?: DomInspector.extractDomain(url).ifBlank { "New Tab" } }
        var isPrivate = false
        _state.update { state ->
            val updatedTabs = state.tabs.map { tab ->
                if (tab.id == tabId) {
                    isPrivate = tab.isPrivate
                    tab.copy(
                        url = url,
                        title = safeTitle,
                        isLoading = false,
                        progress = 100,
                        canGoBack = canGoBack,
                        canGoForward = canGoForward
                    )
                } else tab
            }
            val newOmnibox = if (tabId == state.activeTabId) url else state.omniboxText
            state.copy(tabs = updatedTabs, omniboxText = newOmnibox)
        }
        if (!isPrivate && !url.startsWith("about:") && !url.startsWith("data:")) {
            viewModelScope.launch {
                container.dao.insertHistory(HistoryEntity(title = safeTitle, url = url))
            }
        }
    }

    fun createNewTab(isPrivate: Boolean = false, url: String = PracticePageType.HOME.url) {
        val newTab = BrowserTab(
            title = if (isPrivate) "Private Tab" else PracticePageType.HOME.title,
            url = url,
            isPrivate = isPrivate
        )
        _state.update { state ->
            state.copy(
                tabs = state.tabs + newTab,
                activeTabId = newTab.id,
                omniboxText = url,
                activeDestination = AppDestination.BROWSER
            )
        }
        _navRequest.tryEmit(newTab.id to url)
        _snackbar.tryEmit(if (isPrivate) "Opened private ephemeral tab" else "Opened new tab")
    }

    fun switchTab(tabId: String) {
        val target = _state.value.tabs.firstOrNull { it.id == tabId } ?: return
        _state.update {
            it.copy(
                activeTabId = tabId,
                omniboxText = target.url,
                activeDestination = AppDestination.BROWSER
            )
        }
    }

    fun closeTab(tabId: String) {
        _state.update { state ->
            if (state.tabs.size <= 1) {
                val fresh = BrowserTab()
                _navRequest.tryEmit(fresh.id to fresh.url)
                state.copy(tabs = listOf(fresh), activeTabId = fresh.id, omniboxText = fresh.url)
            } else {
                val remaining = state.tabs.filterNot { it.id == tabId }
                val nextActive = if (state.activeTabId == tabId) remaining.last() else remaining.firstOrNull { it.id == state.activeTabId } ?: remaining.last()
                state.copy(tabs = remaining, activeTabId = nextActive.id, omniboxText = nextActive.url)
            }
        }
    }

    fun toggleBookmarkCurrentPage() {
        val tab = uiState.value.activeTab
        val existing = uiState.value.bookmarks.any { it.url == tab.url }
        viewModelScope.launch {
            if (existing) {
                container.dao.deleteBookmarkByUrl(tab.url)
                _snackbar.emit("Removed bookmark")
            } else {
                container.dao.insertBookmark(
                    BookmarkEntity(
                        title = tab.title.ifBlank { tab.url },
                        url = tab.url,
                        category = if (DomInspector.isLocalSandbox(tab.url)) "Practice Lab" else "Web"
                    )
                )
                _snackbar.emit("Bookmarked page")
            }
        }
    }

    fun deleteBookmark(id: Long) {
        viewModelScope.launch { container.dao.deleteBookmarkById(id) }
    }

    fun updateGoalInput(text: String) {
        _state.update { it.copy(goalInput = text) }
    }

    fun appendLog(level: LogLevel, message: String) {
        _state.update { state ->
            state.copy(
                executionLogs = (listOf(ExecutionLogEntry(level = level, message = message)) + state.executionLogs)
                    .take(80)
            )
        }
    }

    fun clearLogs() {
        _state.update { it.copy(executionLogs = emptyList()) }
    }

    private fun isAutomationPermittedForActiveTab(onAllowed: () -> Unit): Boolean {
        val tab = uiState.value.activeTab
        val settings = uiState.value.securitySettings
        val domain = DomInspector.extractDomain(tab.url)
        val isSandbox = DomInspector.isLocalSandbox(tab.url)
        val isHttps = tab.url.startsWith("https://", ignoreCase = true) || isSandbox

        if (settings.httpsOnlyAutomation && !isHttps) {
            appendLog(LogLevel.SECURITY, "Blocked: HTTPS-only automation is enabled ($domain).")
            _snackbar.tryEmit("Automation blocked on non-HTTPS page")
            return false
        }

        val trusted = isSandbox || uiState.value.trustedDomains.any { it.domain.equals(domain, ignoreCase = true) }
        if (!trusted) {
            _state.update {
                it.copy(
                    pendingDomainApproval = PendingDomainApproval(
                        domain = domain.ifBlank { tab.url },
                        url = tab.url,
                        onApproved = onAllowed
                    )
                )
            }
            return false
        }
        return true
    }

    fun approvePendingDomain(rememberInAllowlist: Boolean) {
        val pending = _state.value.pendingDomainApproval ?: return
        _state.update { it.copy(pendingDomainApproval = null) }
        viewModelScope.launch {
            if (rememberInAllowlist && pending.domain.isNotBlank()) {
                container.dao.insertTrustedDomain(
                    TrustedDomainEntity(domain = pending.domain.lowercase(), note = "Approved during automation")
                )
                appendLog(LogLevel.SECURITY, "Trusted domain added: ${pending.domain}")
            }
            pending.onApproved()
        }
    }

    fun dismissPendingDomain() {
        _state.update { it.copy(pendingDomainApproval = null) }
        appendLog(LogLevel.WARN, "Domain automation authorization cancelled by user.")
    }

    fun scanActivePageDom(switchToAutomate: Boolean = false) {
        if (switchToAutomate) {
            _state.update { it.copy(activeDestination = AppDestination.AUTOMATE) }
        }
        viewModelScope.launch {
            val snap = captureSnapshotInternal()
            if (snap != null) {
                appendLog(
                    LogLevel.INFO,
                    "Scanned ${snap.elements.size} elements on ${snap.domain.ifBlank { "page" }} (${snap.redactedCount} protected fields redacted)."
                )
                _snackbar.emit("Scanned ${snap.elements.size} interactive elements")
            } else {
                appendLog(LogLevel.WARN, "Could not scan page yet. Make sure a webpage is loaded.")
                _snackbar.emit("Open a webpage first to scan its DOM")
            }
        }
    }

    fun generateAiPlan(goalOverride: String? = null) {
        val goal = (goalOverride ?: _state.value.goalInput).trim()
        if (goal.isBlank()) {
            _snackbar.tryEmit("Enter a task instruction first")
            return
        }
        if (goalOverride != null) {
            _state.update { it.copy(goalInput = goalOverride) }
        }
        _state.update { it.copy(activeDestination = AppDestination.AUTOMATE) }

        if (!isAutomationPermittedForActiveTab { generateAiPlan(goal) }) {
            return
        }

        viewModelScope.launch {
            _state.update { it.copy(planState = PlanUiState.Scanning("Inspecting sanitized DOM…")) }
            val snapshot = captureSnapshotInternal()
            if (snapshot == null) {
                _state.update {
                    it.copy(
                        planState = PlanUiState.Error(
                            "Unable to inspect the active webpage. Open the Browser tab and wait for the page to finish loading."
                        )
                    )
                }
                return@launch
            }

            appendLog(
                LogLevel.SECURITY,
                "Snapshot sanitized: ${snapshot.redactedCount} sensitive field(s) blocked, PII redaction=${snapshot.piiRedacted}."
            )
            _state.update { it.copy(planState = PlanUiState.Generating(0)) }

            try {
                val settings = uiState.value.securitySettings
                val plan = container.automationAgent.generatePlan(
                    goal = goal,
                    snapshot = snapshot,
                    profile = settings.autofillProfile,
                    onStreamProgress = { chars ->
                        _state.update { it.copy(planState = PlanUiState.Generating(chars)) }
                    }
                )
                _state.update { it.copy(planState = PlanUiState.Ready(plan)) }
                appendLog(
                    LogLevel.SUCCESS,
                    "AI (${plan.modelUsed}) generated ${plan.actions.size} step(s) for \"${goal.take(40)}\"."
                )
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "AI plan generation timed out", e)
                appendLog(LogLevel.ERROR, "AI planning timed out. Try again.")
                _state.update {
                    it.copy(planState = PlanUiState.Error("Planning timed out after failover attempt. Please try again."))
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "AI plan generation failed", e)
                val msg = e.localizedMessage ?: "Failed to generate automation plan."
                appendLog(LogLevel.ERROR, "AI planning failed: $msg")
                _state.update { it.copy(planState = PlanUiState.Error(msg)) }
            }
        }
    }

    fun runCurrentPlan(singleStepOnly: Boolean = false) {
        val ready = _state.value.planState as? PlanUiState.Ready ?: return
        val settings = uiState.value.securitySettings

        if (settings.securityMode == SecurityMode.INSPECT_ONLY) {
            appendLog(LogLevel.SECURITY, "Read-Only Inspect Mode is active. Switch Security Mode to execute actions.")
            _snackbar.tryEmit("Blocked: Inspect-Only (Read-Only) mode is enabled")
            return
        }

        if (!isAutomationPermittedForActiveTab { runCurrentPlan(singleStepOnly) }) {
            return
        }

        executionJob?.cancel()
        executionJob = viewModelScope.launch {
            _state.update { it.copy(isExecutingPlan = true) }
            val domain = DomInspector.extractDomain(uiState.value.activeTab.url).ifBlank { "page" }
            var executedCount = 0
            var overallStatus = "Completed"

            try {
                val actions = ready.plan.actions
                for (index in actions.indices) {
                    val currentState = _state.value.planState as? PlanUiState.Ready ?: break
                    val action = currentState.plan.actions.getOrNull(index) ?: break
                    if (action.status == ActionStatus.DONE || action.status == ActionStatus.SKIPPED) continue

                    val needsApproval = settings.securityMode == SecurityMode.ASK_EVERY_STEP ||
                        (settings.securityMode == SecurityMode.AUTO_SAFE_PAUSE_SENSITIVE && action.sensitive)

                    if (needsApproval) {
                        updateActionStatus(action.id, ActionStatus.AWAITING_APPROVAL, "Awaiting user approval")
                        val deferred = CompletableDeferred<Boolean>()
                        approvalDeferred = deferred
                        _state.update {
                            it.copy(
                                pendingActionApproval = PendingActionApproval(
                                    action = action,
                                    domain = domain,
                                    isSensitiveGate = action.sensitive
                                )
                            )
                        }
                        val approved = deferred.await()
                        _state.update { it.copy(pendingActionApproval = null) }
                        approvalDeferred = null
                        if (!approved) {
                            updateActionStatus(action.id, ActionStatus.SKIPPED, "Skipped by user")
                            appendLog(LogLevel.SECURITY, "Skipped step ${index + 1}: ${action.reason}")
                            if (singleStepOnly) break
                            continue
                        }
                    }

                    updateActionStatus(action.id, ActionStatus.RUNNING, "Executing on page…")
                    val result = executeActionInWebView(
                        action = action,
                        highlight = settings.highlightBeforeAction,
                        blockSensitive = settings.blockSensitiveFields
                    )
                    if (result.ok) {
                        executedCount++
                        val note = if (result.extractedText.isNotBlank()) result.extractedText.take(160) else result.message
                        updateActionStatus(action.id, ActionStatus.DONE, note)
                        appendLog(LogLevel.ACTION, "Step ${index + 1} OK: ${result.message}")
                        if (result.extractedText.isNotBlank()) {
                            appendLog(LogLevel.INFO, "Extracted: ${result.extractedText.take(220)}")
                        }
                    } else {
                        overallStatus = "Partial / Error"
                        updateActionStatus(action.id, ActionStatus.FAILED, result.message)
                        appendLog(LogLevel.ERROR, "Step ${index + 1} failed: ${result.message}")
                        break
                    }

                    delay(420L)
                    if (singleStepOnly) break
                }
            } catch (e: CancellationException) {
                overallStatus = "Stopped"
                throw e
            } finally {
                _state.update { it.copy(isExecutingPlan = false, pendingActionApproval = null) }
                approvalDeferred = null
                val latestPlan = (_state.value.planState as? PlanUiState.Ready)?.plan
                if (executedCount > 0 && latestPlan != null) {
                    container.dao.insertAuditLog(
                        AuditLogEntity(
                            domain = domain,
                            goalSummary = latestPlan.goal.take(90),
                            securityMode = settings.securityMode.label,
                            stepsExecuted = executedCount,
                            stepsTotal = latestPlan.actions.size,
                            status = overallStatus
                        )
                    )
                }
            }
        }
    }

    fun resolveActionApproval(approved: Boolean) {
        approvalDeferred?.complete(approved)
    }

    fun stopExecution() {
        executionJob?.cancel()
        approvalDeferred?.complete(false)
        _state.update { it.copy(isExecutingPlan = false, pendingActionApproval = null) }
        appendLog(LogLevel.WARN, "Execution stopped by user.")
    }

    fun resetPlanStatuses() {
        _state.update { state ->
            val ready = state.planState as? PlanUiState.Ready ?: return@update state
            val resetActions = ready.plan.actions.map {
                it.copy(status = ActionStatus.PENDING, resultNote = "")
            }
            state.copy(planState = PlanUiState.Ready(ready.plan.copy(actions = resetActions)))
        }
    }

    fun removePlanAction(actionId: String) {
        _state.update { state ->
            val ready = state.planState as? PlanUiState.Ready ?: return@update state
            val filtered = ready.plan.actions.filterNot { it.id == actionId }
            state.copy(planState = PlanUiState.Ready(ready.plan.copy(actions = filtered)))
        }
    }

    fun saveCurrentPlanAsWorkflow(name: String, description: String) {
        val ready = _state.value.planState as? PlanUiState.Ready ?: return
        val steps = ready.plan.actions.map {
            SavedWorkflowStep(
                type = it.type,
                selector = it.selector,
                value = it.value,
                reason = it.reason,
                sensitive = it.sensitive
            )
        }
        val domain = DomInspector.extractDomain(uiState.value.activeTab.url).ifBlank { "any" }
        viewModelScope.launch {
            container.dao.insertWorkflow(
                WorkflowEntity(
                    name = name.trim().ifBlank { "Saved Workflow" },
                    description = description.trim().ifBlank { ready.plan.summary },
                    targetDomain = domain,
                    goalPrompt = ready.plan.goal,
                    stepsJson = PilotTabDatabase.encodeSteps(steps)
                )
            )
            _snackbar.emit("Saved workflow \"${name.trim().ifBlank { "Saved Workflow" }}\"")
        }
    }

    fun loadWorkflowIntoAutomate(workflow: WorkflowEntity) {
        val savedSteps = PilotTabDatabase.decodeSteps(workflow.stepsJson)
        val plan = ActionPlan(
            goal = workflow.goalPrompt,
            summary = workflow.description,
            actions = savedSteps.map {
                PlannedAction(
                    type = it.type,
                    selector = it.selector,
                    value = it.value,
                    reason = it.reason,
                    sensitive = it.sensitive
                )
            },
            modelUsed = "Saved Workflow"
        )
        _state.update {
            it.copy(
                goalInput = workflow.goalPrompt,
                planState = PlanUiState.Ready(plan),
                activeDestination = AppDestination.AUTOMATE
            )
        }
        viewModelScope.launch { container.dao.incrementWorkflowRunCount(workflow.id) }
        appendLog(LogLevel.INFO, "Loaded workflow \"${workflow.name}\" (${savedSteps.size} steps).")
    }

    fun saveCustomWorkflow(
        id: Long = 0,
        name: String,
        description: String,
        targetDomain: String,
        goalPrompt: String,
        steps: List<SavedWorkflowStep>
    ) {
        viewModelScope.launch {
            val entity = WorkflowEntity(
                id = id,
                name = name.trim(),
                description = description.trim(),
                targetDomain = targetDomain.trim().lowercase().ifBlank { "lab.pilottab.internal" },
                goalPrompt = goalPrompt.trim(),
                stepsJson = PilotTabDatabase.encodeSteps(steps)
            )
            if (id == 0L) container.dao.insertWorkflow(entity) else container.dao.updateWorkflow(entity)
            _snackbar.emit("Workflow saved")
        }
    }

    fun deleteWorkflow(id: Long) {
        viewModelScope.launch {
            container.dao.deleteWorkflowById(id)
            _snackbar.emit("Workflow deleted")
        }
    }

    // Security & Settings Actions
    fun setSecurityMode(mode: SecurityMode) {
        viewModelScope.launch { container.securityPreferences.setSecurityMode(mode) }
    }

    fun setBlockSensitiveFields(enabled: Boolean) {
        viewModelScope.launch { container.securityPreferences.setBlockSensitiveFields(enabled) }
    }

    fun setRedactPii(enabled: Boolean) {
        viewModelScope.launch { container.securityPreferences.setRedactPii(enabled) }
    }

    fun setHttpsOnlyAutomation(enabled: Boolean) {
        viewModelScope.launch { container.securityPreferences.setHttpsOnlyAutomation(enabled) }
    }

    fun setHighlightBeforeAction(enabled: Boolean) {
        viewModelScope.launch { container.securityPreferences.setHighlightBeforeAction(enabled) }
    }

    fun setDesktopUserAgent(enabled: Boolean) {
        viewModelScope.launch {
            container.securityPreferences.setDesktopUserAgent(enabled)
            _snackbar.emit(if (enabled) "Desktop mode enabled" else "Mobile mode enabled")
        }
    }

    fun setThemeMode(mode: ThemeMode) {
        viewModelScope.launch { container.securityPreferences.setThemeMode(mode) }
    }

    fun saveAutofillProfile(profile: AutofillProfile) {
        viewModelScope.launch {
            container.securityPreferences.saveAutofillProfile(profile)
            _snackbar.emit("Local autofill profile saved")
        }
    }

    fun addTrustedDomain(raw: String) {
        val clean = raw.trim().lowercase()
            .removePrefix("https://")
            .removePrefix("http://")
            .substringBefore("/")
            .removePrefix("www.")
        if (clean.isBlank()) return
        viewModelScope.launch {
            container.dao.insertTrustedDomain(TrustedDomainEntity(domain = clean))
            _snackbar.emit("Added $clean to allowlist")
        }
    }

    fun removeTrustedDomain(domain: String) {
        viewModelScope.launch {
            container.dao.deleteTrustedDomain(domain)
            _snackbar.emit("Removed $domain from allowlist")
        }
    }

    fun toggleDomainTrust(domain: String, currentlyTrusted: Boolean) {
        if (currentlyTrusted) removeTrustedDomain(domain) else addTrustedDomain(domain)
    }

    fun enablePinLock(pin: String) {
        if (pin.length != 4 || !pin.all { it.isDigit() }) return
        viewModelScope.launch {
            container.securityPreferences.enablePinLock(pin)
            _snackbar.emit("Secured Access PIN enabled")
        }
    }

    fun disablePinLock() {
        viewModelScope.launch {
            container.securityPreferences.disablePinLock()
            _state.update { it.copy(isUnlocked = true) }
            _snackbar.emit("App PIN lock disabled")
        }
    }

    fun lockNow() {
        if (uiState.value.securitySettings.pinLockEnabled) {
            _state.update { it.copy(isUnlocked = false) }
        }
    }

    fun attemptUnlockWithPin(pin: String): Boolean {
        val settings = uiState.value.securitySettings
        val ok = container.securityPreferences.verifyPin(pin, settings.pinHash, settings.pinSalt)
        if (ok) {
            _state.update { it.copy(isUnlocked = true) }
        }
        return ok
    }

    fun clearBrowsingHistory() {
        viewModelScope.launch {
            container.dao.clearHistory()
            _snackbar.emit("Browsing history cleared")
        }
    }

    fun clearAuditLogs() {
        viewModelScope.launch {
            container.dao.clearAuditLogs()
            _snackbar.emit("Audit log cleared")
        }
    }

    fun clearCookiesAndCache() {
        try {
            CookieManager.getInstance().removeAllCookies(null)
            CookieManager.getInstance().flush()
            WebStorage.getInstance().deleteAllData()
            activeWebView?.clearCache(true)
            _snackbar.tryEmit("Cookies, storage, and cache wiped")
        } catch (e: Exception) {
            Log.e(TAG, "Failed clearing browser data", e)
            _snackbar.tryEmit("Could not clear session data")
        }
    }

    private fun updateActionStatus(actionId: String, status: ActionStatus, note: String) {
        _state.update { state ->
            val ready = state.planState as? PlanUiState.Ready ?: return@update state
            val updated = ready.plan.actions.map {
                if (it.id == actionId) it.copy(status = status, resultNote = note) else it
            }
            state.copy(planState = PlanUiState.Ready(ready.plan.copy(actions = updated)))
        }
    }

    private suspend fun captureSnapshotInternal(): DomSnapshot? {
        val wv = activeWebView ?: return null
        val settings = uiState.value.securitySettings
        val script = DomInspector.buildExtractDomScript(
            blockSensitiveFields = settings.blockSensitiveFields,
            redactPii = settings.redactPiiInSnapshot
        )
        val raw = evaluateJsOnMain(wv, script) ?: return null
        val snap = DomInspector.parseDomSnapshot(raw)
        if (snap != null) {
            _state.update { it.copy(latestSnapshot = snap) }
        }
        return snap
    }

    private suspend fun executeActionInWebView(
        action: PlannedAction,
        highlight: Boolean,
        blockSensitive: Boolean
    ): DomActionResult {
        val wv = activeWebView ?: return DomActionResult(false, "Browser tab is not active.")
        val script = DomInspector.buildExecuteActionScript(action, highlight, blockSensitive)
        val raw = evaluateJsOnMain(wv, script)
            ?: return DomActionResult(false, "No response from webpage.")
        return DomInspector.parseActionResult(raw)
    }

    private suspend fun evaluateJsOnMain(webView: WebView, script: String): String? =
        suspendCancellableCoroutine { cont ->
            webView.post {
                try {
                    webView.evaluateJavascript(script) { value ->
                        if (cont.isActive) cont.resume(value)
                    }
                } catch (e: Exception) {
                    Log.e(TAG, "JS evaluation error", e)
                    if (cont.isActive) cont.resume(null)
                }
            }
        }

    private fun normalizeUrlOrSearch(raw: String): String {
        val trimmed = raw.trim()
        if (trimmed.isBlank()) return PracticePageType.HOME.url
        if (trimmed.startsWith("https://", ignoreCase = true) ||
            trimmed.startsWith("http://", ignoreCase = true)
        ) {
            return trimmed
        }
        if (trimmed.contains('.') && !trimmed.contains(' ')) {
            return "https://$trimmed"
        }
        return "https://duckduckgo.com/?q=" + java.net.URLEncoder.encode(trimmed, "UTF-8")
    }

    class Factory(private val container: AppContainer) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return PilotTabViewModel(container) as T
        }
    }
}
