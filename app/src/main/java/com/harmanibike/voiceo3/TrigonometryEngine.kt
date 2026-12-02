package com.harmanibike.voiceo3

import java.text.DecimalFormat
import java.text.DecimalFormatSymbols
import java.util.Locale
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.tan

/** Evaluates basic trigonometric ratios for a numeric angle in degrees. */
internal class TrigonometryEngine {
    private val pattern = Regex(
        "(?:nilai)?(sinus|sin|cosinus|cos|tangen|tan)\\s*\\(?\\s*(-?\\d+(?:[.,]\\d+)?)\\s*(?:°|derajat)?\\s*\\)?",
        RegexOption.IGNORE_CASE
    )

    fun solve(rawText: String): String? {
        val match = pattern.find(rawText) ?: return null
        val before = rawText.substring(0, match.range.first).trim()
        val after = rawText.substring(match.range.last + 1).trim()
        if (before.isNotEmpty() && !before.endsWith("hitung", true) &&
            !before.endsWith("nilai", true) && !before.endsWith("adalah", true)) return null
        if (after.isNotEmpty() && !after.matches(Regex("[?.!,]*"))) return null

        val function = match.groupValues[1].lowercase(Locale.ROOT)
        val angle = match.groupValues[2].replace(',', '.').toDoubleOrNull() ?: return null
        if (!angle.isFinite() || abs(angle) > 1_000_000.0) return null
        val radians = Math.toRadians(angle)
        val raw = when (function) {
            "sin", "sinus" -> sin(radians)
            "cos", "cosinus" -> cos(radians)
            "tan", "tangen" -> {
                if (abs(cos(radians)) < 1e-12) return "Nilai tangen tidak terdefinisi untuk sudut " + format(angle) + "°."
                tan(radians)
            }
            else -> return null
        }
        val value = if (abs(raw) < 1e-12) 0.0 else raw
        val label = when (function) {
            "sin", "sinus" -> "sin"
            "cos", "cosinus" -> "cos"
            else -> "tan"
        }
        return "Menghitung perbandingan trigonometri.\\n" +
            "Diketahui: sudut = " + format(angle) + "°.\\n" +
            "Rumus: " + label + "(θ), dengan sudut diubah dari derajat ke radian.\\n" +
            "Perhitungan: " + label + "(" + format(angle) + "°) = " + format(value) + ".\\n" +
            "Jawaban: " + label + "(" + format(angle) + "°) = " + format(value) + "."
    }

    private fun format(value: Double): String =
        DecimalFormat("0.########", DecimalFormatSymbols(Locale("id", "ID"))).format(value)
}
