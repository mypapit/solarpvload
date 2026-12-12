package net.mypapit.solarpvload.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoGraph
import androidx.compose.material.icons.rounded.BatteryChargingFull
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.BookmarkAdd
import androidx.compose.material.icons.rounded.Build
import androidx.compose.material.icons.rounded.ElectricMeter
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.Functions
import androidx.compose.material.icons.rounded.Lightbulb
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.WbSunny
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearWavyProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import net.mypapit.solarpvload.domain.Formatters
import net.mypapit.solarpvload.domain.model.AdviceItem
import net.mypapit.solarpvload.domain.model.BatteryType
import net.mypapit.solarpvload.domain.model.InputField
import net.mypapit.solarpvload.domain.model.Severity
import net.mypapit.solarpvload.domain.model.SolarInputs
import net.mypapit.solarpvload.domain.model.SolarResults
import net.mypapit.solarpvload.ui.SolarUiState
import net.mypapit.solarpvload.ui.components.SectionCard
import net.mypapit.solarpvload.ui.components.SolarNumericInput
import net.mypapit.solarpvload.ui.components.VerdictBadge
import net.mypapit.solarpvload.ui.components.severityVisuals
import net.mypapit.solarpvload.ui.theme.LocalSolarSemanticColors
import net.mypapit.solarpvload.ui.theme.SolarPVLoadTheme
import net.mypapit.solarpvload.ui.theme.TabularCodeStyle
import net.mypapit.solarpvload.ui.theme.TabularMetricStyle

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun CalculatorScreen(
    uiState: SolarUiState,
    onNumericFieldChange: (InputField, String) -> Unit,
    onSliderOrPresetChange: (InputField, Double) -> Unit,
    onBatteryTypeChange: (BatteryType) -> Unit,
    onVoltageChange: (Int) -> Unit,
    onResetDefaults: () -> Unit,
    onOpenSaveDialog: () -> Unit,
    onNavigateToGraphs: () -> Unit,
    onNavigateToLoadBuilder: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val inputs = uiState.inputs
    val results = uiState.results
    val textState = uiState.textState
    val errors = uiState.errors

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        // 1. Live Verdict & Key Summary Strip
        item {
            LiveVerdictCard(
                inputs = inputs,
                results = results,
                onOpenGraphs = onNavigateToGraphs,
                onSaveSetup = onOpenSaveDialog,
            )
        }

        // 2. Solar PV & Load Inputs (Core of Main Screen)
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 4.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Solar PV & Load Inputs",
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    Text(
                        text = "Every metric, graph, and verdict updates live as you adjust values.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                TextButton(onClick = onResetDefaults) {
                    Icon(
                        imageVector = Icons.Rounded.Refresh,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp),
                    )
                    Spacer(modifier = Modifier.size(4.dp))
                    Text(
                        text = "Reset",
                        maxLines = 1,
                        softWrap = false,
                    )
                }
            }
        }

        // Solar Array Card
        item {
            SectionCard(
                title = "Solar Array",
                icon = Icons.Rounded.WbSunny,
            ) {
                SolarNumericInput(
                    label = "Panel power output",
                    value = textState.arrayW,
                    unit = "W",
                    hint = "Total nameplate power of the solar array (Wp).",
                    error = errors[InputField.ARRAY_W],
                    onValueChange = { onNumericFieldChange(InputField.ARRAY_W, it) },
                    presets = listOf("200 W" to 200.0, "400 W" to 400.0, "600 W" to 600.0, "1200 W" to 1200.0, "2400 W" to 2400.0),
                    currentNumericValue = inputs.arrayW,
                    onPresetSelect = { onSliderOrPresetChange(InputField.ARRAY_W, it) },
                )
                SolarNumericInput(
                    label = "Peak sun hours",
                    value = textState.sunHrs,
                    unit = "h / day",
                    hint = "Full-sun-equivalent hours for your location and season.",
                    error = errors[InputField.SUN_HRS],
                    onValueChange = { onNumericFieldChange(InputField.SUN_HRS, it) },
                    sliderValue = inputs.sunHrs.toFloat(),
                    sliderRange = 0.5f..12.0f,
                    onSliderChange = { onSliderOrPresetChange(InputField.SUN_HRS, it.toDouble()) },
                )
            }
        }

        // Battery Bank Card
        item {
            SectionCard(
                title = "Battery Bank",
                icon = Icons.Rounded.BatteryChargingFull,
            ) {
                Text(
                    text = "Battery chemistry (usable DoD)",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                    BatteryType.entries.forEachIndexed { index, type ->
                        SegmentedButton(
                            selected = inputs.battType == type,
                            onClick = { onBatteryTypeChange(type) },
                            shape = SegmentedButtonDefaults.itemShape(index = index, count = BatteryType.entries.size),
                            label = {
                                Text(
                                    text = "${type.shortLabel}\n${(type.dod * 100).toInt()}%",
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis,
                                    style = MaterialTheme.typography.labelMedium,
                                )
                            },
                        )
                    }
                }

                Text(
                    text = "System voltage",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                    SolarInputs.SUPPORTED_VOLTAGES.forEachIndexed { index, voltage ->
                        SegmentedButton(
                            selected = inputs.volt == voltage,
                            onClick = { onVoltageChange(voltage) },
                            shape = SegmentedButtonDefaults.itemShape(index = index, count = SolarInputs.SUPPORTED_VOLTAGES.size),
                            label = {
                                Text(
                                    text = "$voltage V",
                                    style = MaterialTheme.typography.labelLarge,
                                )
                            },
                        )
                    }
                }

                SolarNumericInput(
                    label = "Battery capacity",
                    value = textState.capAh,
                    unit = "Ah",
                    hint = "Total bank capacity at ${inputs.volt} V nominal voltage.",
                    error = errors[InputField.CAP_AH],
                    onValueChange = { onNumericFieldChange(InputField.CAP_AH, it) },
                    presets = listOf("100 Ah" to 100.0, "200 Ah" to 200.0, "300 Ah" to 300.0, "400 Ah" to 400.0),
                    currentNumericValue = inputs.capAh,
                    onPresetSelect = { onSliderOrPresetChange(InputField.CAP_AH, it) },
                )
            }
        }

        // Load Card
        item {
            SectionCard(
                title = "Daily Load",
                icon = Icons.Rounded.Bolt,
                trailingAction = {
                    FilledTonalButton(
                        onClick = onNavigateToLoadBuilder,
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Build,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp),
                        )
                        Spacer(modifier = Modifier.size(6.dp))
                        Text("Load Builder", style = MaterialTheme.typography.labelMedium)
                    }
                },
            ) {
                SolarNumericInput(
                    label = "Load wattage",
                    value = textState.loadW,
                    unit = "W",
                    hint = "Power drawn by the connected appliances when running.",
                    error = errors[InputField.LOAD_W],
                    onValueChange = { onNumericFieldChange(InputField.LOAD_W, it) },
                    presets = listOf("100 W" to 100.0, "300 W" to 300.0, "600 W" to 600.0, "1000 W" to 1000.0),
                    currentNumericValue = inputs.loadW,
                    onPresetSelect = { onSliderOrPresetChange(InputField.LOAD_W, it) },
                )
                SolarNumericInput(
                    label = "Load run hours",
                    value = textState.loadHrs,
                    unit = "h / day",
                    hint = "Hours the load runs each day.",
                    error = errors[InputField.LOAD_HRS],
                    onValueChange = { onNumericFieldChange(InputField.LOAD_HRS, it) },
                    sliderValue = inputs.loadHrs.toFloat(),
                    sliderRange = 0.5f..24.0f,
                    onSliderChange = { onSliderOrPresetChange(InputField.LOAD_HRS, it.toDouble()) },
                )
                SolarNumericInput(
                    label = "Standby days (autonomy)",
                    value = textState.autonomy,
                    unit = "days",
                    hint = "Consecutive days the battery must support the load without sun.",
                    error = errors[InputField.AUTONOMY],
                    onValueChange = { onNumericFieldChange(InputField.AUTONOMY, it) },
                    presets = listOf("0 d" to 0.0, "1 d" to 1.0, "2 d" to 2.0, "3 d" to 3.0, "5 d" to 5.0),
                    currentNumericValue = inputs.autonomy,
                    onPresetSelect = { onSliderOrPresetChange(InputField.AUTONOMY, it) },
                )
            }
        }

        // Charge Controller Card
        item {
            SectionCard(
                title = "MPPT Charge Controller",
                icon = Icons.Rounded.ElectricMeter,
            ) {
                SolarNumericInput(
                    label = "MPPT rating",
                    value = textState.mpptA,
                    unit = "A",
                    hint = "Controller output current rating at battery voltage.",
                    error = errors[InputField.MPPT_A],
                    onValueChange = { onNumericFieldChange(InputField.MPPT_A, it) },
                    presets = listOf("20 A" to 20.0, "40 A" to 40.0, "60 A" to 60.0, "80 A" to 80.0, "100 A" to 100.0),
                    currentNumericValue = inputs.mpptA,
                    onPresetSelect = { onSliderOrPresetChange(InputField.MPPT_A, it) },
                )
                SolarNumericInput(
                    label = "System efficiency",
                    value = textState.eff,
                    unit = "×",
                    hint = "Planning derate for heat, dust, mismatch, and MPPT losses (0.80 is typical).",
                    error = errors[InputField.EFF],
                    onValueChange = { onNumericFieldChange(InputField.EFF, it) },
                    sliderValue = inputs.eff.toFloat(),
                    sliderRange = 0.50f..0.99f,
                    onSliderChange = { onSliderOrPresetChange(InputField.EFF, it.toDouble()) },
                )
            }
        }

        // 3. Health Gauges Card
        item {
            SystemGaugesCard(inputs = inputs, results = results)
        }

        // 4. Sizing Advice Card
        item {
            AdviceSectionCard(advice = results.advice)
        }

        // 5. Calculation Method Card
        item {
            MethodReferenceCard()
        }

        item {
            Spacer(modifier = Modifier.height(12.dp))
        }
    }
}

@Composable
private fun LiveVerdictCard(
    inputs: SolarInputs,
    results: SolarResults,
    onOpenGraphs: () -> Unit,
    onSaveSetup: () -> Unit,
) {
    val visuals = severityVisuals(results.overallSeverity)
    val animatedContainer by animateColorAsState(
        targetValue = visuals.container,
        animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
        label = "verdictCardBg",
    )
    val semantic = LocalSolarSemanticColors.current

    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.large,
        color = animatedContainer,
        border = BorderStroke(1.dp, visuals.accent.copy(alpha = 0.35f)),
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                VerdictBadge(stamp = results.verdictStamp, severity = results.overallSeverity)
                Text(
                    text = "${Formatters.fmt(inputs.arrayW, 0)} W · ${inputs.volt} V",
                    style = TabularCodeStyle,
                    color = visuals.onContainer,
                )
            }

            Text(
                text = results.verdictNote,
                style = MaterialTheme.typography.bodyMedium,
                color = visuals.onContainer,
                fontWeight = FontWeight.Medium,
            )

            Surface(
                shape = MaterialTheme.shapes.medium,
                color = MaterialTheme.colorScheme.surfaceContainerLowest.copy(alpha = 0.92f),
            ) {
                Column(
                    modifier = Modifier.padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        MetricTile(
                            label = "Daily generation",
                            value = Formatters.fmtEnergyWh(results.generationWh),
                            modifier = Modifier.weight(1f),
                        )
                        MetricTile(
                            label = "Daily demand",
                            value = Formatters.fmtEnergyWh(results.demandWh),
                            modifier = Modifier.weight(1f),
                        )
                        MetricTile(
                            label = "Net balance",
                            value = Formatters.fmtEnergyWh(results.surplusWh, showPlus = true),
                            valueColor = when {
                                results.surplusWh > 0 -> semantic.ok
                                results.surplusWh < 0 -> semantic.bad
                                else -> MaterialTheme.colorScheme.onSurface
                            },
                            modifier = Modifier.weight(1f),
                        )
                    }
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        MetricTile(
                            label = "Usable battery",
                            value = Formatters.fmtEnergyWh(results.usableWh),
                            modifier = Modifier.weight(1f),
                        )
                        MetricTile(
                            label = "Autonomy",
                            value = if (results.demandWh > 0) {
                                "${Formatters.fmt(results.autonomyCoveredDays, 1)} / ${Formatters.fmt(inputs.autonomy, 0)} d"
                            } else {
                                "—"
                            },
                            modifier = Modifier.weight(1f),
                        )
                        MetricTile(
                            label = "MPPT current",
                            value = "${Formatters.fmt(results.chargeCurrentA, 1)} / ${Formatters.fmt(inputs.mpptA, 0)} A",
                            modifier = Modifier.weight(1f),
                        )
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Button(
                    onClick = onOpenGraphs,
                    modifier = Modifier.weight(1f),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.AutoGraph,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp),
                    )
                    Spacer(modifier = Modifier.size(6.dp))
                    Text("View Graphs")
                }
                OutlinedButton(
                    onClick = onSaveSetup,
                    modifier = Modifier.weight(1f),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.BookmarkAdd,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp),
                    )
                    Spacer(modifier = Modifier.size(6.dp))
                    Text("Save Setup")
                }
            }
        }
    }
}

@Composable
private fun MetricTile(
    label: String,
    value: String,
    modifier: Modifier = Modifier,
    valueColor: androidx.compose.ui.graphics.Color = MaterialTheme.colorScheme.onSurface,
) {
    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        Text(
            text = value,
            style = TabularMetricStyle.copy(fontSize = MaterialTheme.typography.titleSmall.fontSize),
            color = valueColor,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun SystemGaugesCard(
    inputs: SolarInputs,
    results: SolarResults,
) {
    SectionCard(
        title = "System Utilization Gauges",
        icon = Icons.Rounded.AutoGraph,
    ) {
        val coverageFraction = if (results.demandWh > 0) results.coverageRatio.toFloat().coerceIn(0f, 1f) else 0f
        val autonomyFraction = if (inputs.autonomy > 0) (results.autonomyCoveredDays / inputs.autonomy).toFloat().coerceIn(0f, 1f) else 1f
        val utilFraction = if (results.mpptUtil.isFinite()) results.mpptUtil.toFloat().coerceIn(0f, 1f) else 1f

        WavyGaugeRow(
            label = "Array covers demand",
            valueText = if (results.demandWh > 0) "${Formatters.fmt(results.coverageRatio * 100.0, 0)}%" else "—",
            progress = coverageFraction,
            severity = results.coverageSeverity,
        )
        WavyGaugeRow(
            label = "Autonomy (usable ÷ target)",
            valueText = if (inputs.autonomy > 0 && results.autonomyCoveredDays.isFinite()) {
                "${Formatters.fmt((results.autonomyCoveredDays / inputs.autonomy) * 100.0, 0)}%"
            } else {
                "—"
            },
            progress = autonomyFraction,
            severity = results.autonomySeverity,
        )
        WavyGaugeRow(
            label = "Controller utilization",
            valueText = if (results.mpptUtil.isFinite()) "${Formatters.fmt(results.mpptUtil * 100.0, 0)}%" else "—",
            progress = utilFraction,
            severity = results.utilSeverity,
        )
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun WavyGaugeRow(
    label: String,
    valueText: String,
    progress: Float,
    severity: Severity,
) {
    val visuals = severityVisuals(severity)
    val animatedProgress by animateFloatAsState(
        targetValue = progress,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioLowBouncy,
            stiffness = Spring.StiffnessMediumLow,
        ),
        label = "gaugeProgress",
    )

    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurface,
            )
            Text(
                text = valueText,
                style = TabularCodeStyle,
                color = visuals.accent,
                fontWeight = FontWeight.Bold,
            )
        }
        LinearWavyProgressIndicator(
            progress = { animatedProgress },
            modifier = Modifier.fillMaxWidth(),
            color = visuals.accent,
            trackColor = MaterialTheme.colorScheme.surfaceContainer,
        )
    }
}

@Composable
private fun AdviceSectionCard(advice: List<AdviceItem>) {
    SectionCard(
        title = "Sizing Advice",
        icon = Icons.Rounded.Lightbulb,
    ) {
        advice.forEach { item ->
            val visuals = severityVisuals(item.severity)
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = MaterialTheme.shapes.medium,
                color = visuals.container.copy(alpha = 0.65f),
                border = BorderStroke(1.dp, visuals.accent.copy(alpha = 0.25f)),
            ) {
                Row(
                    modifier = Modifier.padding(12.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.Top,
                ) {
                    Icon(
                        imageVector = visuals.icon,
                        contentDescription = null,
                        tint = visuals.accent,
                        modifier = Modifier
                            .padding(top = 2.dp)
                            .size(18.dp),
                    )
                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(
                            text = item.title,
                            style = MaterialTheme.typography.titleSmall,
                            color = visuals.onContainer,
                        )
                        Text(
                            text = item.body,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun MethodReferenceCard() {
    var expanded by remember { mutableStateOf(false) }

    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { expanded = !expanded },
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Functions,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                    )
                    Text(
                        text = "Calculation Method & Assumptions",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                }
                Icon(
                    imageVector = if (expanded) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                    contentDescription = if (expanded) "Collapse" else "Expand",
                )
            }

            AnimatedVisibility(visible = expanded) {
                Column(
                    modifier = Modifier.padding(top = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    FormulaLine("Daily generation", "array power × sun hours × efficiency")
                    FormulaLine("Daily demand", "load wattage × run hours")
                    FormulaLine("Usable battery", "capacity × voltage × depth of discharge")
                    FormulaLine("Autonomy cover", "usable battery ÷ daily demand")
                    FormulaLine("Charge current", "array power × 0.95 ÷ battery voltage")
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "Depth of discharge: LiFePO₄ 80%, AGM/Gel 60%, flooded lead-acid 50%. Ideal battery sizing adds a 15% safety headroom. The planner assumes a single battery voltage and ignores panel Voc/Isc limits, temperature derating, and wiring losses.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }
    }
}

@Composable
private fun FormulaLine(name: String, formula: String) {
    Surface(
        shape = RoundedCornerShape(10.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLowest,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 8.dp),
        ) {
            Text(
                text = name,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.primary,
            )
            Text(
                text = formula,
                style = TabularCodeStyle,
                color = MaterialTheme.colorScheme.onSurface,
            )
        }
    }
}

@Preview(showBackground = true)
@Composable
private fun CalculatorScreenPreview() {
    SolarPVLoadTheme {
        CalculatorScreen(
            uiState = SolarUiState(),
            onNumericFieldChange = { _, _ -> },
            onSliderOrPresetChange = { _, _ -> },
            onBatteryTypeChange = {},
            onVoltageChange = {},
            onResetDefaults = {},
            onOpenSaveDialog = {},
            onNavigateToGraphs = {},
            onNavigateToLoadBuilder = {},
        )
    }
}
