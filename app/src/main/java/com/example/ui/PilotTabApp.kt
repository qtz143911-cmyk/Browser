package com.example.ui

import androidx.activity.compose.BackHandler
import androidx.compose.animation.Crossfade
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AccountTree
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.Public
import androidx.compose.material.icons.outlined.Shield
import androidx.compose.material.icons.rounded.AccountTree
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.ui.components.ActionApprovalDialog
import com.example.ui.components.DomainApprovalDialog
import com.example.ui.screens.AutomateScreen
import com.example.ui.screens.BrowserScreen
import com.example.ui.screens.PinLockScreen
import com.example.ui.screens.SecurityScreen
import com.example.ui.screens.WorkflowsScreen
import com.example.ui.theme.PilotTabTheme
import com.example.ui.viewmodel.AppDestination
import com.example.ui.viewmodel.PilotTabViewModel
import kotlinx.coroutines.flow.collectLatest

private data class NavItem(
    val destination: AppDestination,
    val labelRes: Int,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val testTag: String
)

private val navItems = listOf(
    NavItem(AppDestination.BROWSER, R.string.nav_browser, Icons.Rounded.Public, Icons.Outlined.Public, "nav_browser"),
    NavItem(AppDestination.AUTOMATE, R.string.nav_automate, Icons.Rounded.AutoAwesome, Icons.Outlined.AutoAwesome, "nav_automate"),
    NavItem(AppDestination.WORKFLOWS, R.string.nav_workflows, Icons.Rounded.AccountTree, Icons.Outlined.AccountTree, "nav_workflows"),
    NavItem(AppDestination.SECURITY, R.string.nav_security, Icons.Rounded.Shield, Icons.Outlined.Shield, "nav_security")
)

@Composable
fun PilotTabApp(viewModel: PilotTabViewModel) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(Unit) {
        viewModel.snackbar.collectLatest { message ->
            snackbarHostState.showSnackbar(message)
        }
    }

    PilotTabTheme(themeMode = uiState.securitySettings.themeMode) {
        if (uiState.securitySettings.pinLockEnabled && !uiState.isUnlocked) {
            PinLockScreen(onVerifyPin = viewModel::attemptUnlockWithPin)
        } else {
            // Ensure Back returns to the Browser home tab before exiting app.
            BackHandler(enabled = uiState.activeDestination != AppDestination.BROWSER) {
                viewModel.navigateToDestination(AppDestination.BROWSER)
            }

            BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
                val useNavRail = maxWidth >= 840.dp

                Scaffold(
                    contentWindowInsets = WindowInsets.safeDrawing,
                    snackbarHost = { SnackbarHost(snackbarHostState) },
                    bottomBar = {
                        if (!useNavRail) {
                            NavigationBar(
                                containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
                                windowInsets = WindowInsets.navigationBars
                            ) {
                                navItems.forEach { item ->
                                    val selected = uiState.activeDestination == item.destination
                                    NavigationBarItem(
                                        selected = selected,
                                        onClick = { viewModel.navigateToDestination(item.destination) },
                                        icon = {
                                            Icon(
                                                imageVector = if (selected) item.selectedIcon else item.unselectedIcon,
                                                contentDescription = stringResource(item.labelRes)
                                            )
                                        },
                                        label = { Text(stringResource(item.labelRes)) },
                                        modifier = Modifier.testTag(item.testTag)
                                    )
                                }
                            }
                        }
                    }
                ) { innerPadding ->
                    Row(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(innerPadding)
                    ) {
                        if (useNavRail) {
                            NavigationRail(
                                containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
                                modifier = Modifier
                                    .statusBarsPadding()
                                    .windowInsetsPadding(WindowInsets.navigationBars)
                            ) {
                                navItems.forEach { item ->
                                    val selected = uiState.activeDestination == item.destination
                                    NavigationRailItem(
                                        selected = selected,
                                        onClick = { viewModel.navigateToDestination(item.destination) },
                                        icon = {
                                            Icon(
                                                imageVector = if (selected) item.selectedIcon else item.unselectedIcon,
                                                contentDescription = stringResource(item.labelRes)
                                            )
                                        },
                                        label = { Text(stringResource(item.labelRes)) },
                                        modifier = Modifier.testTag(item.testTag)
                                    )
                                }
                            }
                        }

                        Box(modifier = Modifier.weight(1f).fillMaxSize()) {
                            // Keep BrowserScreen mounted so the active WebView, form answers, and JS DOM target stay live during automation.
                            BrowserScreen(uiState = uiState, viewModel = viewModel)

                            if (uiState.activeDestination != AppDestination.BROWSER) {
                                Surface(
                                    color = MaterialTheme.colorScheme.background,
                                    modifier = Modifier.fillMaxSize()
                                ) {
                                    Crossfade(
                                        targetState = uiState.activeDestination,
                                        label = "secondary_screen_fade"
                                    ) { dest ->
                                        when (dest) {
                                            AppDestination.AUTOMATE -> AutomateScreen(uiState = uiState, viewModel = viewModel)
                                            AppDestination.WORKFLOWS -> WorkflowsScreen(uiState = uiState, viewModel = viewModel)
                                            AppDestination.SECURITY -> SecurityScreen(uiState = uiState, viewModel = viewModel)
                                            AppDestination.BROWSER -> Unit
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Human-in-the-loop domain authorization gate
            uiState.pendingDomainApproval?.let { req ->
                DomainApprovalDialog(
                    request = req,
                    onApproveOnce = { viewModel.approvePendingDomain(rememberInAllowlist = false) },
                    onApproveAndTrust = { viewModel.approvePendingDomain(rememberInAllowlist = true) },
                    onDismiss = viewModel::dismissPendingDomain
                )
            }

            // Human-in-the-loop step / sensitive action approval gate
            uiState.pendingActionApproval?.let { req ->
                ActionApprovalDialog(
                    request = req,
                    onApprove = { viewModel.resolveActionApproval(approved = true) },
                    onSkip = { viewModel.resolveActionApproval(approved = false) }
                )
            }
        }
    }
}
