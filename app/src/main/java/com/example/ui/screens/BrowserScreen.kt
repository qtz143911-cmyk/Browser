package com.example.ui.screens

import android.annotation.SuppressLint
import android.graphics.Bitmap
import android.view.ViewGroup
import android.webkit.CookieManager
import android.webkit.WebChromeClient
import android.webkit.WebResourceRequest
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.BookmarkBorder
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.DesktopWindows
import androidx.compose.material.icons.rounded.GppGood
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.NoEncryption
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import com.example.R
import com.example.browser.DomInspector
import com.example.browser.PracticeLabPages
import com.example.data.ai.BrowserTab
import com.example.data.ai.PracticePageType
import com.example.data.ai.SiteSecurityInfo
import com.example.data.local.BookmarkEntity
import com.example.data.local.HistoryEntity
import com.example.ui.components.StatusPill
import com.example.ui.theme.IncognitoAccent
import com.example.ui.theme.IncognitoSurface
import com.example.ui.viewmodel.PilotTabUiState
import com.example.ui.viewmodel.PilotTabViewModel
import kotlinx.coroutines.flow.collectLatest

@OptIn(ExperimentalMaterial3Api::class)
@SuppressLint("SetJavaScriptEnabled")
@Composable
fun BrowserScreen(
    uiState: PilotTabUiState,
    viewModel: PilotTabViewModel
) {
    val context = LocalContext.current
    val focusManager = LocalFocusManager.current
    val activeTab = uiState.activeTab
    val siteSecurity = uiState.currentSiteSecurity

    var showTabsSheet by remember { mutableStateOf(false) }
    var showOverflowMenu by remember { mutableStateOf(false) }
    var showSecurityDialog by remember { mutableStateOf(false) }
    var showBookmarksSheet by remember { mutableStateOf(false) }
    var showHistorySheet by remember { mutableStateOf(false) }

    // Retain per-tab WebView instances while tabs stay open so state and scroll survive tab switches.
    val webViews = remember { mutableStateMapOf<String, WebView>() }

    fun loadTarget(wv: WebView, url: String) {
        val practice = PracticeLabPages.resolvePracticePage(url)
        if (practice != null) {
            wv.loadDataWithBaseURL(
                practice.url,
                PracticeLabPages.htmlFor(practice),
                "text/html",
                "UTF-8",
                practice.url
            )
        } else {
            wv.loadUrl(url)
        }
    }

    fun getOrCreateWebView(tab: BrowserTab): WebView {
        return webViews.getOrPut(tab.id) {
            WebView(context).apply {
                setBackgroundColor(android.graphics.Color.parseColor("#0B0F17"))
                settings.apply {
                    javaScriptEnabled = true
                    domStorageEnabled = !tab.isPrivate
                    databaseEnabled = false
                    allowFileAccess = false
                    allowContentAccess = false
                    mixedContentMode = WebSettings.MIXED_CONTENT_NEVER_ALLOW
                    cacheMode = if (tab.isPrivate) WebSettings.LOAD_NO_CACHE else WebSettings.LOAD_DEFAULT
                    builtInZoomControls = true
                    displayZoomControls = false
                    useWideViewPort = true
                    loadWithOverviewMode = true
                    if (uiState.securitySettings.desktopUserAgent) {
                        userAgentString = "Mozilla/5.0 (X11; Linux x86_64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/126.0.0.0 Safari/537.36"
                    }
                }
                CookieManager.getInstance().setAcceptThirdPartyCookies(this, false)
                webViewClient = object : WebViewClient() {
                    override fun shouldOverrideUrlLoading(
                        view: WebView,
                        request: WebResourceRequest
                    ): Boolean {
                        val nextUrl = request.url.toString()
                        val practice = PracticeLabPages.resolvePracticePage(nextUrl)
                        if (practice != null) {
                            loadTarget(view, practice.url)
                            return true
                        }
                        if (nextUrl.startsWith("http://", ignoreCase = true) &&
                            uiState.securitySettings.httpsOnlyAutomation
                        ) {
                            // Keep user aware; Android manifest also blocks cleartext traffic.
                            return false
                        }
                        return !(nextUrl.startsWith("https://", ignoreCase = true) ||
                            nextUrl.startsWith("http://", ignoreCase = true))
                    }

                    override fun onPageStarted(view: WebView, url: String, favicon: Bitmap?) {
                        super.onPageStarted(view, url, favicon)
                        viewModel.onPageStarted(tab.id, url)
                    }

                    override fun onPageFinished(view: WebView, url: String) {
                        super.onPageFinished(view, url)
                        viewModel.onPageFinished(
                            tabId = tab.id,
                            url = url,
                            title = view.title.orEmpty(),
                            canGoBack = view.canGoBack(),
                            canGoForward = view.canGoForward()
                        )
                    }
                }
                webChromeClient = object : WebChromeClient() {
                    override fun onProgressChanged(view: WebView?, newProgress: Int) {
                        viewModel.onPageProgress(tab.id, newProgress)
                    }
                }
                loadTarget(this, tab.url)
            }
        }
    }

    // Apply Desktop User-Agent toggle dynamically to the active WebView
    LaunchedEffect(uiState.securitySettings.desktopUserAgent, activeTab.id) {
        val wv = webViews[activeTab.id] ?: return@LaunchedEffect
        val desiredUa = if (uiState.securitySettings.desktopUserAgent) {
            "Mozilla/5.0 (X11; Linux x86_64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/126.0.0.0 Safari/537.36"
        } else {
            WebSettings.getDefaultUserAgent(context)
        }
        if (wv.settings.userAgentString != desiredUa) {
            wv.settings.userAgentString = desiredUa
            loadTarget(wv, activeTab.url)
        }
    }

    // Observe ViewModel-initiated navigations
    LaunchedEffect(Unit) {
        viewModel.navRequest.collectLatest { (tabId, url) ->
            val targetTab = uiState.tabs.firstOrNull { it.id == tabId }
            val wv = webViews[tabId] ?: targetTab?.let { getOrCreateWebView(it) }
            if (wv != null) loadTarget(wv, url)
        }
    }

    // Clean up closed tabs' WebViews
    LaunchedEffect(uiState.tabs) {
        val liveIds = uiState.tabs.map { it.id }.toSet()
        val staleIds = webViews.keys.filterNot { it in liveIds }
        staleIds.forEach { id ->
            webViews.remove(id)?.apply {
                stopLoading()
                destroy()
            }
        }
    }

    val currentWebView = remember(activeTab.id) { getOrCreateWebView(activeTab) }
    DisposableEffect(currentWebView) {
        viewModel.attachWebView(currentWebView)
        onDispose { }
    }

    DisposableEffect(Unit) {
        onDispose {
            // Keep viewModel reference safe only while screen is mounted.
            viewModel.attachWebView(null)
        }
    }

    Box(modifier = Modifier.fillMaxSize()) {
        Column(modifier = Modifier.fillMaxSize()) {
            // Chrome-Style Omnibox Header
            Surface(
                color = if (activeTab.isPrivate) IncognitoSurface else MaterialTheme.colorScheme.surface,
                tonalElevation = 2.dp
            ) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 8.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        // Omnibox Pill
                        Surface(
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp),
                            shape = RoundedCornerShape(24.dp),
                            color = MaterialTheme.colorScheme.surfaceContainerHigh,
                            border = BorderStroke(
                                1.dp,
                                if (activeTab.isPrivate) IncognitoAccent.copy(alpha = 0.6f)
                                else if (siteSecurity.isTrustedForAutomation) MaterialTheme.colorScheme.secondary.copy(alpha = 0.45f)
                                else MaterialTheme.colorScheme.outlineVariant
                            )
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .padding(horizontal = 4.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                IconButton(
                                    onClick = { showSecurityDialog = true },
                                    modifier = Modifier.testTag("site_security_button")
                                ) {
                                    Icon(
                                        imageVector = when {
                                            activeTab.isPrivate -> Icons.Rounded.VisibilityOff
                                            siteSecurity.isLocalSandbox -> Icons.Rounded.GppGood
                                            siteSecurity.isHttps -> Icons.Rounded.Lock
                                            else -> Icons.Rounded.NoEncryption
                                        },
                                        contentDescription = stringResource(R.string.cd_site_security),
                                        tint = when {
                                            activeTab.isPrivate -> IncognitoAccent
                                            siteSecurity.isHttps -> MaterialTheme.colorScheme.secondary
                                            else -> MaterialTheme.colorScheme.tertiary
                                        },
                                        modifier = Modifier.size(18.dp)
                                    )
                                }

                                BasicTextField(
                                    value = uiState.omniboxText,
                                    onValueChange = viewModel::updateOmniboxText,
                                    singleLine = true,
                                    textStyle = MaterialTheme.typography.bodyMedium.copy(
                                        color = MaterialTheme.colorScheme.onSurface
                                    ),
                                    cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
                                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Go),
                                    keyboardActions = KeyboardActions(
                                        onGo = {
                                            focusManager.clearFocus()
                                            viewModel.submitOmnibox(uiState.omniboxText)
                                        }
                                    ),
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("omnibox_input"),
                                    decorationBox = { innerTextField ->
                                        Box(contentAlignment = Alignment.CenterStart) {
                                            if (uiState.omniboxText.isEmpty()) {
                                                Text(
                                                    text = stringResource(R.string.omnibox_placeholder),
                                                    style = MaterialTheme.typography.bodyMedium,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                            }
                                            innerTextField()
                                        }
                                    }
                                )

                                IconButton(
                                    onClick = {
                                        if (activeTab.isLoading) currentWebView.stopLoading()
                                        else currentWebView.reload()
                                    },
                                    modifier = Modifier.testTag("refresh_button")
                                ) {
                                    Icon(
                                        imageVector = if (activeTab.isLoading) Icons.Rounded.Close else Icons.Rounded.Refresh,
                                        contentDescription = stringResource(
                                            if (activeTab.isLoading) R.string.cd_stop_load else R.string.cd_refresh
                                        ),
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                        }

                        // Tab Switcher Counter Button (48.dp touch target)
                        Box(
                            modifier = Modifier
                                .size(48.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .clickable { showTabsSheet = true }
                                .testTag("tabs_switcher_button"),
                            contentAlignment = Alignment.Center
                        ) {
                            Surface(
                                shape = RoundedCornerShape(7.dp),
                                color = if (activeTab.isPrivate) IncognitoAccent.copy(alpha = 0.2f)
                                else MaterialTheme.colorScheme.surfaceContainerHigh,
                                border = BorderStroke(
                                    1.8.dp,
                                    if (activeTab.isPrivate) IncognitoAccent
                                    else MaterialTheme.colorScheme.onSurfaceVariant
                                ),
                                modifier = Modifier.size(24.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Text(
                                        text = uiState.tabs.size.toString(),
                                        style = MaterialTheme.typography.labelMedium,
                                        color = if (activeTab.isPrivate) IncognitoAccent
                                        else MaterialTheme.colorScheme.onSurface
                                    )
                                }
                            }
                        }

                        // Overflow Menu
                        Box {
                            IconButton(
                                onClick = { showOverflowMenu = true },
                                modifier = Modifier.testTag("browser_menu_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.MoreVert,
                                    contentDescription = stringResource(R.string.cd_more_menu),
                                    tint = MaterialTheme.colorScheme.onSurface
                                )
                            }
                            DropdownMenu(
                                expanded = showOverflowMenu,
                                onDismissRequest = { showOverflowMenu = false }
                            ) {
                                DropdownMenuItem(
                                    text = { Text("New Tab") },
                                    leadingIcon = { Icon(Icons.Rounded.Add, contentDescription = null) },
                                    onClick = {
                                        showOverflowMenu = false
                                        viewModel.createNewTab(isPrivate = false)
                                    }
                                )
                                DropdownMenuItem(
                                    text = { Text("New Private Tab") },
                                    leadingIcon = { Icon(Icons.Rounded.VisibilityOff, contentDescription = null) },
                                    onClick = {
                                        showOverflowMenu = false
                                        viewModel.createNewTab(isPrivate = true)
                                    }
                                )
                                DropdownMenuItem(
                                    text = {
                                        Text(if (uiState.isCurrentBookmarked) "Remove Bookmark" else "Bookmark Page")
                                    },
                                    leadingIcon = {
                                        Icon(
                                            if (uiState.isCurrentBookmarked) Icons.Rounded.Bookmark else Icons.Rounded.BookmarkBorder,
                                            contentDescription = null
                                        )
                                    },
                                    onClick = {
                                        showOverflowMenu = false
                                        viewModel.toggleBookmarkCurrentPage()
                                    }
                                )
                                DropdownMenuItem(
                                    text = { Text("Bookmarks") },
                                    leadingIcon = { Icon(Icons.Rounded.Bookmark, contentDescription = null) },
                                    onClick = {
                                        showOverflowMenu = false
                                        showBookmarksSheet = true
                                    }
                                )
                                DropdownMenuItem(
                                    text = { Text("History") },
                                    leadingIcon = { Icon(Icons.Rounded.History, contentDescription = null) },
                                    onClick = {
                                        showOverflowMenu = false
                                        showHistorySheet = true
                                    }
                                )
                                DropdownMenuItem(
                                    text = {
                                        Text(
                                            if (uiState.securitySettings.desktopUserAgent) "Switch to Mobile Site"
                                            else "Request Desktop Site"
                                        )
                                    },
                                    leadingIcon = { Icon(Icons.Rounded.DesktopWindows, contentDescription = null) },
                                    onClick = {
                                        showOverflowMenu = false
                                        viewModel.setDesktopUserAgent(!uiState.securitySettings.desktopUserAgent)
                                    }
                                )
                                HorizontalDivider()
                                DropdownMenuItem(
                                    text = { Text("Scan Page DOM") },
                                    leadingIcon = { Icon(Icons.Rounded.AutoAwesome, contentDescription = null) },
                                    onClick = {
                                        showOverflowMenu = false
                                        viewModel.scanActivePageDom(switchToAutomate = true)
                                    }
                                )
                            }
                        }
                    }

                    // Quick Practice Lab & Security Strip
                    LazyRow(
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        item {
                            StatusPill(
                                text = when {
                                    activeTab.isPrivate -> "PRIVATE"
                                    siteSecurity.isTrustedForAutomation -> "TRUSTED"
                                    else -> "GATED"
                                },
                                containerColor = when {
                                    activeTab.isPrivate -> IncognitoAccent.copy(alpha = 0.2f)
                                    siteSecurity.isTrustedForAutomation -> MaterialTheme.colorScheme.secondaryContainer
                                    else -> MaterialTheme.colorScheme.tertiaryContainer
                                },
                                contentColor = when {
                                    activeTab.isPrivate -> IncognitoAccent
                                    siteSecurity.isTrustedForAutomation -> MaterialTheme.colorScheme.onSecondaryContainer
                                    else -> MaterialTheme.colorScheme.onTertiaryContainer
                                },
                                icon = if (activeTab.isPrivate) Icons.Rounded.VisibilityOff else Icons.Rounded.Shield
                            )
                        }
                        item {
                            QuickNavChip("Assessment Lab", activeTab.url == PracticePageType.QUIZ.url) {
                                viewModel.openPracticePage(PracticePageType.QUIZ)
                            }
                        }
                        item {
                            QuickNavChip("Protected Form", activeTab.url == PracticePageType.FORM.url) {
                                viewModel.openPracticePage(PracticePageType.FORM)
                            }
                        }
                        item {
                            QuickNavChip("Checklist", activeTab.url == PracticePageType.TASKS.url) {
                                viewModel.openPracticePage(PracticePageType.TASKS)
                            }
                        }
                        item {
                            QuickNavChip("Wikipedia", activeTab.url.contains("wikipedia.org")) {
                                viewModel.loadUrlInActiveTab("https://en.m.wikipedia.org")
                            }
                        }
                    }

                    AnimatedVisibility(visible = activeTab.isLoading) {
                        LinearProgressIndicator(
                            progress = { (activeTab.progress / 100f).coerceIn(0.05f, 1f) },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(2.5.dp),
                            color = MaterialTheme.colorScheme.secondary,
                            trackColor = MaterialTheme.colorScheme.surfaceContainerHigh
                        )
                    }
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                }
            }

            // Live WebView Surface keyed by tab id so multi-tab switching swaps cleanly
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .background(MaterialTheme.colorScheme.background)
            ) {
                key(activeTab.id) {
                    AndroidView(
                        factory = {
                            (currentWebView.parent as? ViewGroup)?.removeView(currentWebView)
                            currentWebView
                        },
                        modifier = Modifier.fillMaxSize()
                    )
                }
            }

            // Compact Browser Action Strip
            Surface(
                color = MaterialTheme.colorScheme.surfaceContainerLow,
                tonalElevation = 1.dp
            ) {
                Column {
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 8.dp, vertical = 2.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        IconButton(
                            onClick = { if (currentWebView.canGoBack()) currentWebView.goBack() },
                            enabled = activeTab.canGoBack,
                            modifier = Modifier.testTag("browser_back_button")
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                                contentDescription = stringResource(R.string.cd_back)
                            )
                        }
                        IconButton(
                            onClick = { if (currentWebView.canGoForward()) currentWebView.goForward() },
                            enabled = activeTab.canGoForward,
                            modifier = Modifier.testTag("browser_forward_button")
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                                contentDescription = stringResource(R.string.cd_forward)
                            )
                        }
                        IconButton(
                            onClick = { viewModel.openPracticePage(PracticePageType.HOME) },
                            modifier = Modifier.testTag("browser_home_button")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Home,
                                contentDescription = stringResource(R.string.cd_home)
                            )
                        }
                        IconButton(
                            onClick = { viewModel.toggleBookmarkCurrentPage() },
                            modifier = Modifier.testTag("browser_bookmark_button")
                        ) {
                            Icon(
                                imageVector = if (uiState.isCurrentBookmarked) Icons.Rounded.Bookmark else Icons.Rounded.BookmarkBorder,
                                contentDescription = stringResource(R.string.cd_bookmark),
                                tint = if (uiState.isCurrentBookmarked) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Spacer(modifier = Modifier.width(116.dp))
                    }
                }
            }
        }

        // Floating Automate Quick-Launch Pill anchored right above the toolbar
        ExtendedFloatingActionButton(
            onClick = { viewModel.scanActivePageDom(switchToAutomate = true) },
            icon = {
                Icon(
                    imageVector = Icons.Rounded.AutoAwesome,
                    contentDescription = stringResource(R.string.cd_automate_fab)
                )
            },
            text = { Text("Automate") },
            containerColor = MaterialTheme.colorScheme.primary,
            contentColor = MaterialTheme.colorScheme.onPrimary,
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(end = 12.dp, bottom = 6.dp)
                .testTag("browser_automate_fab")
        )
    }

    // Site Security & Trust Dialog
    if (showSecurityDialog) {
        SiteSecurityDialog(
            info = siteSecurity,
            onToggleTrust = {
                viewModel.toggleDomainTrust(siteSecurity.domain, siteSecurity.isTrustedForAutomation)
            },
            onDismiss = { showSecurityDialog = false }
        )
    }

    // Multi-Tab Switcher Bottom Sheet
    if (showTabsSheet) {
        ModalBottomSheet(
            onDismissRequest = { showTabsSheet = false }
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp)
                    .padding(bottom = 28.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Open Tabs (${uiState.tabs.size})",
                        style = MaterialTheme.typography.titleLarge
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(
                            onClick = {
                                showTabsSheet = false
                                viewModel.createNewTab(isPrivate = true)
                            },
                            modifier = Modifier.testTag("new_private_tab_button")
                        ) {
                            Icon(Icons.Rounded.VisibilityOff, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Private")
                        }
                        Button(
                            onClick = {
                                showTabsSheet = false
                                viewModel.createNewTab(isPrivate = false)
                            },
                            modifier = Modifier.testTag("new_tab_button")
                        ) {
                            Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Tab")
                        }
                    }
                }
                LazyColumn(
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.height(260.dp)
                ) {
                    items(uiState.tabs, key = { it.id }) { tab ->
                        val isActive = tab.id == activeTab.id
                        Surface(
                            onClick = {
                                viewModel.switchTab(tab.id)
                                showTabsSheet = false
                            },
                            shape = MaterialTheme.shapes.medium,
                            color = if (tab.isPrivate) IncognitoSurface else MaterialTheme.colorScheme.surfaceContainer,
                            border = BorderStroke(
                                if (isActive) 1.5.dp else 1.dp,
                                if (isActive) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant
                            ),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(start = 14.dp, end = 4.dp, top = 8.dp, bottom = 8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = if (tab.isPrivate) Icons.Rounded.VisibilityOff else Icons.Rounded.Lock,
                                    contentDescription = null,
                                    tint = if (tab.isPrivate) IncognitoAccent else MaterialTheme.colorScheme.secondary,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(12.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = tab.title.ifBlank { "New Tab" },
                                        style = MaterialTheme.typography.titleSmall,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = tab.url,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                IconButton(
                                    onClick = { viewModel.closeTab(tab.id) }
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Close,
                                        contentDescription = stringResource(R.string.cd_close_tab),
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showBookmarksSheet) {
        BookmarksSheet(
            bookmarks = uiState.bookmarks,
            onOpen = {
                showBookmarksSheet = false
                viewModel.loadUrlInActiveTab(it)
            },
            onDelete = viewModel::deleteBookmark,
            onDismiss = { showBookmarksSheet = false }
        )
    }

    if (showHistorySheet) {
        HistorySheet(
            history = uiState.history,
            onOpen = {
                showHistorySheet = false
                viewModel.loadUrlInActiveTab(it)
            },
            onClearAll = viewModel::clearBrowsingHistory,
            onDismiss = { showHistorySheet = false }
        )
    }
}

@Composable
private fun QuickNavChip(
    label: String,
    selected: Boolean,
    onClick: () -> Unit
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(999.dp),
        color = if (selected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceContainer,
        border = BorderStroke(
            1.dp,
            if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant
        ),
        modifier = Modifier
            .minimumInteractiveComponentSize()
            .height(32.dp)
    ) {
        Box(
            modifier = Modifier.padding(horizontal = 12.dp),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = if (selected) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1
            )
        }
    }
}

@Composable
private fun SiteSecurityDialog(
    info: SiteSecurityInfo,
    onToggleTrust: () -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        icon = {
            Icon(
                imageVector = if (info.isHttps) Icons.Rounded.GppGood else Icons.Rounded.NoEncryption,
                contentDescription = null,
                tint = if (info.isHttps) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.tertiary
            )
        },
        title = { Text(info.domain) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = when {
                        info.isLocalSandbox -> "Built-in offline PilotTab sandbox. Safe for practicing automated assessments and form filling."
                        info.isHttps -> "Connection uses encrypted HTTPS transport."
                        else -> "Unencrypted HTTP connection. Automation is blocked when HTTPS-Only mode is enabled."
                    },
                    style = MaterialTheme.typography.bodyMedium
                )
                Surface(
                    shape = MaterialTheme.shapes.small,
                    color = MaterialTheme.colorScheme.surfaceContainerHigh,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Trusted for Automation", style = MaterialTheme.typography.titleSmall)
                            Text(
                                text = if (info.isLocalSandbox) "Always trusted sandbox"
                                else "Allow scripts without re-prompting",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Switch(
                            checked = info.isTrustedForAutomation,
                            enabled = !info.isLocalSandbox,
                            onCheckedChange = { onToggleTrust() }
                        )
                    }
                }
                if (info.isPrivateSession) {
                    StatusPill(
                        text = "Private Session: History & DOM storage off",
                        containerColor = IncognitoAccent.copy(alpha = 0.2f),
                        contentColor = IncognitoAccent,
                        icon = Icons.Rounded.VisibilityOff
                    )
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text("Done") }
        }
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun BookmarksSheet(
    bookmarks: List<BookmarkEntity>,
    onOpen: (String) -> Unit,
    onDelete: (Long) -> Unit,
    onDismiss: () -> Unit
) {
    ModalBottomSheet(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text("Bookmarks", style = MaterialTheme.typography.titleLarge)
            if (bookmarks.isEmpty()) {
                Text(
                    "No bookmarks saved yet.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            } else {
                LazyColumn(
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.height(260.dp)
                ) {
                    items(bookmarks, key = { it.id }) { bm ->
                        Surface(
                            onClick = { onOpen(bm.url) },
                            shape = MaterialTheme.shapes.medium,
                            color = MaterialTheme.colorScheme.surfaceContainer,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(start = 14.dp, end = 4.dp, top = 8.dp, bottom = 8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    Icons.Rounded.Bookmark,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(10.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(bm.title, style = MaterialTheme.typography.titleSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    Text(bm.url, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                }
                                IconButton(onClick = { onDelete(bm.id) }) {
                                    Icon(Icons.Rounded.DeleteOutline, contentDescription = stringResource(R.string.cd_delete_item), modifier = Modifier.size(18.dp))
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun HistorySheet(
    history: List<HistoryEntity>,
    onOpen: (String) -> Unit,
    onClearAll: () -> Unit,
    onDismiss: () -> Unit
) {
    ModalBottomSheet(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Browsing History", style = MaterialTheme.typography.titleLarge)
                if (history.isNotEmpty()) {
                    TextButton(onClick = onClearAll) { Text("Clear") }
                }
            }
            if (history.isEmpty()) {
                Text(
                    "No browsing history recorded.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            } else {
                LazyColumn(
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.height(260.dp)
                ) {
                    items(history, key = { it.id }) { item ->
                        Surface(
                            onClick = { onOpen(item.url) },
                            shape = MaterialTheme.shapes.medium,
                            color = MaterialTheme.colorScheme.surfaceContainer,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Icon(
                                    Icons.Rounded.History,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(18.dp)
                                )
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(item.title, style = MaterialTheme.typography.titleSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    Text(item.url, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
