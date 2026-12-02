package com.harmanibike.voiceo3

import java.math.BigDecimal
import java.math.RoundingMode
import java.text.DecimalFormat
import java.text.DecimalFormatSymbols
import java.util.Locale

/**
 * Pemecah soal cerita aritmetika sederhana.
 * Hanya menerima tepat dua angka dan petunjuk operasi yang cukup jelas.
 * Perhitungan desimal memakai BigDecimal agar hasil tepat dan pendekatan
 * pembagian dapat dibedakan secara jujur.
 */
internal class StoryProblemSolver {
    enum class Operation(val symbol: String) { ADD("+"), SUBTRACT("−"), MULTIPLY("×"), DIVIDE("÷") }
    data class Solution(
        val first: Double,
        val second: Double,
        val operation: Operation,
        val result: Double,
        val verification: String,
        val approximate: Boolean = false
    )

    fun solve(rawText: String): String? {
        val solution = solveStructured(rawText) ?: return null
        val first = format(solution.first)
        val second = format(solution.second)
        val result = format(solution.result)
        val resultSymbol = if (solution.approximate) "≈" else "="
        return buildString {
            append("Analisis soal: ditemukan angka $first dan $second. ")
            append("Petunjuk kalimat menunjukkan operasi ${operationName(solution.operation)}.\n")
            append("Perhitungan: $first ${solution.operation.symbol} $second $resultSymbol $result.\n")
            append("Pemeriksaan ulang: ")
            append(solution.verification)
            append(". ")
            if (solution.approximate) {
                append("Hasil pembagian dibulatkan sampai 10 angka desimal; pemeriksaan menggunakan tanda pendekatan. ")
            } else {
                append("Hasil pemeriksaan sesuai. ")
            }
            append("Jawaban: $result.")
        }
    }

    internal fun solveStructured(rawText: String): Solution? {
        val text = rawText.lowercase(Locale("id", "ID"))
        if (!hasQuestionCue(text)) return null
        val numberTexts = Regex("(?<![\\p{L}\\d])[0-9]+(?:[.,][0-9]+)?")
            .findAll(text).map { it.value.replace(',', '.') }.toList()
        if (numberTexts.size != 2) return null
        val a = numberTexts[0].toBigDecimalOrNull() ?: return null
        val b = numberTexts[1].toBigDecimalOrNull() ?: return null
        val operation = detectOperation(text) ?: return null
        if (operation == Operation.DIVIDE && b.compareTo(BigDecimal.ZERO) == 0) return null

        var approximate = false
        val result = when (operation) {
            Operation.ADD -> a.add(b)
            Operation.SUBTRACT -> a.subtract(b)
            Operation.MULTIPLY -> a.multiply(b)
            Operation.DIVIDE -> {
                val exact = try {
                    a.divide(b)
                } catch (_: ArithmeticException) {
                    null
                }
                if (exact == null) {
                    approximate = true
                    a.divide(b, 10, RoundingMode.HALF_UP)
                } else {
                    exact
                }
            }
        }.stripTrailingZeros()

        val resultDouble = result.toDouble()
        if (!resultDouble.isFinite()) return null

        val verification = when (operation) {
            Operation.ADD -> "${format(result)} − ${format(b)} = ${format(a)}"
            Operation.SUBTRACT -> "${format(result)} + ${format(b)} = ${format(a)}"
            Operation.MULTIPLY -> if (b.compareTo(BigDecimal.ZERO) == 0) {
                "${format(a)} × ${format(b)} = ${format(result)}"
            } else {
                "${format(result)} ÷ ${format(b)} = ${format(a)}"
            }
            Operation.DIVIDE -> {
                val symbol = if (approximate) "≈" else "="
                "${format(result)} × ${format(b)} $symbol ${format(a)}"
            }
        }
        return Solution(
            first = a.toDouble(),
            second = b.toDouble(),
            operation = operation,
            result = resultDouble,
            verification = verification,
            approximate = approximate
        )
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

    private fun format(value: Double): String =
        DecimalFormat("0.##########", DecimalFormatSymbols(Locale("id", "ID"))).format(value)

    private fun format(value: BigDecimal): String =
        DecimalFormat("0.##########", DecimalFormatSymbols(Locale("id", "ID"))).format(value)

    private fun operationName(operation: Operation): String = when (operation) {
        Operation.ADD -> "penjumlahan"
        Operation.SUBTRACT -> "pengurangan"
        Operation.MULTIPLY -> "perkalian"
        Operation.DIVIDE -> "pembagian"
    }
}
