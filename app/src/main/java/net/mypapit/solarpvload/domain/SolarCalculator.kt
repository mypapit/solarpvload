package net.mypapit.solarpvload.domain

import net.mypapit.solarpvload.domain.model.AdviceItem
import net.mypapit.solarpvload.domain.model.BatteryType
import net.mypapit.solarpvload.domain.model.ChemistryComparison
import net.mypapit.solarpvload.domain.model.DailySocPoint
import net.mypapit.solarpvload.domain.model.HourlyPowerPoint
import net.mypapit.solarpvload.domain.model.Severity
import net.mypapit.solarpvload.domain.model.SolarInputs
import net.mypapit.solarpvload.domain.model.SolarResults
import kotlin.math.PI
import kotlin.math.ceil
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin

/**
 * Pure Kotlin sizing engine matching `references/solar-mppt/app.js` and extending it
 * with 24-hour generation/load profiles and multi-day battery SoC curves.
 */
object SolarCalculator {
    const val MPPT_EFFICIENCY = 0.95
    const val IDEAL_AUTONOMY_HEADROOM = 1.15

    fun calculate(inputs: SolarInputs): SolarResults {
        val dod = inputs.battType.dod
        val demand = inputs.loadW * inputs.loadHrs
        val gen = inputs.arrayW * inputs.sunHrs * inputs.eff
        val totalBankWh = inputs.capAh * inputs.volt
        val usable = totalBankWh * dod
        val autonomyNeed = demand * inputs.autonomy
        val chargeCurrent = if (inputs.volt > 0) inputs.arrayW * MPPT_EFFICIENCY / inputs.volt else 0.0
        val loadCurrent = if (inputs.volt > 0 && inputs.loadW > 0) inputs.loadW / inputs.volt else 0.0
        val util = if (inputs.mpptA > 0) chargeCurrent / inputs.mpptA else Double.POSITIVE_INFINITY

        val coverage = if (demand > 0) gen / demand else Double.POSITIVE_INFINITY
        val autonomyCovered = if (demand > 0) usable / demand else Double.POSITIVE_INFINITY
        val surplus = gen - demand

        val sunEffective = inputs.sunHrs * inputs.eff
        val reqArray = if (demand > 0 && sunEffective > 0) demand / sunEffective else 0.0
        val reqAh = if (demand > 0 && inputs.autonomy > 0 && inputs.volt > 0 && dod > 0) {
            (demand * inputs.autonomy) / (inputs.volt * dod)
        } else {
            0.0
        }
        val idealAhRaw = reqAh * IDEAL_AUTONOMY_HEADROOM
        val idealAh = if (idealAhRaw > 0) ceil(idealAhRaw / 10.0) * 10.0 else 0.0
        val idealUsableWh = autonomyNeed * IDEAL_AUTONOMY_HEADROOM
        val idealTotalBankWh = if (dod > 0) idealUsableWh / dod else 0.0
        val reqMppt = if (inputs.volt > 0) inputs.arrayW * MPPT_EFFICIENCY / inputs.volt else 0.0
        val rechargeDays = if (surplus > 0 && usable > 0) usable / surplus else Double.POSITIVE_INFINITY

        val covSev = severityForCoverage(coverage)
        val autSev = severityForAutonomy(autonomyCovered, inputs.autonomy)
        val utilSev = severityForUtil(util)

        val advice = buildAdvice(
            inputs = inputs,
            demand = demand,
            usable = usable,
            chargeCurrent = chargeCurrent,
            util = util,
            coverage = coverage,
            autonomyCovered = autonomyCovered,
            surplus = surplus,
            reqArray = reqArray,
            reqAh = reqAh,
            reqMppt = reqMppt,
            rechargeDays = rechargeDays,
            covSev = covSev,
            autSev = autSev,
            utilSev = utilSev,
        )

        val overallSeverity = advice.minByOrNull { it.severity.priority }?.severity ?: Severity.OK
        val verdictStamp = when (overallSeverity) {
            Severity.OK -> "BALANCED"
            Severity.WARN -> "AT LIMIT"
            Severity.BAD -> "UNDERSIZED"
        }
        val verdictNote = when (overallSeverity) {
            Severity.OK -> "Array, battery, and controller size for the demand."
            Severity.WARN -> "The system holds, but one component has little margin — see advice."
            Severity.BAD -> "One or more components cannot meet the demand — see advice."
        }

        return SolarResults(
            dod = dod,
            demandWh = demand,
            generationWh = gen,
            totalBankWh = totalBankWh,
            usableWh = usable,
            autonomyNeedWh = autonomyNeed,
            chargeCurrentA = chargeCurrent,
            loadCurrentA = loadCurrent,
            mpptUtil = util,
            coverageRatio = coverage,
            autonomyCoveredDays = autonomyCovered,
            surplusWh = surplus,
            reqArrayW = reqArray,
            reqAh = reqAh,
            idealAh = idealAh,
            idealUsableWh = idealUsableWh,
            idealTotalBankWh = idealTotalBankWh,
            reqMpptA = reqMppt,
            rechargeDays = rechargeDays,
            coverageSeverity = covSev,
            autonomySeverity = autSev,
            utilSeverity = utilSev,
            overallSeverity = overallSeverity,
            verdictStamp = verdictStamp,
            verdictNote = verdictNote,
            advice = advice,
            hourlyProfile = buildHourlyProfile(inputs, gen),
            standbySocCurve = buildStandbySocCurve(inputs, demand, totalBankWh, dod),
            rechargeSocCurve = buildRechargeSocCurve(inputs, surplus, totalBankWh, dod),
            chemistryComparisons = buildChemistryComparisons(inputs, demand),
        )
    }

    fun severityForCoverage(coverage: Double): Severity = when {
        coverage >= 1.6 -> Severity.WARN
        coverage >= 0.95 -> Severity.OK
        coverage >= 0.8 -> Severity.WARN
        else -> Severity.BAD
    }

    fun severityForAutonomy(coveredDays: Double, requiredDays: Double): Severity {
        if (requiredDays <= 0.0) return Severity.OK
        val ratio = coveredDays / requiredDays
        return when {
            ratio >= 1.15 -> Severity.OK
            ratio >= 1.0 -> Severity.WARN
            else -> Severity.BAD
        }
    }

    fun severityForUtil(util: Double): Severity = when {
        util > 1.0 -> Severity.BAD
        util > 0.8 -> Severity.WARN
        else -> Severity.OK
    }

    private fun buildAdvice(
        inputs: SolarInputs,
        demand: Double,
        usable: Double,
        chargeCurrent: Double,
        util: Double,
        coverage: Double,
        autonomyCovered: Double,
        surplus: Double,
        reqArray: Double,
        reqAh: Double,
        reqMppt: Double,
        rechargeDays: Double,
        covSev: Severity,
        autSev: Severity,
        utilSev: Severity,
    ): List<AdviceItem> {
        val items = mutableListOf<AdviceItem>()

        if (demand <= 0.0) {
            items += AdviceItem(
                severity = Severity.OK,
                title = "No load to serve",
                body = "Set a load wattage and run hours to size against.",
            )
        } else if (covSev == Severity.BAD) {
            val recW = Formatters.fmt(ceil(reqArray / 10.0) * 10.0, 0)
            items += AdviceItem(
                severity = Severity.BAD,
                title = "Enlarge the solar array",
                body = "Generation covers only ${Formatters.fmt(coverage * 100.0, 0)}% of daily demand. Raise panel power to at least $recW W so the battery can refill between standbys.",
            )
        } else if (covSev == Severity.WARN && coverage < 1.0) {
            val recW = Formatters.fmt(ceil(reqArray / 10.0) * 10.0, 0)
            items += AdviceItem(
                severity = Severity.WARN,
                title = "Array is short of demand",
                body = "Generation covers ${Formatters.fmt(coverage * 100.0, 0)}% of daily demand. Plan for at least $recW W so the battery does not drain day after day.",
            )
        } else if (covSev == Severity.WARN) {
            items += AdviceItem(
                severity = Severity.WARN,
                title = "Array is well above demand",
                body = "Generation exceeds demand by ${Formatters.fmtEnergyWh(surplus)} a day. Excess is curtailed once the battery is full — a smaller array saves cost without hurting standby time.",
            )
        } else {
            items += AdviceItem(
                severity = Severity.OK,
                title = "Array covers daily demand",
                body = "Generation exceeds the load by ${Formatters.fmtEnergyWh(surplus)} per day, leaving headroom to refill the battery.",
            )
        }

        if (inputs.autonomy > 0.0 && autSev == Severity.BAD) {
            val recAh = Formatters.fmt(ceil(reqAh / 10.0) * 10.0, 0)
            items += AdviceItem(
                severity = Severity.BAD,
                title = "Raise battery capacity",
                body = "The bank covers ${Formatters.fmt(autonomyCovered, 1)} of the required ${Formatters.fmt(inputs.autonomy, 0)} standby days. Use at least $recAh Ah at ${inputs.volt} V (${inputs.battType.label}, ${Formatters.fmt(inputs.battType.dod * 100.0, 0)}% DoD).",
            )
        } else if (inputs.autonomy > 0.0 && autSev == Severity.WARN) {
            val safeAh = Formatters.fmt(ceil((reqAh * 1.15) / 10.0) * 10.0, 0)
            items += AdviceItem(
                severity = Severity.WARN,
                title = "Battery has little standby headroom",
                body = "The bank covers ${Formatters.fmt(autonomyCovered, 1)} of ${Formatters.fmt(inputs.autonomy, 0)} required days with a thin margin — consider $safeAh Ah for safety.",
            )
        } else if (inputs.autonomy > 0.0) {
            items += AdviceItem(
                severity = Severity.OK,
                title = "Battery meets standby requirement",
                body = "Usable energy (${Formatters.fmtEnergyWh(usable)}) carries the load for ${Formatters.fmt(autonomyCovered, 1)} days — at or above the ${Formatters.fmt(inputs.autonomy, 0)}-day target.",
            )
        } else {
            items += AdviceItem(
                severity = Severity.OK,
                title = "Battery sized for the load",
                body = "Usable energy is ${Formatters.fmtEnergyWh(usable)}. Standby days are set to 0, so no autonomy check is applied.",
            )
        }

        when (utilSev) {
            Severity.BAD -> {
                val recMppt = Formatters.fmt(ceil(reqMppt / 5.0) * 5.0, 0)
                items += AdviceItem(
                    severity = Severity.BAD,
                    title = "Upgrade the charge controller",
                    body = "The array pushes ${Formatters.fmt(chargeCurrent, 1)} A at ${inputs.volt} V, above the ${Formatters.fmt(inputs.mpptA, 0)} A rating. Fit an MPPT of at least $recMppt A, or split the array across a second controller.",
                )
            }
            Severity.WARN -> {
                items += AdviceItem(
                    severity = Severity.WARN,
                    title = "Controller is near its limit",
                    body = "Charge current of ${Formatters.fmt(chargeCurrent, 1)} A uses ${Formatters.fmt(util * 100.0, 0)}% of the ${Formatters.fmt(inputs.mpptA, 0)} A rating. A larger MPPT gives headroom for hot days and future panels.",
                )
            }
            Severity.OK -> {
                items += AdviceItem(
                    severity = Severity.OK,
                    title = "Charge controller has headroom",
                    body = "Charge current of ${Formatters.fmt(chargeCurrent, 1)} A uses ${Formatters.fmt(util * 100.0, 0)}% of the ${Formatters.fmt(inputs.mpptA, 0)} A rating.",
                )
            }
        }

        if (surplus > 0.0 && rechargeDays.isFinite()) {
            items += AdviceItem(
                severity = Severity.OK,
                title = "Recharge time",
                body = "From empty, the bank refills in roughly ${Formatters.fmt(rechargeDays, 1)} sunny days at current surplus.",
            )
        }

        return items.sortedBy { it.severity.priority }
    }

    private fun buildHourlyProfile(inputs: SolarInputs, dailyGenWh: Double): List<HourlyPowerPoint> {
        // Distribute solar generation as a smooth daylight half-sine from 06:00 to 18:00
        // centered at solar noon (12:00), normalized so total area equals dailyGenWh.
        val daylightHours = 6..18
        val rawWeights = (0..23).map { hour ->
            if (hour in daylightHours) {
                val normalized = (hour - 6) / 12.0
                max(0.0, sin(normalized * PI))
            } else {
                0.0
            }
        }
        val weightSum = rawWeights.sum().takeIf { it > 0.0 } ?: 1.0

        // Center load window around evening/day usage for visualization, summing to loadW * loadHrs
        val activeHours = inputs.loadHrs.coerceIn(0.0, 24.0)
        val wholeHours = activeHours.toInt()
        val fractionalHour = activeHours - wholeHours
        val startHour = max(0, 18 - (wholeHours / 2))

        return (0..23).map { hour ->
            val genW = dailyGenWh * (rawWeights[hour] / weightSum)
            val offset = (hour - startHour + 24) % 24
            val loadFactor = when {
                offset < wholeHours -> 1.0
                offset == wholeHours -> fractionalHour
                else -> 0.0
            }
            HourlyPowerPoint(
                hour = hour,
                generationW = genW,
                loadW = inputs.loadW * loadFactor,
            )
        }
    }

    private fun buildStandbySocCurve(
        inputs: SolarInputs,
        demandWh: Double,
        totalBankWh: Double,
        dod: Double,
    ): List<DailySocPoint> {
        val totalDays = max(7, ceil(inputs.autonomy).toInt() + 2).coerceAtMost(14)
        val safeFloorPct = (1.0 - dod) * 100.0
        if (totalBankWh <= 0.0) {
            return (0..totalDays).map { DailySocPoint(it, safeFloorPct, 0.0) }
        }
        val dailyDrainPct = (demandWh / totalBankWh) * 100.0
        return (0..totalDays).map { day ->
            val soc = max(0.0, 100.0 - dailyDrainPct * day)
            DailySocPoint(
                day = day,
                socPercent = soc,
                energyWh = totalBankWh * (soc / 100.0),
            )
        }
    }

    private fun buildRechargeSocCurve(
        inputs: SolarInputs,
        surplusWh: Double,
        totalBankWh: Double,
        dod: Double,
    ): List<DailySocPoint> {
        val totalDays = max(7, ceil(inputs.autonomy).toInt() + 2).coerceAtMost(14)
        val startSocPct = (1.0 - dod) * 100.0
        if (totalBankWh <= 0.0) {
            return (0..totalDays).map { DailySocPoint(it, startSocPct, 0.0) }
        }
        val dailyGainPct = if (surplusWh > 0.0) (surplusWh / totalBankWh) * 100.0 else 0.0
        return (0..totalDays).map { day ->
            val soc = min(100.0, max(0.0, startSocPct + dailyGainPct * day))
            DailySocPoint(
                day = day,
                socPercent = soc,
                energyWh = totalBankWh * (soc / 100.0),
            )
        }
    }

    private fun buildChemistryComparisons(
        inputs: SolarInputs,
        demandWh: Double,
    ): List<ChemistryComparison> {
        val totalWh = inputs.capAh * inputs.volt
        return BatteryType.entries.map { type ->
            val usableWh = totalWh * type.dod
            val reqAh = if (demandWh > 0 && inputs.autonomy > 0 && inputs.volt > 0) {
                (demandWh * inputs.autonomy) / (inputs.volt * type.dod)
            } else {
                0.0
            }
            val idealAh = if (reqAh > 0) ceil((reqAh * IDEAL_AUTONOMY_HEADROOM) / 10.0) * 10.0 else 0.0
            val days = if (demandWh > 0) usableWh / demandWh else Double.POSITIVE_INFINITY
            ChemistryComparison(
                batteryType = type,
                usableWh = usableWh,
                idealAh = idealAh,
                autonomyDays = days,
            )
        }
    }
}
