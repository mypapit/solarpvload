package net.mypapit.solarpvload.domain

import java.text.DecimalFormat
import java.text.DecimalFormatSymbols
import java.util.Locale
import kotlin.math.abs

object Formatters {
    private val usSymbols = DecimalFormatSymbols(Locale.US)

    fun fmt(value: Double, decimals: Int = 1): String {
        if (!value.isFinite()) return "—"
        val pattern = buildString {
            append("#,##0")
            if (decimals > 0) {
                append('.')
                repeat(decimals) { append('#') }
            }
        }
        val df = DecimalFormat(pattern, usSymbols)
        val formatted = df.format(value)
        return if (formatted == "-0") "0" else formatted
    }

    fun fmtEnergyWh(wh: Double, showPlus: Boolean = false): String {
        if (!wh.isFinite()) return "—"
        val absWh = abs(wh)
        val prefix = when {
            wh < -1e-6 -> "-"
            showPlus && wh > 1e-6 -> "+"
            else -> ""
        }
        return if (absWh >= 1000.0) {
            "$prefix${fmt(absWh / 1000.0, 2)} kWh"
        } else {
            "$prefix${fmt(absWh, 0)} Wh"
        }
    }

    fun fmtInputNumber(value: Double, maxDecimals: Int = 2): String {
        if (!value.isFinite()) return ""
        val pattern = buildString {
            append("0")
            if (maxDecimals > 0) {
                append('.')
                repeat(maxDecimals) { append('#') }
            }
        }
        return DecimalFormat(pattern, usSymbols).format(value)
    }
}
