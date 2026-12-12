package net.mypapit.solarpvload.ui.theme

import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color

// Cool, crisp light palette — strictly excludes cream/beige, burgundy, muted gold,
// forest green, emerald, brass, sage, dusty olive, and taupe.
val LightBackground = Color(0xFFF5F9FF)
val LightSurface = Color(0xFFF5F9FF)
val LightSurfaceContainerLowest = Color(0xFFFFFFFF)
val LightSurfaceContainerLow = Color(0xFFEAF2FC)
val LightSurfaceContainer = Color(0xFFDCE8F8)
val LightSurfaceContainerHigh = Color(0xFFD1E0F4)
val LightSurfaceContainerHighest = Color(0xFFC6D8EF)
val LightOnSurface = Color(0xFF0A192F)
val LightOnSurfaceVariant = Color(0xFF3E4E68)
val LightOutline = Color(0xFF6B7C93)
val LightOutlineVariant = Color(0xFFC4D3E6)

val LightPrimary = Color(0xFF005AC1)
val LightOnPrimary = Color(0xFFFFFFFF)
val LightPrimaryContainer = Color(0xFFD8E2FF)
val LightOnPrimaryContainer = Color(0xFF001A41)

val LightSecondary = Color(0xFF00687B)
val LightOnSecondary = Color(0xFFFFFFFF)
val LightSecondaryContainer = Color(0xFFAEECFF)
val LightOnSecondaryContainer = Color(0xFF001F27)

val LightTertiary = Color(0xFFD95600)
val LightOnTertiary = Color(0xFFFFFFFF)
val LightTertiaryContainer = Color(0xFFFFDBC9)
val LightOnTertiaryContainer = Color(0xFF341000)

val LightError = Color(0xFFDC2626)
val LightOnError = Color(0xFFFFFFFF)
val LightErrorContainer = Color(0xFFFEE2E2)
val LightOnErrorContainer = Color(0xFF7F1D1D)

// Cool midnight slate dark palette
val DarkBackground = Color(0xFF08111F)
val DarkSurface = Color(0xFF08111F)
val DarkSurfaceContainerLowest = Color(0xFF050C17)
val DarkSurfaceContainerLow = Color(0xFF0F1D33)
val DarkSurfaceContainer = Color(0xFF162844)
val DarkSurfaceContainerHigh = Color(0xFF1E3456)
val DarkSurfaceContainerHighest = Color(0xFF264069)
val DarkOnSurface = Color(0xFFE5F0FF)
val DarkOnSurfaceVariant = Color(0xFFAEC0D8)
val DarkOutline = Color(0xFF7D90A8)
val DarkOutlineVariant = Color(0xFF2B4162)

val DarkPrimary = Color(0xFFADC6FF)
val DarkOnPrimary = Color(0xFF002E69)
val DarkPrimaryContainer = Color(0xFF004494)
val DarkOnPrimaryContainer = Color(0xFFD8E2FF)

val DarkSecondary = Color(0xFF55D6F4)
val DarkOnSecondary = Color(0xFF003642)
val DarkSecondaryContainer = Color(0xFF004E5D)
val DarkOnSecondaryContainer = Color(0xFFAEECFF)

val DarkTertiary = Color(0xFFFFB68E)
val DarkOnTertiary = Color(0xFF551E00)
val DarkTertiaryContainer = Color(0xFF792F00)
val DarkOnTertiaryContainer = Color(0xFFFFDBC9)

val DarkError = Color(0xFFF87171)
val DarkOnError = Color(0xFF450A0A)
val DarkErrorContainer = Color(0xFF7F1D1D)
val DarkOnErrorContainer = Color(0xFFFEE2E2)

@Immutable
data class SolarSemanticColors(
    val ok: Color,
    val okContainer: Color,
    val onOkContainer: Color,
    val warn: Color,
    val warnContainer: Color,
    val onWarnContainer: Color,
    val bad: Color,
    val badContainer: Color,
    val onBadContainer: Color,
    val chartSolar: Color,
    val chartBatteryUsable: Color,
    val chartBatteryReserve: Color,
    val chartLoad: Color,
    val chartIdeal: Color,
)

val LightSolarSemanticColors = SolarSemanticColors(
    ok = Color(0xFF0284C7),
    okContainer = Color(0xFFE0F2FE),
    onOkContainer = Color(0xFF075985),
    warn = Color(0xFFEA580C),
    warnContainer = Color(0xFFFFEDD5),
    onWarnContainer = Color(0xFF9A3412),
    bad = Color(0xFFDC2626),
    badContainer = Color(0xFFFEE2E2),
    onBadContainer = Color(0xFF991B1B),
    chartSolar = Color(0xFFFF7A00),
    chartBatteryUsable = Color(0xFF00687B),
    chartBatteryReserve = Color(0xFF94A3B8),
    chartLoad = Color(0xFF2563EB),
    chartIdeal = Color(0xFF0284C7),
)

val DarkSolarSemanticColors = SolarSemanticColors(
    ok = Color(0xFF38BDF8),
    okContainer = Color(0xFF0C4A6E),
    onOkContainer = Color(0xFFBAE6FD),
    warn = Color(0xFFFB923C),
    warnContainer = Color(0xFF7C2D12),
    onWarnContainer = Color(0xFFFED7AA),
    bad = Color(0xFFF87171),
    badContainer = Color(0xFF7F1D1D),
    onBadContainer = Color(0xFFFECACA),
    chartSolar = Color(0xFFFF9E2C),
    chartBatteryUsable = Color(0xFF55D6F4),
    chartBatteryReserve = Color(0xFF64748B),
    chartLoad = Color(0xFF60A5FA),
    chartIdeal = Color(0xFF38BDF8),
)

val LocalSolarSemanticColors = staticCompositionLocalOf { LightSolarSemanticColors }
