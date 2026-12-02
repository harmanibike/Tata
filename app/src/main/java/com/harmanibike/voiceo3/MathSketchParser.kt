package com.harmanibike.voiceo3

import kotlin.math.abs

/** Parser sketsa lokal untuk fungsi polinomial sederhana dan bangun datar. */
internal object MathSketchParser {
    enum class Kind { FUNCTION, TRIANGLE, CIRCLE, OVAL, SQUARE, RECTANGLE, PARALLELOGRAM, TRAPEZOID, RHOMBUS, POLYGON }
    data class Spec(val kind: Kind, val a: Double = 0.0, val b: Double = 0.0, val c: Double = 0.0, val expression: String = "")

    fun parseRequest(text: String): Spec? {
        val normalized = text.lowercase()
            .replace('²', '2').replace('³', '3')
            .replace(',', '.')
        // Pertanyaan rumus/perhitungan tidak boleh dialihkan menjadi perintah sketsa.
        if (listOf("rumus", "formula", "luas", "keliling", "volume", "hitung").any { normalized.contains(it) }) {
            return null
        }

        val visualIntent = listOf(
            "gambar", "gambarkan", "buat gambar", "buatkan gambar",
            "sketsa", "grafik", "plot", "visualisasikan", "tampilkan bentuk"
        ).any { normalized.contains(it) }
        if (!visualIntent) return null

        // Bentuk dengan nama gabungan harus diperiksa sebelum nama yang lebih umum.
        // "Persegi panjang" tidak boleh keliru dikenali sebagai persegi.
        if (listOf("oval", "elips", "ellipse").any { normalized.contains(it) }) return Spec(Kind.OVAL)
        val polygonRequest = Regex("""(?:segi\s*banyak|poligon|polygon)\s*\(?\s*(\d{1,2})?""").find(normalized)
        if (polygonRequest != null) {
            val sides = polygonRequest.groupValues[1].toIntOrNull() ?: 5
            if (sides in 3..32) return Spec(Kind.POLYGON, a = sides.toDouble())
        }
        val namedPolygons = listOf(
            "segitiga" to 3, "segi tiga" to 3, "triangle" to 3,
            "segi lima" to 5, "pentagon" to 5,
            "segi enam" to 6, "hexagon" to 6,
            "segi tujuh" to 7, "heptagon" to 7,
            "segi delapan" to 8, "oktagon" to 8, "octagon" to 8,
            "segi sembilan" to 9, "nonagon" to 9,
            "segi sepuluh" to 10, "decagon" to 10
        )
        namedPolygons.firstOrNull { normalized.contains(it.first) }?.let {
            if (it.second == 3) return Spec(Kind.TRIANGLE)
            return Spec(Kind.POLYGON, a = it.second.toDouble())
        }
        if (listOf("persegi panjang", "rectangle", "rectangular").any { normalized.contains(it) }) return Spec(Kind.RECTANGLE)
        if (listOf("jajar genjang", "jajargenjang", "parallelogram").any { normalized.contains(it) }) return Spec(Kind.PARALLELOGRAM)
        if (listOf("trapesium", "trapezoid", "trapezium").any { normalized.contains(it) }) return Spec(Kind.TRAPEZOID)
        if (listOf("belah ketupat", "rhombus").any { normalized.contains(it) }) return Spec(Kind.RHOMBUS)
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
