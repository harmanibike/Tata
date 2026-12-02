package com.harmanibike.voiceo3

import java.text.DecimalFormat
import java.text.DecimalFormatSymbols
import java.util.Locale

/** Penyelesai pertidaksamaan linear satu variabel dengan pembalikan tanda yang benar. */
internal class LinearInequalityEngine {
    fun solve(rawText: String): String? {
        var text = rawText.lowercase(Locale("id", "ID"))
            .replace('−', '-').replace('≤', '<').replace('≥', '>')
            .replace(',', '.').replace(" ", "").removeSuffix("?")
        text = text.substringAfterLast("selesaikan", text)
            .substringAfterLast("tentukan", text)
            .substringAfterLast("hitung", text)

        val operator = listOf("<=", ">=", "<", ">").firstOrNull { text.contains(it) } ?: return null
        if (text.count { it == '<' || it == '>' } != 1) return null
        val sides = text.split(operator)
        if (sides.size != 2 || sides.any { it.isBlank() }) return null
        val left = parseLinear(sides[0]) ?: return null
        val right = parseLinear(sides[1]) ?: return null
        val a = left.first - right.first
        val b = right.second - left.second
        val strict = operator == "<" || operator == ">"
        val less = operator == "<" || operator == "<="

        if (a == 0.0) {
            val trueStatement = if (less) {
                if (strict) 0.0 < b else 0.0 <= b
            } else {
                if (strict) 0.0 > b else 0.0 >= b
            }
            return if (trueStatement) "Pernyataan selalu benar; semua bilangan real merupakan penyelesaian."
            else "Pernyataan selalu salah; tidak ada penyelesaian."
        }

        val boundary = b / a
        if (!boundary.isFinite()) return null
        val flip = a < 0.0
        val resultOperator = when {
            less && !flip -> if (strict) "<" else "≤"
            less && flip -> if (strict) ">" else "≥"
            !less && !flip -> if (strict) ">" else "≥"
            else -> if (strict) "<" else "≤"
        }
        val explanation = if (flip) {
            "Koefisien x negatif (" + format(a) + "), jadi arah tanda dibalik saat kedua ruas dibagi bilangan negatif."
        } else {
            "Kedua ruas dibagi koefisien x (" + format(a) + "), sehingga arah tanda tetap."
        }
        return buildString {
            append("Kita selesaikan pertidaksamaan secara bertahap.\n")
            append("Pertidaksamaan: " + text + "\n")
            append("Langkah 1: kumpulkan suku x di satu ruas dan konstanta di ruas lainnya.\n")
            append(format(a) + "x = " + format(b) + "\n")
            append("Langkah 2: " + explanation + "\n")
            append("Batas penyelesaian: x " + resultOperator + " " + format(boundary) + ".\n")
            append("Jawaban: himpunan penyelesaian adalah x " + resultOperator + " " + format(boundary) + ".")
        }
    }

    private fun parseLinear(source: String): Pair<Double, Double>? {
        if (source.isBlank()) return null
        var i = 0
        var a = 0.0
        var b = 0.0
        var terms = 0
        while (i < source.length) {
            var sign = 1.0
            if (source[i] == '+' || source[i] == '-') {
                if (source[i] == '-') sign = -1.0
                i++
            } else if (terms > 0) return null
            val start = i
            while (i < source.length && (source[i].isDigit() || source[i] == '.')) i++
            val numberText = source.substring(start, i)
            val number = if (numberText.isEmpty()) 1.0 else numberText.toDoubleOrNull() ?: return null
            if (!number.isFinite()) return null
            if (i < source.length && source[i] == 'x') {
                a += sign * number
                i++
            } else {
                if (numberText.isEmpty()) return null
                b += sign * number
            }
            terms++
        }
        if (terms == 0 || !a.isFinite() || !b.isFinite()) return null
        return a to b
    }

    private fun format(value: Double): String =
        DecimalFormat("#,##0.########", DecimalFormatSymbols(Locale("id", "ID"))).format(value)
}
