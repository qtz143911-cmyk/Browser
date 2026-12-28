package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccountTree
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MenuAnchorType
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.ai.ActionType
import com.example.data.ai.SavedWorkflowStep
import com.example.data.local.AuditLogEntity
import com.example.data.local.PilotTabDatabase
import com.example.data.local.WorkflowEntity
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.SectionHeader
import com.example.ui.components.StatusPill
import com.example.ui.viewmodel.PilotTabUiState
import com.example.ui.viewmodel.PilotTabViewModel
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun WorkflowsScreen(
    uiState: PilotTabUiState,
    viewModel: PilotTabViewModel
) {
    var editingWorkflow by remember { mutableStateOf<WorkflowEntity?>(null) }
    var showCreateDialog by remember { mutableStateOf(false) }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            SectionHeader(
                title = "Automation Workflows",
                subtitle = "Repeatable macros stored securely on this device",
                trailing = {
                    Button(
                        onClick = { showCreateDialog = true },
                        modifier = Modifier.testTag("create_workflow_button")
                    ) {
                        Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("New")
                    }
                }
            )
        }

        if (uiState.workflows.isEmpty()) {
            item {
                EmptyStateCard(
                    icon = Icons.Rounded.AccountTree,
                    title = "No Workflows Yet",
                    description = "Save an AI-generated action plan from the Automate tab or build a custom step macro here.",
                    actionLabel = "Create Workflow",
                    onAction = { showCreateDialog = true }
                )
            }
        } else {
            items(uiState.workflows, key = { it.id }) { wf ->
                WorkflowCard(
                    workflow = wf,
                    onRun = { viewModel.loadWorkflowIntoAutomate(wf) },
                    onEdit = { editingWorkflow = wf },
                    onDelete = { viewModel.deleteWorkflow(wf.id) }
                )
            }
        }

        item {
            Spacer(modifier = Modifier.height(6.dp))
            SectionHeader(
                title = "Execution Audit Log",
                subtitle = "Non-sensitive summary of past runs",
                trailing = {
                    if (uiState.auditLogs.isNotEmpty()) {
                        TextButton(onClick = viewModel::clearAuditLogs) {
                            Text("Clear")
                        }
                    }
                }
            )
        }

        if (uiState.auditLogs.isEmpty()) {
            item {
                EmptyStateCard(
                    icon = Icons.Rounded.History,
                    title = "No Runs Recorded",
                    description = "Completed automation steps and security gate decisions are logged here without storing sensitive form values."
                )
            }
        } else {
            items(uiState.auditLogs, key = { it.id }) { log ->
                AuditLogCard(log = log)
            }
        }
    }

    if (showCreateDialog) {
        WorkflowEditorDialog(
            initial = null,
            onSave = { name, desc, domain, goal, steps ->
                viewModel.saveCustomWorkflow(
                    id = 0,
                    name = name,
                    description = desc,
                    targetDomain = domain,
                    goalPrompt = goal,
                    steps = steps
                )
                showCreateDialog = false
            },
            onDismiss = { showCreateDialog = false }
        )
    }

    editingWorkflow?.let { wf ->
        WorkflowEditorDialog(
            initial = wf,
            onSave = { name, desc, domain, goal, steps ->
                viewModel.saveCustomWorkflow(
                    id = wf.id,
                    name = name,
                    description = desc,
                    targetDomain = domain,
                    goalPrompt = goal,
                    steps = steps
                )
                editingWorkflow = null
            },
            onDismiss = { editingWorkflow = null }
        )
    }
}

@Composable
private fun WorkflowCard(
    workflow: WorkflowEntity,
    onRun: () -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit
) {
    val steps = remember(workflow.stepsJson) { PilotTabDatabase.decodeSteps(workflow.stepsJson) }
    val sensitiveCount = steps.count { it.sensitive }

    Surface(
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surfaceContainer,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top
            ) {
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                        text = workflow.name,
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = workflow.description,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                IconButton(onClick = onEdit) {
                    Icon(
                        imageVector = Icons.Rounded.Edit,
                        contentDescription = stringResource(R.string.cd_edit_workflow),
                        modifier = Modifier.size(18.dp)
                    )
                }
                IconButton(onClick = onDelete) {
                    Icon(
                        imageVector = Icons.Rounded.DeleteOutline,
                        contentDescription = stringResource(R.string.cd_delete_item),
                        modifier = Modifier.size(18.dp)
                    )
                }
            }

            Row(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                StatusPill(
                    text = workflow.targetDomain,
                    containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                    contentColor = MaterialTheme.colorScheme.onSurfaceVariant
                )
                StatusPill(
                    text = "${steps.size} steps",
                    containerColor = MaterialTheme.colorScheme.primaryContainer,
                    contentColor = MaterialTheme.colorScheme.onPrimaryContainer
                )
                if (sensitiveCount > 0) {
                    StatusPill(
                        text = "$sensitiveCount gated",
                        containerColor = MaterialTheme.colorScheme.tertiaryContainer,
                        contentColor = MaterialTheme.colorScheme.onTertiaryContainer,
                        icon = Icons.Rounded.Shield
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Loaded ${workflow.runCount} time(s)",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Button(
                    onClick = onRun,
                    modifier = Modifier.testTag("run_workflow_${workflow.id}")
                ) {
                    Icon(Icons.Rounded.PlayArrow, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Load Plan")
                }
            }
        }
    }
}

@Composable
private fun AuditLogCard(log: AuditLogEntity) {
    val formatter = remember { SimpleDateFormat("MMM d, HH:mm", Locale.getDefault()) }
    Surface(
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.padding(12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Text(
                    text = log.goalSummary,
                    style = MaterialTheme.typography.titleSmall,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = "${log.domain} · ${log.stepsExecuted}/${log.stepsTotal} steps · ${log.securityMode}",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Column(horizontalAlignment = Alignment.End) {
                StatusPill(
                    text = log.status,
                    containerColor = if (log.status == "Completed") MaterialTheme.colorScheme.secondaryContainer
                    else MaterialTheme.colorScheme.tertiaryContainer,
                    contentColor = if (log.status == "Completed") MaterialTheme.colorScheme.onSecondaryContainer
                    else MaterialTheme.colorScheme.onTertiaryContainer
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = formatter.format(Date(log.timestamp)),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun WorkflowEditorDialog(
    initial: WorkflowEntity?,
    onSave: (String, String, String, String, List<SavedWorkflowStep>) -> Unit,
    onDismiss: () -> Unit
) {
    var name by remember { mutableStateOf(initial?.name.orEmpty()) }
    var description by remember { mutableStateOf(initial?.description.orEmpty()) }
    var domain by remember { mutableStateOf(initial?.targetDomain ?: "lab.pilottab.internal") }
    var goal by remember { mutableStateOf(initial?.goalPrompt.orEmpty()) }
    val steps = remember {
        mutableStateListOf<SavedWorkflowStep>().apply {
            if (initial != null) {
                addAll(PilotTabDatabase.decodeSteps(initial.stepsJson))
            }
        }
    }

    var newType by remember { mutableStateOf(ActionType.CLICK) }
    var newSelector by remember { mutableStateOf("") }
    var newValue by remember { mutableStateOf("") }
    var newReason by remember { mutableStateOf("") }
    var newSensitive by remember { mutableStateOf(false) }
    var typeMenuOpen by remember { mutableStateOf(false) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (initial == null) "New Workflow" else "Edit Workflow") },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Name") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = description,
                    onValueChange = { description = it },
                    label = { Text("Description") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = domain,
                    onValueChange = { domain = it },
                    label = { Text("Target Domain") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = goal,
                    onValueChange = { goal = it },
                    label = { Text("AI Goal Prompt") },
                    minLines = 2,
                    modifier = Modifier.fillMaxWidth()
                )

                Text(
                    text = "Steps (${steps.size})",
                    style = MaterialTheme.typography.titleSmall,
                    modifier = Modifier.padding(top = 6.dp)
                )
                steps.forEachIndexed { i, step ->
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerHigh,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(start = 10.dp, end = 2.dp, top = 4.dp, bottom = 4.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "${i + 1}. ${step.type.wireName} ${step.selector}",
                                style = MaterialTheme.typography.labelSmall,
                                modifier = Modifier.weight(1f),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            IconButton(onClick = { steps.removeAt(i) }) {
                                Icon(Icons.Rounded.DeleteOutline, null, modifier = Modifier.size(16.dp))
                            }
                        }
                    }
                }

                ExposedDropdownMenuBox(
                    expanded = typeMenuOpen,
                    onExpandedChange = { typeMenuOpen = it }
                ) {
                    OutlinedTextField(
                        value = newType.displayLabel,
                        onValueChange = {},
                        readOnly = true,
                        label = { Text("Add Step Action") },
                        trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = typeMenuOpen) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .menuAnchor(MenuAnchorType.PrimaryNotEditable)
                    )
                    ExposedDropdownMenu(
                        expanded = typeMenuOpen,
                        onDismissRequest = { typeMenuOpen = false }
                    ) {
                        ActionType.entries.forEach { actionType ->
                            DropdownMenuItem(
                                text = { Text(actionType.displayLabel) },
                                onClick = {
                                    newType = actionType
                                    typeMenuOpen = false
                                }
                            )
                        }
                    }
                }
                OutlinedTextField(
                    value = newSelector,
                    onValueChange = { newSelector = it },
                    label = { Text("CSS Selector (e.g. #submit-btn)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                if (newType == ActionType.TYPE || newType == ActionType.SELECT) {
                    OutlinedTextField(
                        value = newValue,
                        onValueChange = { newValue = it },
                        label = { Text("Value") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
                OutlinedTextField(
                    value = newReason,
                    onValueChange = { newReason = it },
                    label = { Text("Step Note") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Pause for approval", style = MaterialTheme.typography.bodySmall)
                    Switch(checked = newSensitive, onCheckedChange = { newSensitive = it })
                }
                OutlinedButton(
                    onClick = {
                        steps.add(
                            SavedWorkflowStep(
                                type = newType,
                                selector = newSelector.trim(),
                                value = newValue,
                                reason = newReason.trim().ifBlank { "Execute ${newType.displayLabel}" },
                                sensitive = newSensitive
                            )
                        )
                        newSelector = ""
                        newValue = ""
                        newReason = ""
                        newSensitive = false
                    },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("Append Step")
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { onSave(name, description, domain, goal, steps.toList()) },
                enabled = name.isNotBlank()
            ) {
                Text("Save")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}
