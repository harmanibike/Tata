package com.harmanibike.voiceo3

import java.text.DecimalFormat
import java.text.DecimalFormatSymbols
import java.util.Locale

/** Penyelesai persamaan linear satu variabel sederhana, sepenuhnya lokal. */
internal class LinearEquationEngine {
    private val number = "[0-9]+(?:\\.[0-9]+)?"

    fun solve(rawText: String): String? {
        val text = rawText.lowercase(Locale("id", "ID"))
            .replace('−', '-')
            .replace(" ", "")
            .removeSuffix("?")
        if (text.count { it == '=' } != 1 || !text.contains('x')) return null
        val sides = text.split('=')
        if (sides.size != 2 || sides.any { it.isBlank() }) return null
        if (!sides.all { it.matches(Regex("[0-9.x+*/-]+")) }) return null
        val left = parseSide(sides[0]) ?: return null
        val right = parseSide(sides[1]) ?: return null
        if (left.variableCount + right.variableCount == 0) return null

        val coefficient = left.coefficient - right.coefficient
        val constant = right.constant - left.constant
        if (coefficient == 0.0) {
            return if (constant == 0.0) {
                "Persamaan ini memiliki banyak solusi karena kedua ruas selalu sama."
            } else {
                "Persamaan ini tidak memiliki solusi karena kedua ruas tidak mungkin sama."
            }
        }
        val answer = constant / coefficient
        if (!answer.isFinite()) return null
        val leftCheck = left.coefficient * answer + left.constant
        val rightCheck = right.coefficient * answer + right.constant
        return buildString {
            append("Kita selesaikan persamaan dengan menjaga kedua ruas tetap seimbang.\n")
            append("Persamaan: $text\n")
            append("Langkah 1: kumpulkan suku yang memuat x di ruas kiri dan konstanta di ruas kanan.\n")
            append("${format(coefficient)}x = ${format(constant)}\n")
            append("Langkah 2: bagi kedua ruas dengan ${format(coefficient)}.\n")
            append("x = ${format(constant)} ÷ ${format(coefficient)} = ${format(answer)}\n")
            append("Pemeriksaan: ruas kiri = ${format(leftCheck)}, ruas kanan = ${format(rightCheck)}.\n")
            append("Jawaban: x = ${format(answer)}.")
        }
    }

    private data class LinearForm(
        val coefficient: Double,
        val constant: Double,
        val variableCount: Int
    )

    private fun parseSide(side: String): LinearForm? {
        val terms = Regex("[+-]?[^+-]+").findAll(side).map { it.value }.toList()
        if (terms.isEmpty() || terms.joinToString("") != side) return null
        var coefficient = 0.0
        var constant = 0.0
        var variableCount = 0
        for (term in terms) {
            val variable = Regex("([+-]?)(?:($number)\\*?)?x").matchEntire(term)
            if (variable != null) {
                val sign = if (variable.groupValues[1] == "-") -1.0 else 1.0
                val amount = variable.groupValues[2].takeIf { it.isNotEmpty() }?.toDoubleOrNull() ?: 1.0
                coefficient += sign * amount
                variableCount++
                continue
            }
            val numeric = Regex("([+-]?)($number)").matchEntire(term) ?: return null
            val sign = if (numeric.groupValues[1] == "-") -1.0 else 1.0
            constant += sign * (numeric.groupValues[2].toDoubleOrNull() ?: return null)
        }
        return LinearForm(coefficient, constant, variableCount)
    }

    private fun format(value: Double): String =
        DecimalFormat("#,##0.########", DecimalFormatSymbols(Locale("id", "ID"))).format(value)
}
