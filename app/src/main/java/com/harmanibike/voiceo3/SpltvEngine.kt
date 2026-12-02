package com.harmanibike.voiceo3

import java.text.DecimalFormat
import java.text.DecimalFormatSymbols
import java.util.Locale
import kotlin.math.abs

/** Penyelesai SPLTV numerik untuk tiga persamaan dengan variabel x, y, dan z. */
internal class SpltvEngine {
    fun solve(rawText: String): String? {
        var prompt = rawText.lowercase(Locale("id", "ID"))
            .replace('−', '-').replace(',', '.').trim()
        listOf("selesaikan", "tentukan", "hitung").forEach { prefix ->
            if (prompt.startsWith(prefix)) prompt = prompt.removePrefix(prefix).trim()
        }
        val equations = prompt.split(Regex("\\s+(?:dan|serta)\\s+|[;\\n]+"))
            .map { it.trim().replace(" ", "") }
            .filter { it.isNotEmpty() }
        if (equations.size != 3 || equations.any { it.count { c -> c == '=' } != 1 }) return null

        val parsed = equations.map { parseEquation(it) ?: return null }
        // Matriks augmented [x y z | konstanta].
        val matrix = Array(3) { row -> doubleArrayOf(
            parsed[row][0], parsed[row][1], parsed[row][2], parsed[row][3]
        ) }
        if (matrix.any { row -> row.any { !it.isFinite() } }) return null

        val scale = maxOf(1.0, matrix.maxOf { row -> row.take(4).maxOf { abs(it) } })
        val epsilon = 1e-10 * scale
        var pivotRow = 0
        val pivotColumns = mutableListOf<Int>()
        for (column in 0..2) {
            var best = pivotRow
            for (r in pivotRow until 3) if (abs(matrix[r][column]) > abs(matrix[best][column])) best = r
            if (abs(matrix[best][column]) <= epsilon) continue
            val temp = matrix[pivotRow]
            matrix[pivotRow] = matrix[best]
            matrix[best] = temp

            val pivot = matrix[pivotRow][column]
            for (c in column..3) matrix[pivotRow][c] /= pivot
            for (r in 0..2) {
                if (r == pivotRow) continue
                val factor = matrix[r][column]
                for (c in column..3) matrix[r][c] -= factor * matrix[pivotRow][c]
            }
            pivotColumns += column
            pivotRow++
            if (pivotRow == 3) break
        }

        val inconsistent = matrix.any { row ->
            abs(row[0]) <= epsilon && abs(row[1]) <= epsilon &&
                abs(row[2]) <= epsilon && abs(row[3]) > epsilon
        }
        if (inconsistent) {
            return "SPLTV tidak memiliki solusi karena hasil eliminasi menghasilkan persamaan yang bertentangan."
        }
        if (pivotColumns.size < 3) {
            return "SPLTV memiliki tak terhingga banyak solusi (variabel bebas), sehingga tidak ada satu nilai tunggal untuk x, y, dan z."
        }

        val values = DoubleArray(3)
        for (r in 0..2) values[pivotColumns[r]] = matrix[r][3]
        if (values.any { !it.isFinite() }) return null

        val checks = parsed.map { row ->
            row[0] * values[0] + row[1] * values[1] + row[2] * values[2]
        }
        return buildString {
            append("Kita selesaikan SPLTV dengan eliminasi Gauss.\n")
            append("Persamaan (1): \${equations[0]}\n")
            append("Persamaan (2): \${equations[1]}\n")
            append("Persamaan (3): \${equations[2]}\n")
            append("Langkah 1: susun koefisien x, y, z dan konstanta ke dalam matriks augmented.\n")
            append("Langkah 2: lakukan operasi baris elementer hingga bentuk eselon tereduksi.\n")
            append("Langkah 3: baca nilai setiap variabel dari matriks hasil.\n")
            append("Pemeriksaan: hasil substitusi ke tiga persamaan adalah ")
            append(checks.joinToString(", ") { format(it) })
            append(" (sesuai konstanta \${parsed.joinToString(", ") { format(it[3]) }}).\n")
            append("Jawaban: x = \${format(values[0])}, y = \${format(values[1])}, z = \${format(values[2])}.")
        }
    }

    // Returns coefficients [x, y, z, constant] for ax + by + cz = d.
    private fun parseEquation(source: String): DoubleArray? {
        val sides = source.split('=')
        if (sides.size != 2 || sides.any { it.isEmpty() }) return null
        val left = parseExpression(sides[0]) ?: return null
        val right = parseExpression(sides[1]) ?: return null
        return doubleArrayOf(
            left[0] - right[0], left[1] - right[1], left[2] - right[2],
            right[3] - left[3]
        )
    }

    private fun parseExpression(source: String): DoubleArray? {
        val result = DoubleArray(4)
        var index = 0
        while (index < source.length) {
            var sign = 1.0
            if (source[index] == '+' || source[index] == '-') {
                if (source[index] == '-') sign = -1.0
                index++
            } else if (index > 0) return null

            val start = index
            while (index < source.length && (source[index].isDigit() || source[index] == '.')) index++
            val numberText = source.substring(start, index)
            if (numberText.count { it == '.' } > 1) return null
            val number = if (numberText.isEmpty()) 1.0 else numberText.toDoubleOrNull() ?: return null
            if (index >= source.length) {
                if (numberText.isEmpty()) return null
                result[3] += sign * number
                break
            }
            val variableIndex = when (source[index]) {
                'x' -> 0
                'y' -> 1
                'z' -> 2
                else -> -1
            }
            if (variableIndex >= 0) {
                result[variableIndex] += sign * number
                index++
            } else {
                if (numberText.isEmpty()) return null
                result[3] += sign * number
            }
        }
        if (result.any { !it.isFinite() }) return null
        return result
    }

    private fun format(value: Double): String =
        DecimalFormat("#,##0.########", DecimalFormatSymbols(Locale("id", "ID"))).format(value)
}
