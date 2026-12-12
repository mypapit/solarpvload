package net.mypapit.solarpvload.domain.model

/**
 * Input parameters for off-grid Solar PV, battery bank, load, and MPPT controller sizing.
 */
data class SolarInputs(
    val arrayW: Double = 600.0,
    val sunHrs: Double = 5.0,
    val battType: BatteryType = BatteryType.LIFEPO4,
    val volt: Int = 24,
    val capAh: Double = 200.0,
    val loadW: Double = 300.0,
    val loadHrs: Double = 6.0,
    val autonomy: Double = 1.0,
    val mpptA: Double = 40.0,
    val eff: Double = 0.80,
) {
    companion object {
        val DEFAULTS = SolarInputs()
        val SUPPORTED_VOLTAGES = listOf(12, 24, 48)
    }
}
