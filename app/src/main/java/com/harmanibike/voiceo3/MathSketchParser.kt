package com.harmanibike.voiceo3

import kotlin.math.abs

/** Parser sketsa lokal untuk fungsi polinomial sederhana dan bangun datar. */
internal object MathSketchParser {
    enum class Kind { FUNCTION, TRIANGLE, CIRCLE, SQUARE, RECTANGLE, PARALLELOGRAM, TRAPEZOID, RHOMBUS }
    data class Spec(val kind: Kind, val a: Double = 0.0, val b: Double = 0.0, val c: Double = 0.0, val expression: String = "")

    fun parseRequest(text: String): Spec? {
        val normalized = text.lowercase()
            .replace('²', '2').replace('³', '3')
            .replace(',', '.')
        // Bentuk dengan nama gabungan harus diperiksa sebelum nama yang lebih umum.
        // "Persegi panjang" tidak boleh keliru dikenali sebagai persegi.
        if (listOf("persegi panjang", "rectangle", "rectangular").any { normalized.contains(it) }) return Spec(Kind.RECTANGLE)
        if (listOf("jajar genjang", "jajargenjang", "parallelogram").any { normalized.contains(it) }) return Spec(Kind.PARALLELOGRAM)
        if (listOf("trapesium", "trapezoid", "trapezium").any { normalized.contains(it) }) return Spec(Kind.TRAPEZOID)
        if (listOf("belah ketupat", "rhombus").any { normalized.contains(it) }) return Spec(Kind.RHOMBUS)
        if (listOf("segitiga", "triangle").any { normalized.contains(it) }) return Spec(Kind.TRIANGLE)
        if (listOf("lingkaran", "circle").any { normalized.contains(it) }) return Spec(Kind.CIRCLE)
        if (listOf("persegi", "bujur sangkar", "square").any { normalized.contains(it) }) return Spec(Kind.SQUARE)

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
