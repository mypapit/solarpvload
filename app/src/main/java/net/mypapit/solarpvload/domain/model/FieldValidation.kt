package net.mypapit.solarpvload.domain.model

import net.mypapit.solarpvload.domain.Formatters

enum class InputField {
    ARRAY_W,
    SUN_HRS,
    CAP_AH,
    LOAD_W,
    LOAD_HRS,
    AUTONOMY,
    MPPT_A,
    EFF,
}

data class FieldRange(
    val min: Double,
    val max: Double,
    val unit: String,
    val decimals: Int = 1,
)

object FieldValidation {
    val RANGES: Map<InputField, FieldRange> = mapOf(
        InputField.ARRAY_W to FieldRange(15.0, 100000.0, "W", 0),
        InputField.SUN_HRS to FieldRange(0.5, 12.0, "h / day", 1),
        InputField.CAP_AH to FieldRange(10.0, 100000.0, "Ah", 0),
        InputField.LOAD_W to FieldRange(5.0, 100000.0, "W", 0),
        InputField.LOAD_HRS to FieldRange(0.5, 24.0, "h / day", 1),
        InputField.AUTONOMY to FieldRange(0.0, 30.0, "days", 0),
        InputField.MPPT_A to FieldRange(1.0, 500.0, "A", 0),
        InputField.EFF to FieldRange(0.50, 0.99, "×", 2),
    )

    fun validate(field: InputField, rawValue: String): String? {
        val range = RANGES[field] ?: return null
        val trimmed = rawValue.trim()
        val parsed = trimmed.toDoubleOrNull()
        val minText = Formatters.fmt(range.min, range.decimals)
        val maxText = Formatters.fmt(range.max, range.decimals)
        if (parsed == null || !parsed.isFinite()) {
            return "Enter a number between $minText and $maxText ${range.unit}."
        }
        if (parsed < range.min || parsed > range.max) {
            val valText = Formatters.fmt(parsed, range.decimals)
            return "Use a value between $minText and $maxText ${range.unit} — $valText is outside the range."
        }
        return null
    }
}
