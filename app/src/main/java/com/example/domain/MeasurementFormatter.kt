package com.example.domain

import com.example.model.UnitSystem
import java.util.Locale
import kotlin.math.abs
import kotlin.math.roundToInt

object MeasurementFormatter {
    const val MM_PER_INCH = 25.4

    fun mmToInches(mm: Double): Double = mm / MM_PER_INCH

    fun inchesToMm(inches: Double): Double = inches * MM_PER_INCH

    fun format(mm: Double, unitSystem: UnitSystem, includeUnit: Boolean = true): String {
        return when (unitSystem) {
            UnitSystem.METRIC -> {
                val rounded = (mm * 10.0).roundToInt() / 10.0
                val text = if (abs(rounded - rounded.roundToInt()) < 0.05) {
                    String.format(Locale.US, "%.0f", rounded)
                } else {
                    String.format(Locale.US, "%.1f", rounded)
                }
                if (includeUnit) "$text mm" else text
            }
            UnitSystem.IMPERIAL -> {
                val inches = mmToInches(mm)
                val frac = formatFractionalInches(inches)
                if (includeUnit) "$frac\"" else frac
            }
        }
    }

    fun formatDual(mm: Double, primaryUnit: UnitSystem): Pair<String, String> {
        val primary = format(mm, primaryUnit)
        val secondary = when (primaryUnit) {
            UnitSystem.METRIC -> "${formatFractionalInches(mmToInches(mm))}\" (${formatDecimalInches(mmToInches(mm))}\")"
            UnitSystem.IMPERIAL -> "${format(mm, UnitSystem.METRIC)} (${formatDecimalInches(mmToInches(mm))}\")"
        }
        return primary to secondary
    }

    fun formatDecimalInches(inches: Double): String {
        val rounded = (inches * 100.0).roundToInt() / 100.0
        return if (abs(rounded - rounded.roundToInt()) < 0.005) {
            String.format(Locale.US, "%.0f", rounded)
        } else {
            String.format(Locale.US, "%.2f", rounded).trimEnd('0').trimEnd('.')
        }
    }

    fun formatFractionalInches(inches: Double, denominator: Int = 16): String {
        val sign = if (inches < 0) "-" else ""
        val absIn = abs(inches)
        val totalSixteenths = (absIn * denominator).roundToInt()
        val whole = totalSixteenths / denominator
        val rem = totalSixteenths % denominator
        if (rem == 0) {
            return "$sign$whole"
        }
        val gcd = gcd(rem, denominator)
        val num = rem / gcd
        val den = denominator / gcd
        return if (whole > 0) {
            "$sign$whole-$num/$den"
        } else {
            "$sign$num/$den"
        }
    }

    fun formatInputValue(mm: Double, unitSystem: UnitSystem): String {
        return when (unitSystem) {
            UnitSystem.METRIC -> {
                val r = (mm * 10.0).roundToInt() / 10.0
                if (abs(r - r.roundToInt()) < 0.05) r.roundToInt().toString()
                else String.format(Locale.US, "%.1f", r)
            }
            UnitSystem.IMPERIAL -> {
                val inches = mmToInches(mm)
                val r = (inches * 100.0).roundToInt() / 100.0
                if (abs(r - r.roundToInt()) < 0.005) r.roundToInt().toString()
                else String.format(Locale.US, "%.2f", r).trimEnd('0').trimEnd('.')
            }
        }
    }

    fun formatAngle(deg: Double): String {
        val r = (deg * 10.0).roundToInt() / 10.0
        return if (abs(r - r.roundToInt()) < 0.05) "${r.roundToInt()}°"
        else String.format(Locale.US, "%.1f°", r)
    }

    private fun gcd(a: Int, b: Int): Int {
        var x = a
        var y = b
        while (y != 0) {
            val t = x % y
            x = y
            y = t
        }
        return if (x == 0) 1 else x
    }
}
