package com.harmanibike.voiceo3

import java.text.DecimalFormat
import java.text.DecimalFormatSymbols
import java.util.Locale
import kotlin.math.sqrt

/**
 * Statistik deskriptif dasar dan peluang sederhana.
 * Menerima data numerik eksplisit; tidak menebak data yang tidak diberikan.
 */
internal class StatisticsProbabilityEngine {
    private val locale = Locale("id", "ID")
    private val numberPattern = Regex("""-?\d+(?:\.\d+)?""")

    fun solve(rawText: String): String? {
        val text = rawText.lowercase(locale).trim()
        probability(text)?.let { return it }
        return statistics(text)
    }

    private fun statistics(text: String): String? {
        val operation = when {
            listOf("rata-rata", "rerata", "mean").any(text::contains) -> "mean"
            listOf("median", "nilai tengah").any(text::contains) -> "median"
            listOf("modus", "mode").any(text::contains) -> "mode"
            listOf("jangkauan", "range").any(text::contains) -> "range"
            listOf("simpangan baku", "standar deviasi", "standard deviation").any(text::contains) -> "deviation"
            else -> return null
        }
        val marker = listOf("data", "dari", "adalah").firstOrNull { text.contains(it) }
        val tail = if (marker == null) text else text.substringAfter(marker)
        val values = numberPattern.findAll(tail).mapNotNull { it.value.toDoubleOrNull() }.toList()
        if (values.size !in 2..1000 || values.any { !it.isFinite() }) return null
        val sorted = values.sorted()
        val mean = values.average()
        val median = if (sorted.size % 2 == 1) sorted[sorted.size / 2]
            else (sorted[sorted.size / 2 - 1] + sorted[sorted.size / 2]) / 2.0
        val counts = values.groupingBy { it }.eachCount()
        val maxCount = counts.values.maxOrNull() ?: 0
        val modes = if (maxCount <= 1) emptyList() else counts.filterValues { it == maxCount }.keys.sorted()
        val result = when (operation) {
            "mean" -> "Rata-rata = jumlah seluruh data ÷ banyak data = ${format(values.sum())} ÷ ${values.size} = ${format(mean)}."
            "median" -> "Urutkan data: ${sorted.joinToString(", ") { format(it) }}. Karena ada ${sorted.size} data, median = ${format(median)}."
            "mode" -> if (modes.isEmpty()) "Tidak ada modus karena semua nilai muncul dengan frekuensi yang sama."
                else "Frekuensi tertinggi adalah $maxCount kali. Modus: ${modes.joinToString(", ") { format(it) }}."
            "range" -> "Jangkauan = nilai terbesar − nilai terkecil = ${format(sorted.last())} − ${format(sorted.first())} = ${format(sorted.last() - sorted.first())}."
            else -> {
                val variance = values.sumOf { (it - mean) * (it - mean) } / values.size
                "Simpangan baku populasi = √(jumlah kuadrat selisih ÷ banyak data) = √${format(variance)} = ${format(sqrt(variance))}."
            }
        }
        return buildString {
            append("Statistik deskriptif\n")
            append("Data: ${values.joinToString(", ") { format(it) }} (n = ${values.size}).\n")
            append(result)
            if (operation != "mean") append("\nRata-rata data: ${format(mean)}.")
            append("\nJawaban: ")
            append(when (operation) {
                "mean" -> format(mean)
                "median" -> format(median)
                "mode" -> if (modes.isEmpty()) "tidak ada modus" else modes.joinToString(", ") { format(it) }
                "range" -> format(sorted.last() - sorted.first())
                else -> format(sqrt(values.sumOf { (it - mean) * (it - mean) } / values.size))
            })
        }
    }

    private fun probability(text: String): String? {
        if (!listOf("peluang", "probabilitas", "kemungkinan").any(text::contains)) return null
        val favorable: Double
        val total: Double
        val explicit = Regex("""(-?\d+(?:\.\d+)?)\s+dari\s+(-?\d+(?:\.\d+)?)""").find(text)
        if (explicit != null) {
            favorable = explicit.groupValues[1].toDoubleOrNull() ?: return null
            total = explicit.groupValues[2].toDoubleOrNull() ?: return null
        } else if (text.contains("dadu")) {
            total = 6.0
            favorable = when {
                text.contains("genap") || text.contains("ganjil") -> 3.0
                Regex("""angka\s+6\b""").containsMatchIn(text) -> 1.0
                Regex("""angka\s+[1-5]\b""").containsMatchIn(text) -> 1.0
                else -> return null
            }
        } else if (text.contains("koin") || text.contains("mata uang")) {
            total = 2.0
            favorable = if (listOf("gambar", "angka", "kepala", "ekor").any(text::contains)) 1.0 else return null
        } else return null

        if (!favorable.isFinite() || !total.isFinite() || total <= 0.0 || favorable < 0.0 || favorable > total) {
            return "Peluang harus memenuhi 0 ≤ kejadian yang diharapkan ≤ seluruh kemungkinan, dan jumlah kemungkinan harus lebih dari 0."
        }
        val gcd = gcd(favorable.toLong(), total.toLong())
        val percentage = favorable / total * 100.0
        return buildString {
            append("Peluang adalah perbandingan banyak kejadian yang diharapkan dengan seluruh hasil yang mungkin.\n")
            append("Rumus: P(A) = n(A) ÷ n(S).\n")
            append("Substitusi: P(A) = ${format(favorable)} ÷ ${format(total)} = ${format(favorable / total)}.\n")
            append("Persentase peluang = ${format(percentage)}%.\n")
            if (favorable % 1.0 == 0.0 && total % 1.0 == 0.0) {
                append("Bentuk pecahan sederhana: ${(favorable.toLong() / gcd)}/${(total.toLong() / gcd)}.\n")
            }
            append("Jawaban: ${format(favorable / total)} atau ${format(percentage)}%.")
        }
    }

    private fun gcd(a: Long, b: Long): Long {
        var x = a
        var y = b
        while (y != 0L) { val r = x % y; x = y; y = r }
        return if (x == 0L) 1L else x
    }

    private fun format(value: Double): String =
        DecimalFormat("#,##0.########", DecimalFormatSymbols(locale)).format(value)
}
