package com.harmanibike.voiceo3

import java.text.DecimalFormat
import java.text.DecimalFormatSymbols
import java.util.Locale
import kotlin.math.abs

/**
 * Pemecah soal cerita aritmetika sederhana.
 * Hanya menerima tepat dua angka dan petunjuk operasi yang cukup jelas.
 * Setiap hasil diperiksa ulang dengan operasi kebalikan sebelum dijawab.
 */
internal class StoryProblemSolver {
    enum class Operation(val symbol: String) { ADD("+"), SUBTRACT("−"), MULTIPLY("×"), DIVIDE("÷") }
    data class Solution(val first: Double, val second: Double, val operation: Operation, val result: Double, val verification: String)

    fun solve(rawText: String): String? {
        val solution = solveStructured(rawText) ?: return null
        val first = format(solution.first)
        val second = format(solution.second)
        val result = format(solution.result)
        return buildString {
            append("Analisis soal: ditemukan angka $first dan $second. ")
            append("Petunjuk kalimat menunjukkan operasi ${operationName(solution.operation)}.\n")
            append("Perhitungan: $first ${solution.operation.symbol} $second = $result.\n")
            append("Pemeriksaan ulang: ")
            append(solution.verification)
            append(". Hasil pemeriksaan sesuai.\n")
            append("Jawaban: $result.")
        }
    }

    internal fun solveStructured(rawText: String): Solution? {
        val text = rawText.lowercase(Locale("id", "ID"))
        if (!hasQuestionCue(text)) return null
        val numbers = Regex("(?<![\\p{L}\\d])[0-9]+(?:[.,][0-9]+)?")
            .findAll(text).mapNotNull { it.value.replace(',', '.').toDoubleOrNull() }.toList()
        if (numbers.size != 2) return null
        val operation = detectOperation(text) ?: return null
        val a = numbers[0]
        val b = numbers[1]
        if (!a.isFinite() || !b.isFinite()) return null

        val result = when (operation) {
            Operation.ADD -> a + b
            Operation.SUBTRACT -> a - b
            Operation.MULTIPLY -> a * b
            Operation.DIVIDE -> if (b == 0.0) return null else a / b
        }
        if (!result.isFinite()) return null

        val checked = when (operation) {
            Operation.ADD -> result - b
            Operation.SUBTRACT -> result + b
            Operation.MULTIPLY -> if (b == 0.0) return null else result / b
            Operation.DIVIDE -> result * b
        }
        if (!checked.isFinite() || !approximatelyEqual(checked, a)) return null

        val verification = when (operation) {
            Operation.ADD -> "${format(result)} − ${format(b)} = ${format(a)}"
            Operation.SUBTRACT -> "${format(result)} + ${format(b)} = ${format(a)}"
            Operation.MULTIPLY -> "${format(result)} ÷ ${format(b)} = ${format(a)}"
            Operation.DIVIDE -> "${format(result)} × ${format(b)} = ${format(a)}"
        }
        return Solution(a, b, operation, result, verification)
    }

    private fun detectOperation(text: String): Operation? = when {
        containsAny(text, "dibagi rata", "dibagikan kepada", "dibagikan ke", "dibagi kepada",
            "dibagi ke", "setiap orang mendapat", "masing masing mendapat") -> Operation.DIVIDE
        containsAny(text, "masing-masing berisi", "masing masing berisi", "setiap kotak berisi",
            "tiap kotak berisi", "masing masing ada") -> Operation.MULTIPLY
        containsAny(text, "sisa", "tersisa", "diberikan", "diambil", "dipakai", "terjual",
            "dimakan", "berkurang", "kehilangan", "menggunakan", "membayar") -> Operation.SUBTRACT
        containsAny(text, "lalu membeli", "kemudian membeli", "mendapat lagi", "ditambah",
            "bertambah", "digabung", "total", "jumlah seluruh", "semua berjumlah") -> Operation.ADD
        containsAny(text, "masing-masing", "masing masing", "setiap", "tiap", "per kotak",
            "per orang", "masing2") -> Operation.MULTIPLY
        else -> null
    }

    private fun hasQuestionCue(text: String): Boolean =
        containsAny(text, "berapa", "jumlah", "total", "sisa", "tersisa", "masing-masing",
            "masing masing", "setiap", "tiap", "dibagikan", "dibagi rata", "berapa banyak")

    private fun containsAny(text: String, vararg cues: String): Boolean = cues.any { text.contains(it) }
    private fun approximatelyEqual(left: Double, right: Double): Boolean =
        abs(left - right) <= maxOf(1e-9, abs(right) * 1e-9)

    private fun format(value: Double): String =
        DecimalFormat("0.##########", DecimalFormatSymbols(Locale("id", "ID"))).format(value)

    private fun operationName(operation: Operation): String = when (operation) {
        Operation.ADD -> "penjumlahan"
        Operation.SUBTRACT -> "pengurangan"
        Operation.MULTIPLY -> "perkalian"
        Operation.DIVIDE -> "pembagian"
    }
}
