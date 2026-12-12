package net.mypapit.solarpvload

import net.mypapit.solarpvload.domain.Formatters
import net.mypapit.solarpvload.domain.SolarCalculator
import net.mypapit.solarpvload.domain.model.BatteryType
import net.mypapit.solarpvload.domain.model.FieldValidation
import net.mypapit.solarpvload.domain.model.InputField
import net.mypapit.solarpvload.domain.model.Severity
import net.mypapit.solarpvload.domain.model.SolarInputs
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class SolarCalculatorTest {

    @Test
    fun defaults_produceBalancedVerdict_matchingWebReference() {
        val r = SolarCalculator.calculate(SolarInputs.DEFAULTS)

        // 600W * 5h * 0.80 = 2400 Wh
        assertEquals(2400.0, r.generationWh, 0.001)
        // 300W * 6h = 1800 Wh
        assertEquals(1800.0, r.demandWh, 0.001)
        // 2400 - 1800 = 600 Wh
        assertEquals(600.0, r.surplusWh, 0.001)
        // 200 Ah * 24 V * 0.80 = 3840 Wh
        assertEquals(3840.0, r.usableWh, 0.001)
        // 3840 / 1800 = 2.1333 days
        assertEquals(2.1333, r.autonomyCoveredDays, 0.001)
        // 600 * 0.95 / 24 = 23.75 A
        assertEquals(23.75, r.chargeCurrentA, 0.001)
        // 23.75 / 40 = 0.59375
        assertEquals(0.59375, r.mpptUtil, 0.0001)

        assertEquals(Severity.OK, r.overallSeverity)
        assertEquals("BALANCED", r.verdictStamp)
        assertEquals("2.4 kWh", Formatters.fmtEnergyWh(r.generationWh))
        assertEquals("+600 Wh", Formatters.fmtEnergyWh(r.surplusWh, showPlus = true))
    }

    @Test
    fun undersizedArray_andOverloadedMppt_reportBadVerdict() {
        val inputs = SolarInputs(
            arrayW = 200.0,
            sunHrs = 4.0,
            battType = BatteryType.FLOODED,
            volt = 12,
            capAh = 100.0,
            loadW = 500.0,
            loadHrs = 6.0,
            autonomy = 2.0,
            mpptA = 10.0,
            eff = 0.80,
        )
        val r = SolarCalculator.calculate(inputs)

        assertEquals(Severity.BAD, r.coverageSeverity)
        assertEquals(Severity.BAD, r.autonomySeverity)
        assertEquals(Severity.BAD, r.utilSeverity)
        assertEquals(Severity.BAD, r.overallSeverity)
        assertEquals("UNDERSIZED", r.verdictStamp)
        assertEquals(Severity.BAD, r.advice.first().severity)
    }

    @Test
    fun thinAutonomyMargin_andNearLimitMppt_reportWarnAtLimit() {
        val inputs = SolarInputs(
            arrayW = 450.0,
            sunHrs = 5.0,
            battType = BatteryType.AGM,
            volt = 24,
            capAh = 125.0, // usable = 125 * 24 * 0.6 = 1800 Wh => exactly 1.0 day -> thin margin (< 1.15)
            loadW = 300.0,
            loadHrs = 6.0, // demand = 1800 Wh
            autonomy = 1.0,
            mpptA = 20.0,  // chargeCurrent = 450*0.95/24 = 17.8125 A => 89% util (>80%, <=100%)
            eff = 0.80,
        )
        val r = SolarCalculator.calculate(inputs)

        assertEquals(Severity.OK, r.coverageSeverity)
        assertEquals(Severity.WARN, r.autonomySeverity)
        assertEquals(Severity.WARN, r.utilSeverity)
        assertEquals(Severity.WARN, r.overallSeverity)
        assertEquals("AT LIMIT", r.verdictStamp)
    }

    @Test
    fun zeroAutonomy_skipsAutonomyCheck() {
        val inputs = SolarInputs.DEFAULTS.copy(autonomy = 0.0)
        val r = SolarCalculator.calculate(inputs)

        assertEquals(Severity.OK, r.autonomySeverity)
        assertTrue(r.advice.any { it.title == "Battery sized for the load" })
    }

    @Test
    fun curvesAndComparisons_haveExpectedLengthsAndBounds() {
        val r = SolarCalculator.calculate(SolarInputs.DEFAULTS)

        assertEquals(24, r.hourlyProfile.size)
        assertEquals(3, r.chemistryComparisons.size)
        assertTrue(r.standbySocCurve.size >= 8)
        assertEquals(100.0, r.standbySocCurve.first().socPercent, 0.001)
        assertEquals(20.0, r.rechargeSocCurve.first().socPercent, 0.001)
        assertTrue(r.standbySocCurve.all { it.socPercent in 0.0..100.0 })
        assertTrue(r.rechargeSocCurve.all { it.socPercent in 0.0..100.0 })
    }

    @Test
    fun fieldValidation_checksRangesProperly() {
        assertNull(FieldValidation.validate(InputField.ARRAY_W, "600"))
        assertNotNull(FieldValidation.validate(InputField.ARRAY_W, "5"))
        assertNotNull(FieldValidation.validate(InputField.EFF, "1.20"))
        assertNull(FieldValidation.validate(InputField.EFF, "0.80"))
    }
}
