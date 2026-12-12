package net.mypapit.solarpvload.ui.screens

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ShowChart
import androidx.compose.material.icons.rounded.BatteryChargingFull
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.ElectricMeter
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material.icons.rounded.Hub
import androidx.compose.material.icons.rounded.WbSunny
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import net.mypapit.solarpvload.domain.Formatters
import net.mypapit.solarpvload.domain.model.DailySocPoint
import net.mypapit.solarpvload.domain.model.HourlyPowerPoint
import net.mypapit.solarpvload.domain.model.SolarInputs
import net.mypapit.solarpvload.domain.model.SolarResults
import net.mypapit.solarpvload.ui.SolarUiState
import net.mypapit.solarpvload.ui.components.SectionCard
import net.mypapit.solarpvload.ui.components.VerdictBadge
import net.mypapit.solarpvload.ui.theme.LocalSolarSemanticColors
import net.mypapit.solarpvload.ui.theme.SolarPVLoadTheme
import net.mypapit.solarpvload.ui.theme.TabularCodeStyle
import kotlin.math.max

@Composable
fun VisualizationScreen(
    uiState: SolarUiState,
    modifier: Modifier = Modifier,
) {
    val inputs = uiState.inputs
    val results = uiState.results

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 4.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Capacity & Load Visualizations",
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    Text(
                        text = "Interactive energy flow, ideal battery capacity, and multi-day SoC projections.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                VerdictBadge(
                    stamp = results.verdictStamp,
                    severity = results.overallSeverity,
                )
            }
        }

        // 1. Live Energy-Flow Schematic
        item {
            EnergyFlowSchematicCard(inputs = inputs, results = results)
        }

        // 2. Ideal vs. Configured Battery Capacity Graph
        item {
            IdealBatteryCapacityCard(inputs = inputs, results = results)
        }

        // 3. Daily Generation vs. Load & 24-Hour Power Curve
        item {
            GenerationVsLoadCard(inputs = inputs, results = results)
        }

        // 4. Multi-Day Battery SoC Projection
        item {
            BatterySocProjectionCard(inputs = inputs, results = results)
        }

        item {
            Spacer(modifier = Modifier.height(12.dp))
        }
    }
}

@Composable
private fun EnergyFlowSchematicCard(
    inputs: SolarInputs,
    results: SolarResults,
) {
    val semantic = LocalSolarSemanticColors.current
    val pulseTransition = rememberInfiniteTransition(label = "flowPulse")
    val pulse by pulseTransition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1600, easing = LinearEasing),
            repeatMode = RepeatMode.Restart,
        ),
        label = "pulseOffset",
    )

    SectionCard(
        title = "Live Energy-Flow Schematic",
        icon = Icons.Rounded.Hub,
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            SchematicNode(
                icon = Icons.Rounded.WbSunny,
                name = "SUN",
                value = "${Formatters.fmt(inputs.sunHrs, 1)} h",
                subtitle = "peak sun",
                accent = semantic.chartSolar,
            )
            FlowConnector(
                label = "irradiance",
                pulse = pulse,
                color = semantic.chartSolar,
            )
            SchematicNode(
                icon = Icons.Rounded.GridView,
                name = "ARRAY",
                value = "${Formatters.fmt(inputs.arrayW, 0)} W",
                subtitle = Formatters.fmtEnergyWh(results.generationWh),
                accent = MaterialTheme.colorScheme.primary,
            )
            FlowConnector(
                label = "${Formatters.fmt(results.chargeCurrentA, 1)} A",
                pulse = pulse,
                color = MaterialTheme.colorScheme.primary,
            )
            SchematicNode(
                icon = Icons.Rounded.ElectricMeter,
                name = "MPPT",
                value = "${Formatters.fmt(inputs.mpptA, 0)} A",
                subtitle = "${Formatters.fmt(results.mpptUtil * 100.0, 0)}% util",
                accent = semantic.chartBatteryUsable,
            )
            FlowConnector(
                label = "${inputs.volt} V bus",
                pulse = pulse,
                color = semantic.chartBatteryUsable,
            )
            SchematicNode(
                icon = Icons.Rounded.BatteryChargingFull,
                name = "BATTERY",
                value = Formatters.fmtEnergyWh(results.usableWh),
                subtitle = "${Formatters.fmt(inputs.capAh, 0)} Ah usable",
                accent = semantic.chartBatteryUsable,
            )
            FlowConnector(
                label = "${Formatters.fmt(results.loadCurrentA, 1)} A",
                pulse = pulse,
                color = semantic.chartLoad,
            )
            SchematicNode(
                icon = Icons.Rounded.Bolt,
                name = "LOAD",
                value = Formatters.fmtEnergyWh(results.demandWh),
                subtitle = "${Formatters.fmt(inputs.loadW, 0)} W × ${Formatters.fmt(inputs.loadHrs, 1)} h",
                accent = semantic.chartLoad,
            )
        }
    }
}

@Composable
private fun SchematicNode(
    icon: ImageVector,
    name: String,
    value: String,
    subtitle: String,
    accent: Color,
) {
    Surface(
        modifier = Modifier.width(102.dp),
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(1.dp, accent.copy(alpha = 0.45f)),
    ) {
        Column(
            modifier = Modifier.padding(10.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = accent,
                modifier = Modifier.size(22.dp),
            )
            Text(
                text = name,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                fontWeight = FontWeight.Bold,
            )
            Text(
                text = value,
                style = TabularCodeStyle,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
private fun FlowConnector(
    label: String,
    pulse: Float,
    color: Color,
) {
    Column(
        modifier = Modifier
            .width(66.dp)
            .padding(horizontal = 4.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(10.dp),
        ) {
            val y = size.height / 2f
            drawLine(
                color = color.copy(alpha = 0.35f),
                start = Offset(0f, y),
                end = Offset(size.width, y),
                strokeWidth = 3.dp.toPx(),
                cap = StrokeCap.Round,
            )
            val dotX = pulse * size.width
            drawCircle(
                color = color,
                radius = 4.dp.toPx(),
                center = Offset(dotX, y),
            )
        }
    }
}

@Composable
private fun IdealBatteryCapacityCard(
    inputs: SolarInputs,
    results: SolarResults,
) {
    val semantic = LocalSolarSemanticColors.current
    val maxWh = max(
        1.0,
        max(results.totalBankWh, max(results.idealTotalBankWh, results.autonomyNeedWh)),
    )

    val configuredTotalRatio by animateFloatAsState(
        targetValue = (results.totalBankWh / maxWh).toFloat().coerceIn(0f, 1f),
        animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessLow),
        label = "configuredTotalRatio",
    )
    val configuredUsableRatio by animateFloatAsState(
        targetValue = (results.usableWh / maxWh).toFloat().coerceIn(0f, 1f),
        animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessLow),
        label = "configuredUsableRatio",
    )
    val requiredMinRatio by animateFloatAsState(
        targetValue = (results.autonomyNeedWh / maxWh).toFloat().coerceIn(0f, 1f),
        animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessLow),
        label = "requiredMinRatio",
    )
    val idealTotalRatio by animateFloatAsState(
        targetValue = (results.idealTotalBankWh / maxWh).toFloat().coerceIn(0f, 1f),
        animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessLow),
        label = "idealTotalRatio",
    )
    val idealUsableRatio by animateFloatAsState(
        targetValue = (results.idealUsableWh / maxWh).toFloat().coerceIn(0f, 1f),
        animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessLow),
        label = "idealUsableRatio",
    )

    val gridColor = MaterialTheme.colorScheme.outlineVariant

    SectionCard(
        title = "Ideal vs. Configured Battery Capacity",
        icon = Icons.Rounded.BatteryChargingFull,
    ) {
        Text(
            text = "Compares your configured ${Formatters.fmt(inputs.capAh, 0)} Ah (${inputs.volt} V) bank against standby demand and the ideal +15% margin (${Formatters.fmt(results.idealAh, 0)} Ah).",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )

        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(170.dp)
                .padding(top = 6.dp),
        ) {
            val barCount = 3
            val slotWidth = size.width / barCount
            val barWidth = (slotWidth * 0.48f).coerceAtMost(72.dp.toPx())
            val chartBottom = size.height - 8.dp.toPx()
            val chartHeight = chartBottom - 12.dp.toPx()

            // Horizontal guide lines
            for (step in 1..3) {
                val y = chartBottom - chartHeight * (step / 3f)
                drawLine(
                    color = gridColor.copy(alpha = 0.5f),
                    start = Offset(0f, y),
                    end = Offset(size.width, y),
                    strokeWidth = 1.dp.toPx(),
                    pathEffect = PathEffect.dashPathEffect(floatArrayOf(8f, 8f)),
                )
            }

            fun drawStackedBar(index: Int, totalFraction: Float, usableFraction: Float, usableColor: Color, reserveColor: Color) {
                val left = index * slotWidth + (slotWidth - barWidth) / 2f
                val totalH = chartHeight * totalFraction
                val usableH = chartHeight * usableFraction
                if (totalH > 0f) {
                    drawRoundRect(
                        color = reserveColor,
                        topLeft = Offset(left, chartBottom - totalH),
                        size = Size(barWidth, totalH),
                        cornerRadius = CornerRadius(10.dp.toPx(), 10.dp.toPx()),
                    )
                }
                if (usableH > 0f) {
                    drawRoundRect(
                        color = usableColor,
                        topLeft = Offset(left, chartBottom - usableH),
                        size = Size(barWidth, usableH),
                        cornerRadius = CornerRadius(10.dp.toPx(), 10.dp.toPx()),
                    )
                }
            }

            // Bar 0: Configured Bank (Usable + Reserve)
            drawStackedBar(
                index = 0,
                totalFraction = configuredTotalRatio,
                usableFraction = configuredUsableRatio,
                usableColor = semantic.chartBatteryUsable,
                reserveColor = semantic.chartBatteryReserve.copy(alpha = 0.45f),
            )
            // Bar 1: Required Standby Load
            drawStackedBar(
                index = 1,
                totalFraction = requiredMinRatio,
                usableFraction = requiredMinRatio,
                usableColor = semantic.chartLoad,
                reserveColor = semantic.chartLoad,
            )
            // Bar 2: Ideal Bank (+15% safety headroom)
            drawStackedBar(
                index = 2,
                totalFraction = idealTotalRatio,
                usableFraction = idealUsableRatio,
                usableColor = semantic.chartIdeal,
                reserveColor = semantic.chartBatteryReserve.copy(alpha = 0.45f),
            )
        }

        // Bar labels aligned underneath the 3 columns
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            CapacityBarCaption(
                title = "Configured",
                primary = "${Formatters.fmt(inputs.capAh, 0)} Ah",
                secondary = "${Formatters.fmtEnergyWh(results.usableWh)} usable",
                color = semantic.chartBatteryUsable,
                modifier = Modifier.weight(1f),
            )
            CapacityBarCaption(
                title = "Standby Need",
                primary = "${Formatters.fmt(results.reqAh, 0)} Ah min",
                secondary = Formatters.fmtEnergyWh(results.autonomyNeedWh),
                color = semantic.chartLoad,
                modifier = Modifier.weight(1f),
            )
            CapacityBarCaption(
                title = "Ideal (+15%)",
                primary = "${Formatters.fmt(results.idealAh, 0)} Ah",
                secondary = "${Formatters.fmtEnergyWh(results.idealUsableWh)} usable",
                color = semantic.chartIdeal,
                modifier = Modifier.weight(1f),
            )
        }

        Row(
            horizontalArrangement = Arrangement.spacedBy(16.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            LegendDot(color = semantic.chartBatteryUsable, label = "Usable energy (DoD)")
            LegendDot(color = semantic.chartBatteryReserve.copy(alpha = 0.6f), label = "Protected DoD reserve")
        }

        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

        Text(
            text = "Chemistry Comparison at ${Formatters.fmt(inputs.capAh, 0)} Ah · ${inputs.volt} V",
            style = MaterialTheme.typography.titleSmall,
            color = MaterialTheme.colorScheme.onSurface,
        )

        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            results.chemistryComparisons.forEach { cmp ->
                val isSelected = cmp.batteryType == inputs.battType
                Surface(
                    shape = MaterialTheme.shapes.small,
                    color = if (isSelected) {
                        MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.6f)
                    } else {
                        MaterialTheme.colorScheme.surfaceContainerLow
                    },
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 8.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column {
                            Text(
                                text = "${cmp.batteryType.shortLabel} (${(cmp.batteryType.dod * 100).toInt()}% DoD)",
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.onSurface,
                            )
                            Text(
                                text = "Ideal for target: ${Formatters.fmt(cmp.idealAh, 0)} Ah",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        Column(horizontalAlignment = Alignment.End) {
                            Text(
                                text = Formatters.fmtEnergyWh(cmp.usableWh),
                                style = TabularCodeStyle,
                                color = MaterialTheme.colorScheme.onSurface,
                            )
                            Text(
                                text = if (cmp.autonomyDays.isFinite()) "${Formatters.fmt(cmp.autonomyDays, 1)} d cover" else "—",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun CapacityBarCaption(
    title: String,
    primary: String,
    secondary: String,
    color: Color,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(2.dp),
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Box(
                modifier = Modifier
                    .size(8.dp)
                    .clip(CircleShape)
                    .background(color),
            )
            Text(
                text = title,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        Text(
            text = primary,
            style = TabularCodeStyle,
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        Text(
            text = secondary,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
private fun GenerationVsLoadCard(
    inputs: SolarInputs,
    results: SolarResults,
) {
    val semantic = LocalSolarSemanticColors.current
    val maxDaily = max(1.0, max(results.generationWh, results.demandWh))
    val genFraction by animateFloatAsState(
        targetValue = (results.generationWh / maxDaily).toFloat().coerceIn(0f, 1f),
        animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy),
        label = "genFraction",
    )
    val loadFraction by animateFloatAsState(
        targetValue = (results.demandWh / maxDaily).toFloat().coerceIn(0f, 1f),
        animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy),
        label = "loadFraction",
    )

    SectionCard(
        title = "Daily Generation vs. Load Curve",
        icon = Icons.Rounded.WbSunny,
    ) {
        // Horizontal comparison bars
        EnergySplitBar(
            label = "Solar Generation (${Formatters.fmt(inputs.arrayW, 0)} W × ${Formatters.fmt(inputs.sunHrs, 1)} h)",
            valueText = Formatters.fmtEnergyWh(results.generationWh),
            fraction = genFraction,
            color = semantic.chartSolar,
        )
        EnergySplitBar(
            label = "Daily Load (${Formatters.fmt(inputs.loadW, 0)} W × ${Formatters.fmt(inputs.loadHrs, 1)} h)",
            valueText = Formatters.fmtEnergyWh(results.demandWh),
            fraction = loadFraction,
            color = semantic.chartLoad,
        )

        Spacer(modifier = Modifier.height(4.dp))
        Text(
            text = "24-Hour Generation vs. Load Profile (W)",
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.onSurface,
        )

        HourlyPowerChart(
            hourlyProfile = results.hourlyProfile,
            solarColor = semantic.chartSolar,
            loadColor = semantic.chartLoad,
            gridColor = MaterialTheme.colorScheme.outlineVariant,
        )

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Text("00:00", style = TabularCodeStyle, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Text("06:00", style = TabularCodeStyle, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Text("12:00", style = TabularCodeStyle, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Text("18:00", style = TabularCodeStyle, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Text("23:00", style = TabularCodeStyle, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }

        Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
            LegendDot(color = semantic.chartSolar, label = "Solar power (W)")
            LegendDot(color = semantic.chartLoad, label = "Load draw (W)")
        }
    }
}

@Composable
private fun EnergySplitBar(
    label: String,
    valueText: String,
    fraction: Float,
    color: Color,
) {
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.weight(1f),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = valueText,
                style = TabularCodeStyle,
                color = color,
                fontWeight = FontWeight.Bold,
            )
        }
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(14.dp)
                .clip(RoundedCornerShape(999.dp))
                .background(MaterialTheme.colorScheme.surfaceContainer),
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth(fraction.coerceAtLeast(0.02f))
                    .height(14.dp)
                    .clip(RoundedCornerShape(999.dp))
                    .background(color),
            )
        }
    }
}

@Composable
private fun HourlyPowerChart(
    hourlyProfile: List<HourlyPowerPoint>,
    solarColor: Color,
    loadColor: Color,
    gridColor: Color,
) {
    val maxPower = max(10.0, hourlyProfile.maxOfOrNull { max(it.generationW, it.loadW) } ?: 10.0)

    Canvas(
        modifier = Modifier
            .fillMaxWidth()
            .height(155.dp),
    ) {
        if (hourlyProfile.isEmpty()) return@Canvas
        val padTop = 8.dp.toPx()
        val padBottom = 8.dp.toPx()
        val chartH = size.height - padTop - padBottom
        val stepX = size.width / (hourlyProfile.size - 1).coerceAtLeast(1)

        // Subtle horizontal grid
        for (i in 0..2) {
            val y = padTop + chartH * (i / 2f)
            drawLine(
                color = gridColor.copy(alpha = 0.5f),
                start = Offset(0f, y),
                end = Offset(size.width, y),
                strokeWidth = 1.dp.toPx(),
            )
        }

        val solarLine = Path()
        val solarFill = Path()
        val loadLine = Path()

        hourlyProfile.forEachIndexed { idx, pt ->
            val x = idx * stepX
            val solarY = padTop + chartH * (1f - (pt.generationW / maxPower).toFloat().coerceIn(0f, 1f))
            val loadY = padTop + chartH * (1f - (pt.loadW / maxPower).toFloat().coerceIn(0f, 1f))
            if (idx == 0) {
                solarLine.moveTo(x, solarY)
                solarFill.moveTo(x, padTop + chartH)
                solarFill.lineTo(x, solarY)
                loadLine.moveTo(x, loadY)
            } else {
                solarLine.lineTo(x, solarY)
                solarFill.lineTo(x, solarY)
                loadLine.lineTo(x, loadY)
            }
            if (idx == hourlyProfile.lastIndex) {
                solarFill.lineTo(x, padTop + chartH)
                solarFill.close()
            }
        }

        drawPath(
            path = solarFill,
            brush = Brush.verticalGradient(
                colors = listOf(solarColor.copy(alpha = 0.30f), solarColor.copy(alpha = 0.02f)),
            ),
        )
        drawPath(
            path = solarLine,
            color = solarColor,
            style = Stroke(width = 3.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round),
        )
        drawPath(
            path = loadLine,
            color = loadColor,
            style = Stroke(width = 2.5.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round),
        )
    }
}

@Composable
private fun BatterySocProjectionCard(
    inputs: SolarInputs,
    results: SolarResults,
) {
    val semantic = LocalSolarSemanticColors.current
    var modeIndex by remember { mutableIntStateOf(0) }
    val curve = if (modeIndex == 0) results.standbySocCurve else results.rechargeSocCurve
    val lineColor = if (modeIndex == 0) semantic.chartLoad else semantic.ok
    val safeFloorPct = ((1.0 - results.dod) * 100.0).toFloat()

    SectionCard(
        title = "Multi-Day Battery SoC (%) Projection",
        icon = Icons.AutoMirrored.Rounded.ShowChart,
    ) {
        SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
            val options = listOf("No-Sun Standby Drain", "Sunny Recharge")
            options.forEachIndexed { idx, label ->
                SegmentedButton(
                    selected = modeIndex == idx,
                    onClick = { modeIndex = idx },
                    shape = SegmentedButtonDefaults.itemShape(index = idx, count = options.size),
                    label = {
                        Text(
                            text = label,
                            style = MaterialTheme.typography.labelMedium,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    },
                )
            }
        }

        Text(
            text = if (modeIndex == 0) {
                "Battery starts at 100% and drains without sun. Stay above the ${Formatters.fmt(safeFloorPct.toDouble(), 0)}% safe DoD floor (${inputs.battType.shortLabel})."
            } else {
                if (results.surplusWh > 0) {
                    "Starting from the ${Formatters.fmt(safeFloorPct.toDouble(), 0)}% DoD floor, net solar surplus (${Formatters.fmtEnergyWh(results.surplusWh)}/day) refills the bank in ~${Formatters.fmt(results.rechargeDays, 1)} days."
                } else {
                    "Daily generation does not exceed load — increase panel power to recharge after standby."
                }
            },
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )

        SocCurveCanvas(
            points = curve,
            safeFloorPct = safeFloorPct,
            lineColor = lineColor,
            floorColor = semantic.bad,
            gridColor = MaterialTheme.colorScheme.outlineVariant,
        )

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            val first = curve.firstOrNull()
            val mid = curve.getOrNull(curve.size / 2)
            val last = curve.lastOrNull()
            if (first != null) {
                Text("Day ${first.day}: ${Formatters.fmt(first.socPercent, 0)}%", style = TabularCodeStyle, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            if (mid != null) {
                Text("Day ${mid.day}: ${Formatters.fmt(mid.socPercent, 0)}%", style = TabularCodeStyle, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            if (last != null) {
                Text("Day ${last.day}: ${Formatters.fmt(last.socPercent, 0)}%", style = TabularCodeStyle, color = lineColor, fontWeight = FontWeight.Bold)
            }
        }

        Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
            LegendDot(color = lineColor, label = "State of Charge (%)")
            LegendDot(color = semantic.bad, label = "Safe DoD floor (${Formatters.fmt(safeFloorPct.toDouble(), 0)}%)")
        }
    }
}

@Composable
private fun SocCurveCanvas(
    points: List<DailySocPoint>,
    safeFloorPct: Float,
    lineColor: Color,
    floorColor: Color,
    gridColor: Color,
) {
    Canvas(
        modifier = Modifier
            .fillMaxWidth()
            .height(165.dp),
    ) {
        if (points.size < 2) return@Canvas
        val padTop = 10.dp.toPx()
        val padBottom = 10.dp.toPx()
        val chartH = size.height - padTop - padBottom
        val stepX = size.width / (points.size - 1)

        // 0%, 50%, 100% gridlines
        for (pct in listOf(0f, 50f, 100f)) {
            val y = padTop + chartH * (1f - pct / 100f)
            drawLine(
                color = gridColor.copy(alpha = 0.5f),
                start = Offset(0f, y),
                end = Offset(size.width, y),
                strokeWidth = 1.dp.toPx(),
            )
        }

        // Safe DoD floor dashed threshold line
        val floorY = padTop + chartH * (1f - (safeFloorPct / 100f).coerceIn(0f, 1f))
        drawLine(
            color = floorColor.copy(alpha = 0.85f),
            start = Offset(0f, floorY),
            end = Offset(size.width, floorY),
            strokeWidth = 2.dp.toPx(),
            pathEffect = PathEffect.dashPathEffect(floatArrayOf(12f, 8f)),
        )

        val linePath = Path()
        val fillPath = Path()
        points.forEachIndexed { idx, pt ->
            val x = idx * stepX
            val y = padTop + chartH * (1f - (pt.socPercent / 100.0).toFloat().coerceIn(0f, 1f))
            if (idx == 0) {
                linePath.moveTo(x, y)
                fillPath.moveTo(x, padTop + chartH)
                fillPath.lineTo(x, y)
            } else {
                linePath.lineTo(x, y)
                fillPath.lineTo(x, y)
            }
            if (idx == points.lastIndex) {
                fillPath.lineTo(x, padTop + chartH)
                fillPath.close()
            }
        }

        drawPath(
            path = fillPath,
            brush = Brush.verticalGradient(
                colors = listOf(lineColor.copy(alpha = 0.28f), lineColor.copy(alpha = 0.02f)),
            ),
        )
        drawPath(
            path = linePath,
            color = lineColor,
            style = Stroke(width = 3.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round),
        )

        points.forEachIndexed { idx, pt ->
            val x = idx * stepX
            val y = padTop + chartH * (1f - (pt.socPercent / 100.0).toFloat().coerceIn(0f, 1f))
            drawCircle(
                color = lineColor,
                radius = 4.dp.toPx(),
                center = Offset(x, y),
            )
        }
    }
}

@Composable
private fun LegendDot(color: Color, label: String) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Box(
            modifier = Modifier
                .size(10.dp)
                .clip(CircleShape)
                .background(color),
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@Preview(showBackground = true)
@Composable
private fun VisualizationScreenPreview() {
    SolarPVLoadTheme {
        VisualizationScreen(uiState = SolarUiState())
    }
}
