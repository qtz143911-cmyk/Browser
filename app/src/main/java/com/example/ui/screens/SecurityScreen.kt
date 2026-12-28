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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CleaningServices
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.R
import com.example.data.ai.AutofillProfile
import com.example.data.ai.SecurityMode
import com.example.ui.components.SectionHeader
import com.example.ui.components.StatusPill
import com.example.ui.theme.ThemeMode
import com.example.ui.viewmodel.PilotTabUiState
import com.example.ui.viewmodel.PilotTabViewModel

@Composable
fun SecurityScreen(
    uiState: PilotTabUiState,
    viewModel: PilotTabViewModel
) {
    val settings = uiState.securitySettings
    var newDomainText by remember { mutableStateOf("") }
    var showPinSetupDialog by remember { mutableStateOf(false) }

    var profileName by remember { mutableStateOf(settings.autofillProfile.displayName) }
    var profileEmail by remember { mutableStateOf(settings.autofillProfile.email) }
    var profileOrg by remember { mutableStateOf(settings.autofillProfile.organization) }
    var profileRole by remember { mutableStateOf(settings.autofillProfile.roleTitle) }

    LaunchedEffect(settings.autofillProfile) {
        profileName = settings.autofillProfile.displayName
        profileEmail = settings.autofillProfile.email
        profileOrg = settings.autofillProfile.organization
        profileRole = settings.autofillProfile.roleTitle
    }

    val previewPainter = if (LocalInspectionMode.current) {
        painterResource(R.drawable.img_security_shield_1798473698245)
    } else null

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Security Shield Header Card
        item {
            Surface(
                shape = MaterialTheme.shapes.large,
                color = MaterialTheme.colorScheme.surfaceContainer,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.secondary.copy(alpha = 0.45f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    AsyncImage(
                        model = R.drawable.img_security_shield_1798473698245,
                        contentDescription = stringResource(R.string.cd_security_shield),
                        placeholder = previewPainter,
                        error = previewPainter,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .size(64.dp)
                            .clip(RoundedCornerShape(16.dp))
                    )
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        StatusPill(
                            text = if (settings.pinLockEnabled) "LOCK + REDACTION ON" else "REDACTION ACTIVE",
                            containerColor = MaterialTheme.colorScheme.secondaryContainer,
                            contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
                            icon = Icons.Rounded.Shield
                        )
                        Text(
                            text = "Secured Access Center",
                            style = MaterialTheme.typography.titleLarge
                        )
                        Text(
                            text = "Control what AI sees, which domains allow scripts, and lock local data.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }

        // Automation Execution Mode
        item {
            SectionHeader(
                title = "Automation Gate Mode",
                subtitle = "Choose how PilotTab asks before acting on websites"
            )
        }
        item {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                SecurityMode.entries.forEach { mode ->
                    val selected = settings.securityMode == mode
                    Surface(
                        onClick = { viewModel.setSecurityMode(mode) },
                        shape = MaterialTheme.shapes.medium,
                        color = if (selected) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f)
                        else MaterialTheme.colorScheme.surfaceContainer,
                        border = BorderStroke(
                            if (selected) 1.5.dp else 1.dp,
                            if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("security_mode_${mode.name.lowercase()}")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            RadioButton(selected = selected, onClick = null)
                            Spacer(modifier = Modifier.width(8.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(mode.label, style = MaterialTheme.typography.titleSmall)
                                Text(
                                    mode.subtitle,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            }
        }

        // Data & Privacy Guardrails
        item {
            SectionHeader(
                title = "Data Protection Shields",
                subtitle = "Applied automatically before DOM snapshots leave WebView"
            )
        }
        item {
            Surface(
                shape = MaterialTheme.shapes.large,
                color = MaterialTheme.colorScheme.surfaceContainer,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp)) {
                    SecurityToggleRow(
                        title = "Block Password & Payment Fields",
                        subtitle = "Never expose or fill password, card, CVV, or token inputs",
                        checked = settings.blockSensitiveFields,
                        onCheckedChange = viewModel::setBlockSensitiveFields,
                        testTag = "toggle_block_sensitive"
                    )
                    SecurityToggleRow(
                        title = "Redact Emails & Phones in Snapshots",
                        subtitle = "Mask visible PII text before sending context to AI",
                        checked = settings.redactPiiInSnapshot,
                        onCheckedChange = viewModel::setRedactPii,
                        testTag = "toggle_redact_pii"
                    )
                    SecurityToggleRow(
                        title = "HTTPS-Only Automation",
                        subtitle = "Prevent script execution on unencrypted HTTP websites",
                        checked = settings.httpsOnlyAutomation,
                        onCheckedChange = viewModel::setHttpsOnlyAutomation,
                        testTag = "toggle_https_only"
                    )
                    SecurityToggleRow(
                        title = "Highlight Element Before Action",
                        subtitle = "Visually outline target DOM nodes before clicking or typing",
                        checked = settings.highlightBeforeAction,
                        onCheckedChange = viewModel::setHighlightBeforeAction,
                        testTag = "toggle_highlight_element"
                    )
                }
            }
        }

        // Secured App Access Lock (PIN)
        item {
            Surface(
                shape = MaterialTheme.shapes.large,
                color = MaterialTheme.colorScheme.surfaceContainer,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            Icons.Rounded.Lock,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.secondary
                        )
                        Text("App Access PIN Lock", style = MaterialTheme.typography.titleMedium)
                    }
                    Text(
                        text = "Protect saved workflows, audit logs, and open browser tabs with a salted SHA-256 4-digit PIN.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        if (settings.pinLockEnabled) {
                            Button(
                                onClick = viewModel::lockNow,
                                modifier = Modifier.testTag("lock_now_button")
                            ) {
                                Text("Lock Now")
                            }
                            OutlinedButton(
                                onClick = viewModel::disablePinLock,
                                modifier = Modifier.testTag("disable_pin_button")
                            ) {
                                Text("Disable PIN")
                            }
                        } else {
                            Button(
                                onClick = { showPinSetupDialog = true },
                                modifier = Modifier.testTag("setup_pin_button")
                            ) {
                                Text("Set 4-Digit PIN")
                            }
                        }
                    }
                }
            }
        }

        // Trusted Domains Allowlist
        item {
            SectionHeader(
                title = "Trusted Domains Allowlist",
                subtitle = "Automation only runs automatically on approved HTTPS domains"
            )
        }
        item {
            Surface(
                shape = MaterialTheme.shapes.large,
                color = MaterialTheme.colorScheme.surfaceContainer,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedTextField(
                            value = newDomainText,
                            onValueChange = { newDomainText = it },
                            label = { Text("Add domain (e.g. docs.example.org)") },
                            singleLine = true,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("add_domain_input")
                        )
                        Button(
                            onClick = {
                                viewModel.addTrustedDomain(newDomainText)
                                newDomainText = ""
                            },
                            enabled = newDomainText.isNotBlank(),
                            modifier = Modifier.testTag("add_domain_button")
                        ) {
                            Icon(Icons.Rounded.Add, contentDescription = "Add trusted domain", modifier = Modifier.size(18.dp))
                        }
                    }
                    uiState.trustedDomains.forEach { td ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 2.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(td.domain, style = MaterialTheme.typography.labelMedium)
                                Text(
                                    td.note,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            if (td.domain != "lab.pilottab.internal") {
                                IconButton(onClick = { viewModel.removeTrustedDomain(td.domain) }) {
                                    Icon(
                                        Icons.Rounded.DeleteOutline,
                                        contentDescription = stringResource(R.string.cd_delete_item),
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            } else {
                                StatusPill(
                                    text = "BUILT-IN",
                                    containerColor = MaterialTheme.colorScheme.secondaryContainer,
                                    contentColor = MaterialTheme.colorScheme.onSecondaryContainer
                                )
                            }
                        }
                    }
                }
            }
        }

        // Local Non-Sensitive Autofill Profile
        item {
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
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(Icons.Rounded.Person, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                        Text("Local Autofill Profile", style = MaterialTheme.typography.titleMedium)
                    }
                    Text(
                        text = "Non-sensitive contact fields only (never store passwords or card numbers here).",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    OutlinedTextField(
                        value = profileName,
                        onValueChange = { profileName = it },
                        label = { Text("Display Name") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = profileEmail,
                        onValueChange = { profileEmail = it },
                        label = { Text("Work Email") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = profileOrg,
                            onValueChange = { profileOrg = it },
                            label = { Text("Organization") },
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedTextField(
                            value = profileRole,
                            onValueChange = { profileRole = it },
                            label = { Text("Role / Title") },
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                    }
                    Button(
                        onClick = {
                            viewModel.saveAutofillProfile(
                                AutofillProfile(profileName, profileEmail, profileOrg, profileRole)
                            )
                        },
                        modifier = Modifier
                            .align(Alignment.End)
                            .testTag("save_profile_button")
                    ) {
                        Text("Save Profile")
                    }
                }
            }
        }

        // Appearance & Data Hygiene
        item {
            SectionHeader(title = "Appearance & Data Hygiene")
        }
        item {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                    ThemeMode.entries.forEachIndexed { idx, mode ->
                        SegmentedButton(
                            selected = settings.themeMode == mode,
                            onClick = { viewModel.setThemeMode(mode) },
                            shape = SegmentedButtonDefaults.itemShape(index = idx, count = ThemeMode.entries.size)
                        ) {
                            Text(mode.name.lowercase().replaceFirstChar { it.uppercase() })
                        }
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedButton(
                        onClick = viewModel::clearBrowsingHistory,
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(Icons.Rounded.CleaningServices, null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Clear History")
                    }
                    OutlinedButton(
                        onClick = viewModel::clearCookiesAndCache,
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.error),
                        modifier = Modifier.weight(1f)
                    ) {
                        Text("Wipe Cookies")
                    }
                }
            }
        }

        item { Spacer(modifier = Modifier.height(12.dp)) }
    }

    if (showPinSetupDialog) {
        var pin1 by remember { mutableStateOf("") }
        var pin2 by remember { mutableStateOf("") }
        val valid = pin1.length == 4 && pin1.all { it.isDigit() } && pin1 == pin2

        AlertDialog(
            onDismissRequest = { showPinSetupDialog = false },
            title = { Text("Create 4-Digit Access PIN") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = pin1,
                        onValueChange = { if (it.length <= 4 && it.all(Char::isDigit)) pin1 = it },
                        label = { Text("Enter 4-digit PIN") },
                        visualTransformation = PasswordVisualTransformation(),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = pin2,
                        onValueChange = { if (it.length <= 4 && it.all(Char::isDigit)) pin2 = it },
                        label = { Text("Confirm PIN") },
                        visualTransformation = PasswordVisualTransformation(),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        viewModel.enablePinLock(pin1)
                        showPinSetupDialog = false
                    },
                    enabled = valid
                ) {
                    Text("Enable Lock")
                }
            },
            dismissButton = {
                TextButton(onClick = { showPinSetupDialog = false }) { Text("Cancel") }
            }
        )
    }
}

@Composable
private fun SecurityToggleRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    testTag: String
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
            Text(title, style = MaterialTheme.typography.titleSmall)
            Text(
                subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            modifier = Modifier.testTag(testTag)
        )
    }
}
