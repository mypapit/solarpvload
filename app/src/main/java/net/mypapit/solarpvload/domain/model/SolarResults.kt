package net.mypapit.solarpvload.domain.model

enum class Severity(val priority: Int) {
    BAD(0),
    WARN(1),
    OK(2),
}

data class AdviceItem(
    val severity: Severity,
    val title: String,
    val body: String,
)

data class HourlyPowerPoint(
    val hour: Int,
    val generationW: Double,
    val loadW: Double,
)

data class DailySocPoint(
    val day: Int,
    val socPercent: Double,
    val energyWh: Double,
)

data class ChemistryComparison(
    val batteryType: BatteryType,
    val usableWh: Double,
    val idealAh: Double,
    val autonomyDays: Double,
)

data class SolarResults(
    val dod: Double,
    val demandWh: Double,
    val generationWh: Double,
    val totalBankWh: Double,
    val usableWh: Double,
    val autonomyNeedWh: Double,
    val chargeCurrentA: Double,
    val loadCurrentA: Double,
    val mpptUtil: Double,
    val coverageRatio: Double,
    val autonomyCoveredDays: Double,
    val surplusWh: Double,
    val reqArrayW: Double,
    val reqAh: Double,
    val idealAh: Double,
    val idealUsableWh: Double,
    val idealTotalBankWh: Double,
    val reqMpptA: Double,
    val rechargeDays: Double,
    val coverageSeverity: Severity,
    val autonomySeverity: Severity,
    val utilSeverity: Severity,
    val overallSeverity: Severity,
    val verdictStamp: String,
    val verdictNote: String,
    val advice: List<AdviceItem>,
    val hourlyProfile: List<HourlyPowerPoint>,
    val standbySocCurve: List<DailySocPoint>,
    val rechargeSocCurve: List<DailySocPoint>,
    val chemistryComparisons: List<ChemistryComparison>,
)
