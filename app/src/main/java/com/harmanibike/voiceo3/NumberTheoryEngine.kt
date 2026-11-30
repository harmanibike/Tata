package com.harmanibike.voiceo3

import java.text.DecimalFormat
import java.text.DecimalFormatSymbols
import java.util.Locale

/** Penalaran FPB dan KPK lokal dengan langkah algoritma Euclid. */
internal class NumberTheoryEngine {
    fun solve(rawText: String): String? {
        val text = rawText.lowercase(Locale("id", "ID")).trim()
            .replace(',', ' ')
            .replace(Regex("\\s+"), " ")
        val asksGcd = Regex("\\b(fpb|faktor persekutuan terbesar)\\b").containsMatchIn(text)
        val asksLcm = Regex("\\b(kpk|kelipatan persekutuan terkecil)\\b").containsMatchIn(text)
        if (asksGcd == asksLcm) return null

        val numbers = Regex("\\d+").findAll(text).mapNotNull { it.value.toLongOrNull() }.toList()
        if (numbers.size != 2) return null
        val (first, second) = numbers
        if (first !in 1L..1_000_000_000L || second !in 1L..1_000_000_000L) {
            return "Masukkan dua bilangan bulat positif dari 1 sampai 1.000.000.000."
        }

        val (gcd, steps) = euclid(first, second)
        return if (asksGcd) {
            buildString {
                append("Kita mencari FPB (Faktor Persekutuan Terbesar) dari $first dan $second.\n")
                append("Gunakan algoritma Euclid: bagi bilangan yang lebih besar, lalu lanjutkan dengan sisa pembagian.\n")
                steps.forEachIndexed { index, step -> append("Langkah ${index + 1}: $step\n") }
                append("Karena sisa akhirnya 0, FPB adalah pembagi terakhir yang bukan nol.\n")
                append("Jawaban: FPB($first, $second) = $gcd.")
            }
        } else {
            val lcm = (first / gcd) * second
            buildString {
                append("Kita mencari KPK (Kelipatan Persekutuan Terkecil) dari $first dan $second.\n")
                append("Langkah 1: cari FPB kedua bilangan dengan algoritma Euclid.\n")
                steps.forEachIndexed { index, step -> append("  ${index + 1}. $step\n") }
                append("Langkah 2: gunakan rumus KPK = (bilangan pertama ÷ FPB) × bilangan kedua.\n")
                append("KPK = ($first ÷ $gcd) × $second = $lcm.\n")
                append("Pemeriksaan: $lcm merupakan kelipatan $first dan $second.\n")
                append("Jawaban: KPK($first, $second) = $lcm.")
            }
        }
    }

    private fun euclid(a: Long, b: Long): Pair<Long, List<String>> {
        var x = a
        var y = b
        val steps = mutableListOf<String>()
        while (y != 0L) {
            val remainder = x % y
            steps += "$x = ($x ÷ $y) × ${x / y} + $remainder"
            x = y
            y = remainder
        }
        return x to steps
    }
}
