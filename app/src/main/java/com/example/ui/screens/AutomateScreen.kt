package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.BookmarkAdd
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Code
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material.icons.rounded.Terminal
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.R
import com.example.data.ai.ActionStatus
import com.example.data.ai.LogLevel
import com.example.data.ai.PlannedAction
import com.example.data.ai.SecurityMode
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.SectionHeader
import com.example.ui.components.StatusPill
import com.example.ui.viewmodel.AppDestination
import com.example.ui.viewmodel.PilotTabUiState
import com.example.ui.viewmodel.PilotTabViewModel
import com.example.ui.viewmodel.PlanUiState

@Composable
fun AutomateScreen(
    uiState: PilotTabUiState,
    viewModel: PilotTabViewModel
) {
    var showSaveDialog by remember { mutableStateOf(false) }
    val previewPainter = if (LocalInspectionMode.current) {
        painterResource(R.drawable.img_automation_hero_1798473697787)
    } else null

    val presetPrompts = listOf(
        "Complete the assessment quiz and pause before grading",
        "Fill out the form using my profile and skip password fields",
        "Check off the first two high-priority compliance tasks",
        "Scroll down and summarize the key content on this page"
    )

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Hero Header Banner
        item {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(16f / 7.5f)
                    .clip(MaterialTheme.shapes.large)
            ) {
                AsyncImage(
                    model = R.drawable.img_automation_hero_1798473697787,
                    contentDescription = stringResource(R.string.cd_hero_banner),
                    placeholder = previewPainter,
                    error = previewPainter,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.verticalGradient(
                                colors = listOf(
                                    Color.Black.copy(alpha = 0.2f),
                                    Color(0xFF0B0F17).copy(alpha = 0.88f)
                                )
                            )
                        )
                )
                Column(
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    StatusPill(
                        text = uiState.securitySettings.securityMode.label,
                        containerColor = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.92f),
                        contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
                        icon = Icons.Rounded.Shield
                    )
                    Text(
                        text = "AI Automation Studio",
                        style = MaterialTheme.typography.headlineMedium,
                        color = Color.White
                    )
                    Text(
                        text = "Inspect sanitized DOM, generate plans, and execute with approval gates.",
                        style = MaterialTheme.typography.bodySmall,
                        color = Color(0xFFCBD5E1)
                    )
                }
            }
        }

        // Active Page DOM Context Card
        item {
            Surface(
                shape = MaterialTheme.shapes.medium,
                color = MaterialTheme.colorScheme.surfaceContainer,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = MaterialTheme.colorScheme.primaryContainer,
                        modifier = Modifier.size(40.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Code,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onPrimaryContainer,
                            modifier = Modifier.padding(10.dp)
                        )
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = uiState.activeTab.title.ifBlank { "Active Tab" },
                            style = MaterialTheme.typography.titleSmall,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        val snap = uiState.latestSnapshot
                        val meta = if (snap != null && snap.url == uiState.activeTab.url) {
                            "${snap.elements.size} elements · ${snap.redactedCount} protected field(s) redacted"
                        } else {
                            uiState.currentSiteSecurity.domain
                        }
                        Text(
                            text = meta,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    OutlinedButton(
                        onClick = { viewModel.scanActivePageDom() },
                        modifier = Modifier.testTag("scan_dom_button")
                    ) {
                        Text("Scan")
                    }
                }
            }
        }

        // Task Goal Composer
        item {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = uiState.goalInput,
                    onValueChange = viewModel::updateGoalInput,
                    label = { Text("Describe the website task") },
                    placeholder = { Text("e.g. Complete the assessment quiz accurately and pause before submitting") },
                    minLines = 2,
                    maxLines = 4,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("goal_input_field")
                )

                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    itemsIndexed(presetPrompts) { idx, preset ->
                        AssistChip(
                            onClick = { viewModel.updateGoalInput(preset) },
                            label = {
                                Text(
                                    text = when (idx) {
                                        0 -> "Quiz Solver"
                                        1 -> "Safe Autofill"
                                        2 -> "Checklist"
                                        else -> "Summarize"
                                    },
                                    style = MaterialTheme.typography.labelSmall
                                )
                            },
                            leadingIcon = {
                                Icon(
                                    imageVector = Icons.Rounded.AutoAwesome,
                                    contentDescription = null,
                                    modifier = Modifier.size(14.dp)
                                )
                            },
                            modifier = Modifier.testTag("preset_chip_$idx")
                        )
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Button(
                        onClick = { viewModel.generateAiPlan() },
                        enabled = uiState.planState !is PlanUiState.Scanning &&
                            uiState.planState !is PlanUiState.Generating &&
                            !uiState.isExecutingPlan,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("generate_plan_button")
                    ) {
                        Icon(Icons.Rounded.AutoAwesome, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(stringResource(R.string.action_plan))
                    }
                    OutlinedButton(
                        onClick = { viewModel.navigateToDestination(AppDestination.BROWSER) },
                        modifier = Modifier.testTag("jump_to_browser_button")
                    ) {
                        Text("View Page")
                    }
                }
            }
        }

        // Plan State Banner & Queue
        when (val state = uiState.planState) {
            is PlanUiState.Idle -> item {
                EmptyStateCard(
                    icon = Icons.Rounded.AutoAwesome,
                    title = "Ready to Automate",
                    description = "Open any page (or the built-in Assessment Lab), describe your goal above, and Gemini will build an auditable step-by-step plan."
                )
            }

            is PlanUiState.Scanning -> item {
                Surface(
                    shape = MaterialTheme.shapes.large,
                    color = MaterialTheme.colorScheme.surfaceContainer,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(18.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        CircularProgressIndicator(modifier = Modifier.size(22.dp), strokeWidth = 2.5.dp)
                        Text(state.message, style = MaterialTheme.typography.bodyMedium)
                    }
                }
            }

            is PlanUiState.Generating -> item {
                Surface(
                    shape = MaterialTheme.shapes.large,
                    color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.4f),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.5f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(18.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(22.dp),
                            strokeWidth = 2.5.dp,
                            color = MaterialTheme.colorScheme.primary
                        )
                        Column {
                            Text("Planning secure actions with Gemini…", style = MaterialTheme.typography.titleSmall)
                            Text(
                                text = if (state.bytesReceived > 0) "Streaming structured JSON (${state.bytesReceived} chars)"
                                else "Analyzing visible text & interactive selectors",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }

            is PlanUiState.Error -> item {
                Surface(
                    shape = MaterialTheme.shapes.large,
                    color = MaterialTheme.colorScheme.errorContainer,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(16.dp),
                        verticalAlignment = Alignment.Top,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.ErrorOutline,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onErrorContainer
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Planning Error",
                                style = MaterialTheme.typography.titleSmall,
                                color = MaterialTheme.colorScheme.onErrorContainer
                            )
                            Text(
                                text = state.message,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onErrorContainer
                            )
                        }
                    }
                }
            }

            is PlanUiState.Ready -> {
                item {
                    Surface(
                        shape = MaterialTheme.shapes.large,
                        color = MaterialTheme.colorScheme.surfaceContainerHigh,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "Action Plan (${state.plan.actions.size} steps)",
                                    style = MaterialTheme.typography.titleMedium
                                )
                                StatusPill(
                                    text = state.plan.modelUsed.ifBlank { "AI Plan" },
                                    containerColor = MaterialTheme.colorScheme.primaryContainer,
                                    contentColor = MaterialTheme.colorScheme.onPrimaryContainer
                                )
                            }
                            Text(
                                text = state.plan.summary,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                if (uiState.isExecutingPlan) {
                                    Button(
                                        onClick = viewModel::stopExecution,
                                        colors = ButtonDefaults.buttonColors(
                                            containerColor = MaterialTheme.colorScheme.error,
                                            contentColor = MaterialTheme.colorScheme.onError
                                        ),
                                        modifier = Modifier
                                            .weight(1f)
                                            .testTag("stop_plan_button")
                                    ) {
                                        Icon(Icons.Rounded.Stop, contentDescription = null, modifier = Modifier.size(18.dp))
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text(stringResource(R.string.action_stop))
                                    }
                                } else {
                                    Button(
                                        onClick = { viewModel.runCurrentPlan(singleStepOnly = false) },
                                        enabled = state.plan.actions.isNotEmpty() &&
                                            uiState.securitySettings.securityMode != SecurityMode.INSPECT_ONLY,
                                        colors = ButtonDefaults.buttonColors(
                                            containerColor = MaterialTheme.colorScheme.secondary,
                                            contentColor = MaterialTheme.colorScheme.onSecondary
                                        ),
                                        modifier = Modifier
                                            .weight(1f)
                                            .testTag("run_plan_button")
                                    ) {
                                        Icon(Icons.Rounded.PlayArrow, contentDescription = null, modifier = Modifier.size(18.dp))
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text(stringResource(R.string.action_run_all))
                                    }
                                    OutlinedButton(
                                        onClick = { viewModel.runCurrentPlan(singleStepOnly = true) },
                                        enabled = state.plan.actions.isNotEmpty() &&
                                            uiState.securitySettings.securityMode != SecurityMode.INSPECT_ONLY,
                                        modifier = Modifier.testTag("step_next_button")
                                    ) {
                                        Icon(Icons.Rounded.SkipNext, contentDescription = null, modifier = Modifier.size(18.dp))
                                    }
                                }
                                IconButton(
                                    onClick = viewModel::resetPlanStatuses,
                                    enabled = !uiState.isExecutingPlan,
                                    modifier = Modifier.testTag("reset_plan_button")
                                ) {
                                    Icon(Icons.Rounded.Refresh, contentDescription = "Reset step statuses")
                                }
                                IconButton(
                                    onClick = { showSaveDialog = true },
                                    enabled = state.plan.actions.isNotEmpty(),
                                    modifier = Modifier.testTag("save_workflow_button")
                                ) {
                                    Icon(Icons.Rounded.BookmarkAdd, contentDescription = stringResource(R.string.action_save_workflow))
                                }
                            }
                        }
                    }
                }

                itemsIndexed(state.plan.actions, key = { _, a -> a.id }) { idx, action ->
                    ActionStepCard(
                        stepNumber = idx + 1,
                        action = action,
                        onRemove = { viewModel.removePlanAction(action.id) }
                    )
                }
            }
        }

        // Execution Console Log
        item {
            SectionHeader(
                title = "Execution Console",
                subtitle = "Live DOM feedback & security events",
                trailing = {
                    if (uiState.executionLogs.isNotEmpty()) {
                        TextButton(onClick = viewModel::clearLogs) { Text("Clear") }
                    }
                }
            )
        }

        item {
            Surface(
                shape = MaterialTheme.shapes.medium,
                color = MaterialTheme.colorScheme.surfaceContainerLowest,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    if (uiState.executionLogs.isEmpty()) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                Icons.Rounded.Terminal,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = "Console idle. Actions and redaction events appear here.",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    } else {
                        uiState.executionLogs.take(16).forEach { entry ->
                            val accent = when (entry.level) {
                                LogLevel.SUCCESS -> MaterialTheme.colorScheme.secondary
                                LogLevel.ACTION -> MaterialTheme.colorScheme.primary
                                LogLevel.SECURITY -> MaterialTheme.colorScheme.tertiary
                                LogLevel.WARN -> MaterialTheme.colorScheme.tertiary
                                LogLevel.ERROR -> MaterialTheme.colorScheme.error
                                LogLevel.INFO -> MaterialTheme.colorScheme.onSurfaceVariant
                            }
                            Text(
                                text = "[${entry.level.name}] ${entry.message}",
                                style = MaterialTheme.typography.labelSmall,
                                color = accent
                            )
                        }
                    }
                }
            }
        }
    }

    if (showSaveDialog) {
        var name by remember { mutableStateOf("") }
        var desc by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showSaveDialog = false },
            title = { Text("Save as Reusable Workflow") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = name,
                        onValueChange = { name = it },
                        label = { Text("Workflow Name") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = desc,
                        onValueChange = { desc = it },
                        label = { Text("Description (optional)") },
                        minLines = 2,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        viewModel.saveCurrentPlanAsWorkflow(name, desc)
                        showSaveDialog = false
                    },
                    enabled = name.isNotBlank()
                ) {
                    Text("Save")
                }
            },
            dismissButton = {
                TextButton(onClick = { showSaveDialog = false }) { Text("Cancel") }
            }
        )
    }
}

@Composable
private fun ActionStepCard(
    stepNumber: Int,
    action: PlannedAction,
    onRemove: () -> Unit
) {
    val borderColor = when (action.status) {
        ActionStatus.RUNNING, ActionStatus.AWAITING_APPROVAL -> MaterialTheme.colorScheme.primary
        ActionStatus.DONE -> MaterialTheme.colorScheme.secondary.copy(alpha = 0.6f)
        ActionStatus.FAILED -> MaterialTheme.colorScheme.error
        else -> MaterialTheme.colorScheme.outlineVariant
    }

    Surface(
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surfaceContainer,
        border = BorderStroke(1.dp, borderColor),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.padding(start = 12.dp, top = 10.dp, bottom = 10.dp, end = 4.dp),
            verticalAlignment = Alignment.Top,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Surface(
                shape = RoundedCornerShape(8.dp),
                color = when (action.status) {
                    ActionStatus.DONE -> MaterialTheme.colorScheme.secondaryContainer
                    ActionStatus.FAILED -> MaterialTheme.colorScheme.errorContainer
                    else -> MaterialTheme.colorScheme.surfaceContainerHigh
                },
                modifier = Modifier.size(30.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    when (action.status) {
                        ActionStatus.DONE -> Icon(Icons.Rounded.CheckCircle, null, tint = MaterialTheme.colorScheme.secondary, modifier = Modifier.size(16.dp))
                        ActionStatus.RUNNING -> CircularProgressIndicator(modifier = Modifier.size(14.dp), strokeWidth = 2.dp)
                        ActionStatus.FAILED -> Icon(Icons.Rounded.ErrorOutline, null, tint = MaterialTheme.colorScheme.error, modifier = Modifier.size(16.dp))
                        ActionStatus.AWAITING_APPROVAL -> Icon(Icons.Rounded.WarningAmber, null, tint = MaterialTheme.colorScheme.tertiary, modifier = Modifier.size(16.dp))
                        else -> Text("$stepNumber", style = MaterialTheme.typography.labelMedium)
                    }
                }
            }

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    StatusPill(
                        text = action.type.wireName,
                        containerColor = MaterialTheme.colorScheme.primaryContainer,
                        contentColor = MaterialTheme.colorScheme.onPrimaryContainer
                    )
                    if (action.sensitive) {
                        StatusPill(
                            text = "REVIEW GATE",
                            containerColor = MaterialTheme.colorScheme.tertiaryContainer,
                            contentColor = MaterialTheme.colorScheme.onTertiaryContainer,
                            icon = Icons.Rounded.Shield
                        )
                    }
                }
                Text(
                    text = action.reason,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )
                if (action.selector.isNotBlank()) {
                    Text(
                        text = "target: ${action.selector}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                if (action.value.isNotBlank()) {
                    Text(
                        text = "value: \"${action.value}\"",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.secondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                AnimatedVisibility(visible = action.resultNote.isNotBlank()) {
                    Text(
                        text = action.resultNote,
                        style = MaterialTheme.typography.labelSmall,
                        color = if (action.status == ActionStatus.FAILED) MaterialTheme.colorScheme.error
                        else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            IconButton(onClick = onRemove) {
                Icon(
                    imageVector = Icons.Rounded.DeleteOutline,
                    contentDescription = stringResource(R.string.cd_delete_item),
                    modifier = Modifier.size(18.dp),
                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}
