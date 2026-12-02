package com.harmanibike.voiceo3

import java.math.BigDecimal
import java.math.RoundingMode
import java.text.DecimalFormat
import java.text.DecimalFormatSymbols
import java.util.Locale

/**
 * Menangani soal cerita dengan tiga sampai lima angka dan operasi berurutan.
 * Setiap operasi harus memiliki petunjuk bahasa yang jelas di antara dua angka
 * terkait; jika tidak, solver menolak agar tidak mengarang maksud soal.
 */
internal class MultiStepStoryProblemSolver {
    private enum class Operation(val symbol: String) {
        ADD("+"), SUBTRACT("−"), MULTIPLY("×"), DIVIDE("÷")
    }

    private data class Step(
        val left: BigDecimal,
        val right: BigDecimal,
        val operation: Operation,
        val result: BigDecimal,
        val verification: String,
        val approximate: Boolean = false
    )

    fun solve(rawText: String): String? {
        val text = rawText.lowercase(Locale("id", "ID"))
        if (!listOf("berapa", "jumlah", "total", "sisa", "tersisa").any { text.contains(it) }) return null
        val matches = Regex("(?<![\\p{L}\\d])[0-9]+(?:[.,][0-9]+)?").findAll(text).toList()
        if (matches.size !in 3..5) return null
        val values = matches.map { it.value.replace(',', '.').toBigDecimalOrNull() ?: return null }
        var current = values.first()
        val steps = mutableListOf<Step>()

        for (index in 1 until matches.size) {
            val cueEnd = if (index + 1 < matches.size) matches[index + 1].range.first else text.length
            val cueRegion = text.substring(matches[index - 1].range.last + 1, cueEnd)
            val operation = detectOperation(
                cueRegion,
                matches[index].range.first - (matches[index - 1].range.last + 1),
                matches[index].range.last + 1 - (matches[index - 1].range.last + 1)
            ) ?: return null
            val step = calculate(current, values[index], operation) ?: return null
            steps += step
            current = step.result
        }

        return buildString {
            append("Mari kita selesaikan soal ini secara bertahap.\\n")
            append("Angka awal: ${format(values.first())}.\\n")
            steps.forEachIndexed { index, step ->
                append("Langkah ${index + 1}: ${format(step.left)} ${step.operation.symbol} ${format(step.right)} = ${format(step.result)}")
                if (step.approximate) append(" (dibulatkan sampai 8 angka desimal)")
                append(".\\n")
                append("Pemeriksaan: ${step.verification}.\\n")
            }
            append("Jawaban akhir: ${format(current)}.")
            if (steps.any { it.approximate }) append(" Ada pembagian yang hasilnya berupa pendekatan.")
        }
    }

    private fun detectOperation(region: String, operandStart: Int, operandEnd: Int): Operation? {
        val cues = listOf(
            Operation.DIVIDE to listOf("dibagikan", "dibagi sama rata", "dibagi rata", "dibagi kepada", "dibagi ke", "dibagi"),
            Operation.MULTIPLY to listOf(
                "masing-masing berisi", "masing masing berisi", "masing2 berisi",
                "setiap kotak berisi", "tiap kotak berisi", "setiap wadah berisi",
                "tiap wadah berisi", "setiap rak berisi", "tiap rak berisi", "kali lipat"
            ),
            Operation.SUBTRACT to listOf(
                "memberikan", "diberikan", "diambil", "terjual", "dimakan", "dipakai",
                "digunakan", "berkurang", "kehilangan", "mengurangi", "membayar", "menggunakan"
            ),
            Operation.ADD to listOf("membeli", "mendapat", "ditambah", "menambahkan", "bertambah", "memperoleh", "menerima", "diterima")
        )
        val candidates = cues.flatMap { (operation, words) ->
            words.mapNotNull { cue ->
                val position = region.indexOf(cue)
                if (position < 0) null else {
                    val cueEnd = position + cue.length
                    val distance = when {
                        cueEnd <= operandStart -> operandStart - cueEnd
                        position >= operandEnd -> position - operandEnd
                        else -> 0
                    }
                    operation to distance
                }
            }
        }
        val nearestDistance = candidates.minOfOrNull { it.second } ?: return null
        return candidates.filter { it.second == nearestDistance }.map { it.first }.distinct().singleOrNull()
    }

    private fun calculate(left: BigDecimal, right: BigDecimal, operation: Operation): Step? {
        return when (operation) {
            Operation.ADD -> {
                val result = left.add(right).stripTrailingZeros()
                Step(left, right, operation, result, "${format(result)} − ${format(right)} = ${format(left)}")
            }
            Operation.SUBTRACT -> {
                val result = left.subtract(right).stripTrailingZeros()
                Step(left, right, operation, result, "${format(result)} + ${format(right)} = ${format(left)}")
            }
            Operation.MULTIPLY -> {
                val result = left.multiply(right).stripTrailingZeros()
                val verification = if (right.compareTo(BigDecimal.ZERO) == 0) {
                    "${format(left)} × ${format(right)} = ${format(result)}"
                } else {
                    "${format(result)} ÷ ${format(right)} = ${format(left)}"
                }
                Step(left, right, operation, result, verification)
            }
            Operation.DIVIDE -> {
                if (right.compareTo(BigDecimal.ZERO) == 0) return null
                val exact = try { left.divide(right) } catch (_: ArithmeticException) { null }
                val result = (exact ?: left.divide(right, 8, RoundingMode.HALF_UP)).stripTrailingZeros()
                val checkSymbol = if (exact == null) "≈" else "="
                Step(left, right, operation, result, "${format(result)} × ${format(right)} $checkSymbol ${format(left)}", exact == null)
            }
        }
    }

    private fun format(value: BigDecimal): String =
        DecimalFormat("0.########", DecimalFormatSymbols(Locale("id", "ID"))).format(value)
}
