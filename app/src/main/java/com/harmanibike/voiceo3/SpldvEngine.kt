package com.harmanibike.voiceo3

import java.text.DecimalFormat
import java.text.DecimalFormatSymbols
import java.util.Locale

/** Penyelesai SPLDV dua persamaan linear dengan variabel x dan y. */
internal class SpldvEngine {
    fun solve(rawText: String): String? {
        var prompt = rawText.lowercase(Locale("id", "ID"))
            .replace('−', '-').replace(',', '.').trim()
        if ("selesaikan" in prompt) prompt = prompt.substringAfterLast("selesaikan")
        if ("hitung" in prompt) prompt = prompt.substringAfterLast("hitung")
        val normalized = prompt.trim()
        val equations = normalized.split(Regex("\\s+(?:dan|serta)\\s+|[;\\n]+"))
            .map { it.trim().replace(" ", "") }
            .filter { it.isNotEmpty() }
        if (equations.size != 2 || equations.any { it.count { c -> c == '=' } != 1 }) return null
        val first = parseEquation(equations[0]) ?: return null
        val second = parseEquation(equations[1]) ?: return null

        val determinant = first.a * second.b - second.a * first.b
        val scale = maxOf(1.0, kotlin.math.abs(first.a * second.b), kotlin.math.abs(second.a * first.b))
        if (kotlin.math.abs(determinant) <= 1e-10 * scale) {
            val sameX = kotlin.math.abs(first.a * second.c - second.a * first.c) < 1e-9
            val sameY = kotlin.math.abs(first.b * second.c - second.b * first.c) < 1e-9
            return if (sameX && sameY) {
                "Kedua persamaan saling bergantung, sehingga memiliki tak terhingga banyak pasangan solusi."
            } else {
                "SPLDV ini tidak memiliki solusi karena kedua persamaan sejajar dan tidak berpotongan."
            }
        }

        val x = (first.c * second.b - second.c * first.b) / determinant
        val y = (first.a * second.c - second.a * first.c) / determinant
        if (!x.isFinite() || !y.isFinite()) return null
        val check1 = first.a * x + first.b * y
        val check2 = second.a * x + second.b * y
        return buildString {
            append("Kita selesaikan SPLDV dengan metode eliminasi dan substitusi.\\n")
            append("Persamaan (1): ${equations[0]}\\nPersamaan (2): ${equations[1]}\\n")
            append("Langkah 1: eliminasi salah satu variabel dari kedua persamaan.\\n")
            append("Determinan = a₁b₂ − a₂b₁ = ${format(determinant)}.\\n")
            append("Langkah 2: gunakan aturan Cramer untuk mencari x dan y.\\n")
            append("x = ${format(x)}, y = ${format(y)}.\\n")
            append("Pemeriksaan: persamaan (1) menghasilkan ${format(check1)} = ${format(first.c)}, ")
            append("persamaan (2) menghasilkan ${format(check2)} = ${format(second.c)}.\\n")
            append("Jawaban: x = ${format(x)} dan y = ${format(y)}.")
        }
    }

    private data class Equation(val a: Double, val b: Double, val c: Double)

    private fun parseEquation(source: String): Equation? {
        val sides = source.split('=')
        if (sides.size != 2 || sides.any { it.isEmpty() }) return null
        val left = parseExpression(sides[0]) ?: return null
        val right = parseExpression(sides[1]) ?: return null
        return Equation(left.first - right.first, left.second - right.second, right.third - left.third)
    }

    // Returns coefficients (x, y, constant).
    private fun parseExpression(source: String): Triple<Double, Double, Double>? {
        var x = 0.0
        var y = 0.0
        var constant = 0.0
        var index = 0
        while (index < source.length) {
            var sign = 1.0
            if (source[index] == '+' || source[index] == '-') {
                if (source[index] == '-') sign = -1.0
                index++
            } else if (index > 0) return null

            val numberStart = index
            while (index < source.length && (source[index].isDigit() || source[index] == '.')) index++
            val numberText = source.substring(numberStart, index)
            if (numberText.count { it == '.' } > 1) return null
            val number = if (numberText.isEmpty()) 1.0 else numberText.toDoubleOrNull() ?: return null
            if (index >= source.length) {
                if (numberText.isEmpty()) return null
                constant += sign * number
                break
            }
            when (source[index]) {
                'x' -> { x += sign * number; index++ }
                'y' -> { y += sign * number; index++ }
                else -> {
                    if (numberText.isEmpty()) return null
                    constant += sign * number
                }
            }
        }
        if (!x.isFinite() || !y.isFinite() || !constant.isFinite()) return null
        return Triple(x, y, constant)
    }

    private fun format(value: Double): String =
        DecimalFormat("#,##0.########", DecimalFormatSymbols(Locale("id", "ID"))).format(value)
}
