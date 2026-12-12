package net.mypapit.solarpvload.domain.model

/**
 * Supported off-grid battery bank chemistries and their usable depth of discharge (DoD).
 */
enum class BatteryType(
    val id: String,
    val label: String,
    val shortLabel: String,
    val dod: Double,
) {
    LIFEPO4(
        id = "lifepo4",
        label = "Lithium (LiFePO₄)",
        shortLabel = "LiFePO₄",
        dod = 0.80,
    ),
    AGM(
        id = "agm",
        label = "AGM / Gel lead-acid",
        shortLabel = "AGM / Gel",
        dod = 0.60,
    ),
    FLOODED(
        id = "flooded",
        label = "Flooded lead-acid",
        shortLabel = "Flooded",
        dod = 0.50,
    );

    companion object {
        fun fromId(id: String): BatteryType =
            entries.firstOrNull { it.id.equals(id, ignoreCase = true) } ?: LIFEPO4
    }
}
