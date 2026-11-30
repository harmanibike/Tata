package com.harmanibike.voiceo3

import java.text.DecimalFormat
import java.text.DecimalFormatSymbols
import java.util.Locale
import kotlin.math.abs
import kotlin.math.roundToLong

/**
 * Penalaran perbandingan sederhana yang berjalan sepenuhnya lokal.
 * Mendukung penyederhanaan a:b dan proporsi satu variabel a:b = c:x / a:b = x:d.
 */
internal class RatioProportionEngine {
    private val number = "(\\d+(?:[.,]\\d+)?)"

    fun solve(rawText: String): String? {
        val text = rawText.lowercase(Locale("id", "ID"))
            .replace(Regex("(?<=\\d),(?=\\d)"), ".")
            .replace("\u00a0", " ")
            .trim()

        solveProportion(text)?.let { return it }
        return simplifyRatio(text)
    }

    private fun simplifyRatio(text: String): String? {
        if (!containsAny(text, "perbandingan", "rasio", "sederhanakan", "disederhanakan")) return null
        val match = Regex("(?<![\\w.])$number\\s*:\\s*$number(?![\\w.])").find(text) ?: return null
        val a = match.groupValues[1].toDoubleOrNull() ?: return null
        val b = match.groupValues[2].toDoubleOrNull() ?: return null
        if (!a.isFinite() || !b.isFinite() || a < 0.0 || b < 0.0 || (a == 0.0 && b == 0.0)) return null

        val scale = 1_000_000.0
        val ai = (a * scale).roundToLong()
        val bi = (b * scale).roundToLong()
        if (abs(a * scale - ai) > 1e-6 || abs(b * scale - bi) > 1e-6) return null
        val divisor = gcd(abs(ai), abs(bi)).coerceAtLeast(1L)
        val left = ai / divisor
        val right = bi / divisor
        return buildString {
            append("Perbandingan awal: ${format(a)}:${format(b)}.\n")
            append("Cari FPB dari kedua bilangan: FPB($ai, $bi) = $divisor.\n")
            append("Bagi kedua sisi dengan FPB: $left:$right.\n")
            append("Jawaban: perbandingan paling sederhana adalah $left:$right.\n")
            append("Jika ditulis sebagai pecahan kiri terhadap kanan: ${fractionText(left, right)}.")
        }
    }

    private fun solveProportion(text: String): String? {
        if (!containsAny(text, "perbandingan", "rasio", "proporsi", "jika")) return null
        val pattern = Regex("(?<![\\w.])$number\\s*:\\s*$number\\s*=\\s*(?:$number\\s*:\\s*x|x\\s*:\\s*$number)(?![\\w.])")
        val match = pattern.find(text) ?: return null
        val a = match.groupValues[1].toDoubleOrNull() ?: return null
        val b = match.groupValues[2].toDoubleOrNull() ?: return null
        val rightThird = match.groupValues[3].toDoubleOrNull()
        val rightFourth = match.groupValues[4].toDoubleOrNull()
        if (!a.isFinite() || !b.isFinite() || a == 0.0) return null

        val x: Double
        val explanation: String
        if (rightThird != null) {
            val c = rightThird
            if (!c.isFinite()) return null
            x = b * c / a
            explanation = "Kalikan silang: $a × x = $b × $c, sehingga x = ($b × $c) ÷ $a."
        } else {
            val d = rightFourth ?: return null
            if (!d.isFinite() || b == 0.0) return null
            x = a * d / b
            explanation = "Kalikan silang: $a × $d = $b × x, sehingga x = ($a × $d) ÷ $b."
        }
        if (!x.isFinite()) return null
        return buildString {
            append("Perbandingan senilai: ${format(a)}:${format(b)} = ")
            append(if (rightThird != null) "${format(rightThird)}:x.\n" else "x:${format(rightFourth!!)}.\n")
            append(explanation).append("\n")
            append("Jawaban: x = ${format(x)}.")
        }
    }

    private fun fractionText(numerator: Long, denominator: Long): String {
        if (denominator == 0L) return "tidak terdefinisi"
        val glyph = when ("$numerator/$denominator") {
            "1/2" -> "½"
            "1/3" -> "⅓"
            "2/3" -> "⅔"
            "1/4" -> "¼"
            "3/4" -> "¾"
            "1/5" -> "⅕"
            "2/5" -> "⅖"
            "3/5" -> "⅗"
            "4/5" -> "⅘"
            "1/6" -> "⅙"
            "5/6" -> "⅚"
            "1/8" -> "⅛"
            "3/8" -> "⅜"
            "5/8" -> "⅝"
            "7/8" -> "⅞"
            else -> "$numerator/$denominator"
        }
        return "$glyph ($numerator/$denominator)"
    }

    private fun gcd(first: Long, second: Long): Long {
        var a = first
        var b = second
        while (b != 0L) {
            val remainder = a % b
            a = b
            b = remainder
        }
        return a
    }

    private fun containsAny(text: String, vararg cues: String): Boolean = cues.any(text::contains)

    private fun format(value: Double): String =
        DecimalFormat("0.##########", DecimalFormatSymbols(Locale("id", "ID"))).format(value)
}
