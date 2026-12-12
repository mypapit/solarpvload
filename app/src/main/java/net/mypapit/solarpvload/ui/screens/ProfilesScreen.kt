package net.mypapit.solarpvload.ui.screens

import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.BookmarkAdd
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import net.mypapit.solarpvload.data.local.entities.ApplianceLoadEntity
import net.mypapit.solarpvload.data.local.entities.SolarProfileEntity
import net.mypapit.solarpvload.domain.Formatters
import net.mypapit.solarpvload.domain.model.BatteryType
import net.mypapit.solarpvload.domain.model.Severity
import net.mypapit.solarpvload.ui.SolarUiState
import net.mypapit.solarpvload.ui.components.VerdictBadge
import net.mypapit.solarpvload.ui.theme.TabularCodeStyle

@Composable
fun ProfilesScreen(
    uiState: SolarUiState,
    initialSection: Int = 0,
    onOpenSaveDialog: () -> Unit,
    onLoadProfile: (SolarProfileEntity) -> Unit,
    onDeleteProfile: (SolarProfileEntity) -> Unit,
    onAddAppliance: (name: String, watts: Double, hours: Double, qty: Int) -> Unit,
    onToggleAppliance: (ApplianceLoadEntity) -> Unit,
    onDeleteAppliance: (ApplianceLoadEntity) -> Unit,
    onApplyApplianceLoad: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var selectedSection by remember(initialSection) { mutableIntStateOf(initialSection) }
    var showAddApplianceDialog by remember { mutableStateOf(false) }

    if (showAddApplianceDialog) {
        AddApplianceDialog(
            onDismiss = { showAddApplianceDialog = false },
            onConfirm = { name, watts, hours, qty ->
                onAddAppliance(name, watts, hours, qty)
                showAddApplianceDialog = false
            },
        )
    }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = "Saved Profiles & Load Builder",
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                    val tabs = listOf(
                        "Saved Systems (${uiState.savedProfiles.size})",
                        "Appliance Loads (${uiState.appliances.size})",
                    )
                    tabs.forEachIndexed { index, title ->
                        SegmentedButton(
                            selected = selectedSection == index,
                            onClick = { selectedSection = index },
                            shape = SegmentedButtonDefaults.itemShape(index = index, count = tabs.size),
                            label = {
                                Text(
                                    text = title,
                                    style = MaterialTheme.typography.labelMedium,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            },
                        )
                    }
                }
            }
        }

        if (selectedSection == 0) {
            item {
                FilledTonalButton(
                    onClick = onOpenSaveDialog,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.BookmarkAdd,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp),
                    )
                    Spacer(modifier = Modifier.size(8.dp))
                    Text("Save Current Calculator Setup")
                }
            }

            if (uiState.savedProfiles.isEmpty()) {
                item {
                    EmptyStateBox(
                        title = "No saved configurations yet",
                        subtitle = "Tap \"Save Current Calculator Setup\" to store a system profile offline in Room.",
                    )
                }
            } else {
                items(uiState.savedProfiles, key = { it.id }) { profile ->
                    ProfileCard(
                        profile = profile,
                        onLoad = { onLoadProfile(profile) },
                        onDelete = { onDeleteProfile(profile) },
                    )
                }
            }
        } else {
            item {
                ApplianceSummaryBanner(
                    totalDailyWh = uiState.totalApplianceWh,
                    targetLoadHours = uiState.inputs.loadHrs,
                    onAddClick = { showAddApplianceDialog = true },
                    onApplyClick = onApplyApplianceLoad,
                )
            }

            if (uiState.appliances.isEmpty()) {
                item {
                    EmptyStateBox(
                        title = "No appliances listed",
                        subtitle = "Add appliances to estimate your daily energy demand and push it into the calculator.",
                    )
                }
            } else {
                items(uiState.appliances, key = { it.id }) { item ->
                    ApplianceCard(
                        appliance = item,
                        onToggle = { onToggleAppliance(item) },
                        onDelete = { onDeleteAppliance(item) },
                    )
                }
            }
        }

        item {
            Spacer(modifier = Modifier.height(12.dp))
        }
    }
}

@Composable
private fun ProfileCard(
    profile: SolarProfileEntity,
    onLoad: () -> Unit,
    onDelete: () -> Unit,
) {
    val sev = when (profile.verdictStamp) {
        "UNDERSIZED" -> Severity.BAD
        "AT LIMIT" -> Severity.WARN
        else -> Severity.OK
    }
    val battLabel = BatteryType.fromId(profile.battTypeId).shortLabel

    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surfaceContainerLowest,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = profile.name,
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    if (profile.notes.isNotBlank()) {
                        Text(
                            text = profile.notes,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
                Spacer(modifier = Modifier.size(8.dp))
                VerdictBadge(stamp = profile.verdictStamp, severity = sev)
            }

            Text(
                text = "${Formatters.fmt(profile.arrayW, 0)} W PV · ${profile.volt} V ${Formatters.fmt(profile.capAh, 0)} Ah $battLabel · ${Formatters.fmt(profile.loadW, 0)} W × ${Formatters.fmt(profile.loadHrs, 1)} h · ${Formatters.fmt(profile.mpptA, 0)} A MPPT",
                style = TabularCodeStyle,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Button(onClick = onLoad) {
                    Icon(
                        imageVector = Icons.Rounded.FolderOpen,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp),
                    )
                    Spacer(modifier = Modifier.size(6.dp))
                    Text("Load into Calculator")
                }
                IconButton(onClick = onDelete) {
                    Icon(
                        imageVector = Icons.Rounded.DeleteOutline,
                        contentDescription = "Delete profile",
                        tint = MaterialTheme.colorScheme.error,
                    )
                }
            }
        }
    }
}

@Composable
private fun ApplianceSummaryBanner(
    totalDailyWh: Double,
    targetLoadHours: Double,
    onAddClick: () -> Unit,
    onApplyClick: () -> Unit,
) {
    val equivWatts = if (targetLoadHours > 0) totalDailyWh / targetLoadHours else 0.0
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.25f)),
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column {
                    Text(
                        text = "Enabled Appliance Daily Total",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                    )
                    Text(
                        text = Formatters.fmtEnergyWh(totalDailyWh),
                        style = MaterialTheme.typography.headlineSmall,
                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                    )
                    Text(
                        text = "≈ ${Formatters.fmt(equivWatts, 0)} W over ${Formatters.fmt(targetLoadHours, 1)} h/day",
                        style = TabularCodeStyle,
                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                    )
                }
                Icon(
                    imageVector = Icons.Rounded.Bolt,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(28.dp),
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                FilledTonalButton(
                    onClick = onAddClick,
                    modifier = Modifier.weight(1f),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Add,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp),
                    )
                    Spacer(modifier = Modifier.size(6.dp))
                    Text("Add Item")
                }
                Button(
                    onClick = onApplyClick,
                    modifier = Modifier.weight(1f),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Check,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp),
                    )
                    Spacer(modifier = Modifier.size(6.dp))
                    Text("Apply to Load")
                }
            }
        }
    }
}

@Composable
private fun ApplianceCard(
    appliance: ApplianceLoadEntity,
    onToggle: () -> Unit,
    onDelete: () -> Unit,
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surfaceContainerLowest,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = if (appliance.quantity > 1) "${appliance.quantity}× ${appliance.name}" else appliance.name,
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = "${Formatters.fmt(appliance.watts, 0)} W × ${Formatters.fmt(appliance.hoursPerDay, 1)} h = ${Formatters.fmtEnergyWh(appliance.watts * appliance.hoursPerDay * appliance.quantity)}",
                    style = TabularCodeStyle,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                Switch(
                    checked = appliance.enabled,
                    onCheckedChange = { onToggle() },
                )
                IconButton(onClick = onDelete) {
                    Icon(
                        imageVector = Icons.Rounded.DeleteOutline,
                        contentDescription = "Delete appliance",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }
    }
}

@Composable
private fun EmptyStateBox(title: String, subtitle: String) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surfaceContainerLow,
    ) {
        Column(
            modifier = Modifier.padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Text(text = title, style = MaterialTheme.typography.titleMedium)
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun AddApplianceDialog(
    onDismiss: () -> Unit,
    onConfirm: (name: String, watts: Double, hours: Double, qty: Int) -> Unit,
) {
    var name by remember { mutableStateOf("") }
    var wattsText by remember { mutableStateOf("50") }
    var hoursText by remember { mutableStateOf("4") }
    var qtyText by remember { mutableStateOf("1") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Add Appliance Load", style = MaterialTheme.typography.titleLarge) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Appliance name") },
                    placeholder = { Text("e.g. Water Pump") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                OutlinedTextField(
                    value = wattsText,
                    onValueChange = { wattsText = it },
                    label = { Text("Power (W)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = hoursText,
                        onValueChange = { hoursText = it },
                        label = { Text("Hours / day") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        modifier = Modifier.weight(1f),
                    )
                    OutlinedTextField(
                        value = qtyText,
                        onValueChange = { qtyText = it },
                        label = { Text("Quantity") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.weight(1f),
                    )
                }
            }
        },
        confirmButton = {
            TextButton(
                onClick = {
                    val w = wattsText.toDoubleOrNull()?.coerceIn(1.0, 50000.0) ?: 50.0
                    val h = hoursText.toDoubleOrNull()?.coerceIn(0.1, 24.0) ?: 4.0
                    val q = qtyText.toIntOrNull()?.coerceIn(1, 100) ?: 1
                    onConfirm(name.ifBlank { "Custom Appliance" }, w, h, q)
                },
            ) {
                Text("Add")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel")
            }
        },
    )
}
