package com.harmanibike.voiceo3

import kotlin.math.abs

/** Parser sketsa lokal untuk fungsi polinomial sederhana dan bangun datar. */
internal object MathSketchParser {
    enum class Kind { FUNCTION, TRIANGLE, CIRCLE, SQUARE }
    data class Spec(val kind: Kind, val a: Double = 0.0, val b: Double = 0.0, val c: Double = 0.0, val expression: String = "")

    fun parseRequest(text: String): Spec? {
        val normalized = text.lowercase()
            .replace('²', '2').replace('³', '3')
            .replace(',', '.')
        if (listOf("segitiga", "gambar segitiga", "sketsa segitiga").any { normalized.contains(it) }) return Spec(Kind.TRIANGLE)
        if (listOf("lingkaran", "gambar lingkaran", "sketsa lingkaran").any { normalized.contains(it) }) return Spec(Kind.CIRCLE)
        if (listOf("persegi", "gambar persegi", "sketsa persegi").any { normalized.contains(it) }) return Spec(Kind.SQUARE)

        if (!listOf("gambar", "grafik", "sketsa", "plot").any { normalized.contains(it) }) return null
        val match = Regex("""(?:y\s*=\s*)?([+-]?\s*\d*\.?\d*\s*\*?\s*x\s*\^?\s*2?\s*(?:[+-]\s*\d*\.?\d*\s*\*?\s*x)?\s*(?:[+-]\s*\d*\.?\d*)?)""")
            .find(normalized) ?: return null
        val expr = match.value.replace(" ", "").removePrefix("y=").replace("*", "")
        val quadratic = Regex("""([+-]?\d*\.?\d*)x\^?2""").find(expr)
        val a = quadratic?.groupValues?.get(1)?.let(::coefficient) ?: 0.0
        val remainder = if (quadratic != null) expr.removeRange(quadratic.range) else expr
        val linear = Regex("""([+-]?\d*\.?\d*)x""").find(remainder)
        val b = linear?.groupValues?.get(1)?.let(::coefficient) ?: 0.0
        val constantText = remainder.replace(linear?.value ?: "", "")
        val c = constantText.toDoubleOrNull() ?: 0.0
        if (abs(a) < 1e-9 && abs(b) < 1e-9 && abs(c) < 1e-9) return null
        return Spec(Kind.FUNCTION, a, b, c, "y = $expr")
    }

    private fun coefficient(value: String): Double = when (value) {
        "", "+" -> 1.0
        "-" -> -1.0
        else -> value.toDoubleOrNull() ?: 0.0
    }
}
