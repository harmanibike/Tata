package com.harmanibike.voiceo3

import java.text.DecimalFormat
import java.text.DecimalFormatSymbols
import java.util.Locale
import kotlin.math.PI

/**
 * Penalaran geometri dasar 2D/3D. Hanya menerima bentuk soal yang jelas
 * dan ukuran numerik positif; tidak menebak bentuk atau satuan yang hilang.
 */
internal class GeometryMeasurementEngine {
    private val locale = Locale("id", "ID")
    private val numberRegex = Regex("(?<![a-z])\\d+(?:[,.]\\d+)?")

    fun solve(rawText: String): String? {
        val text = rawText.lowercase(locale).replace('×', 'x').trim()
        val values = numberRegex.findAll(text).mapNotNull {
            it.value.replace(',', '.').toDoubleOrNull()
        }.toList()
        if (values.any { !it.isFinite() || it <= 0.0 }) return null

        val unitMatches = Regex("\\d+(?:[,.]\\d+)?\\s*(mm|cm|km|m)\\b").findAll(text)
            .map { it.groupValues[1] }.toList()
        if (unitMatches.isNotEmpty() &&
            (unitMatches.size != values.size || unitMatches.distinct().size != 1)
        ) return null
        val unit = unitMatches.firstOrNull() ?: "satuan"
        val shape = when {
            text.contains("balok") -> "balok"
            text.contains("kubus") -> "kubus"
            text.contains("lingkaran") || text.contains("lingkar") -> "lingkaran"
            text.contains("segitiga") -> "segitiga"
            text.contains("persegi panjang") || text.contains("persegipanjang") -> "persegi panjang"
            // Two dimensions (panjang + lebar) describe a rectangle, even if casually called persegi.
            text.contains("panjang") && text.contains("lebar") -> "persegi panjang"
            text.contains("persegi") || text.contains("bujur sangkar") -> "persegi"
            else -> return null
        }
        val task = when {
            text.contains("volume") -> "volume"
            text.contains("keliling") -> "keliling"
            text.contains("luas") -> "luas"
            else -> return null
        }

        val required = when (shape) {
            "balok" -> 3
            "kubus", "lingkaran", "persegi" -> 1
            "persegi panjang", "segitiga" -> 2
            else -> return null
        }
        if (values.size != required) return null
        val a = values[0]
        val circleRadius = if (shape == "lingkaran" && text.contains("diameter")) a / 2.0 else a
        val b = values.getOrNull(1) ?: 0.0
        val c = values.getOrNull(2) ?: 0.0

        val result = when (shape to task) {
            "persegi" to "luas" -> a * a
            "persegi" to "keliling" -> 4 * a
            "persegi panjang" to "luas" -> a * b
            "persegi panjang" to "keliling" -> 2 * (a + b)
            "segitiga" to "luas" -> 0.5 * a * b
            "lingkaran" to "luas" -> PI * circleRadius * circleRadius
            "lingkaran" to "keliling" -> 2 * PI * circleRadius
            "kubus" to "volume" -> a * a * a
            "balok" to "volume" -> a * b * c
            else -> return null
        }
        if (!result.isFinite()) return null

        val label = when (task) {
            "luas" -> "luas"
            "keliling" -> "keliling"
            else -> "volume"
        }
        val dimension = when (task) {
            "luas" -> "$unit²"
            "volume" -> "$unit³"
            else -> unit
        }
        val formula = when (shape to task) {
            "persegi" to "luas" -> "L = s × s"
            "persegi" to "keliling" -> "K = 4 × s"
            "persegi panjang" to "luas" -> "L = p × l"
            "persegi panjang" to "keliling" -> "K = 2 × (p + l)"
            "segitiga" to "luas" -> "L = ½ × alas × tinggi"
            "lingkaran" to "luas" -> "L = π × r × r"
            "lingkaran" to "keliling" -> "K = 2 × π × r"
            "kubus" to "volume" -> "V = s × s × s"
            "balok" to "volume" -> "V = p × l × t"
            else -> return null
        }
        val calculation = when (shape to task) {
            "persegi" to "luas" -> "$a × $a"
            "persegi" to "keliling" -> "4 × $a"
            "persegi panjang" to "luas" -> "$a × $b"
            "persegi panjang" to "keliling" -> "2 × ($a + $b)"
            "segitiga" to "luas" -> "½ × $a × $b"
            "lingkaran" to "luas" -> "π × ${format(circleRadius)} × ${format(circleRadius)}"
            "lingkaran" to "keliling" -> "2 × π × ${format(circleRadius)}"
            "kubus" to "volume" -> "$a × $a × $a"
            "balok" to "volume" -> "$a × $b × $c"
            else -> return null
        }
        val note = if (shape == "lingkaran") "Gunakan π ≈ 3,14159265 sehingga hasil desimal merupakan pendekatan." else ""
        return buildString {
            append("Menghitung $label $shape.\n")
            if (shape == "persegi panjang" && text.contains("persegi") && !text.contains("persegi panjang")) {
                append("Catatan: karena soal memberikan panjang dan lebar, bentuknya dihitung sebagai persegi panjang.\n")
            }
            append("Diketahui: ")
            append(when (shape) {
                "persegi", "kubus" -> "sisi = ${format(a)} $unit"
                "lingkaran" -> if (text.contains("diameter")) {
                    "diameter = ${format(a)} $unit, jari-jari = ${format(circleRadius)} $unit"
                } else "jari-jari = ${format(a)} $unit"
                "persegi panjang" -> "panjang = ${format(a)} $unit, lebar = ${format(b)} $unit"
                "segitiga" -> "alas = ${format(a)} $unit, tinggi = ${format(b)} $unit"
                else -> "panjang = ${format(a)} $unit, lebar = ${format(b)} $unit, tinggi = ${format(c)} $unit"
            })
            append(".\nRumus: $formula.\n")
            append("Substitusi: $calculation.\n")
            if (note.isNotEmpty()) append("$note\n")
            append("Jawaban: ${format(result)} $dimension.")
        }
    }

    private fun format(value: Double): String =
        DecimalFormat("#,##0.########", DecimalFormatSymbols(locale)).format(value)
}
