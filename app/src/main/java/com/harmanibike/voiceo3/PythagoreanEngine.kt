package com.harmanibike.voiceo3

import java.text.DecimalFormat
import java.text.DecimalFormatSymbols
import java.util.Locale
import kotlin.math.sqrt

/** Penyelesaian Teorema Pythagoras untuk segitiga siku-siku. */
internal class PythagoreanEngine {
    private val locale = Locale("id", "ID")
    private val number = Regex("""(?<![\p{L}\d])[0-9]+(?:[,.][0-9]+)?""")

    fun solve(rawText: String): String? {
        val text = rawText.lowercase(locale)
        val asksFormula = listOf("rumus", "apa itu", "jelaskan", "pengertian").any(text::contains)
        val mentionsTopic = text.contains("pythagoras") || text.contains("pitagoras") ||
            text.contains("sisi miring") || text.contains("hipotenusa") ||
            text.contains("segitiga siku")
        if (!mentionsTopic) return null

        val matches = number.findAll(text).toList()
        if (matches.isEmpty()) {
            if (!asksFormula) return null
            return "Teorema Pythagoras\nBerlaku untuk segitiga siku-siku. Kuadrat sisi miring sama dengan jumlah kuadrat kedua sisi siku-sikunya.\nRumus: c² = a² + b²\nUntuk mencari sisi siku-siku: a = √(c² − b²)."
        }
        if (matches.size != 2) return null
        val values = matches.map { it.value.replace(',', '.').toDoubleOrNull() ?: return null }
        if (values.any { !it.isFinite() || it <= 0.0 }) return null

        val units = Regex("""[0-9]+(?:[,.][0-9]+)?\s*(mm|cm|m|km)\b""")
            .findAll(text).map { it.groupValues[1] }.toList()
        if (units.isNotEmpty() && (units.size != 2 || units.distinct().size != 1)) return null
        val unit = units.firstOrNull() ?: "satuan"
        val asksHypotenuse = text.contains("sisi miring") || text.contains("hipotenusa")
        val hypotenuseValue = labeledValue(text, "sisi miring|hipotenusa")
        val legValue = labeledValue(text, "sisi siku[- ]siku|alas|tinggi|kaki")
        val result: Double
        val formula: String
        val substitution: String
        val explanation: String

        if (asksHypotenuse && hypotenuseValue == null) {
            val a = values[0]
            val b = values[1]
            result = sqrt(a * a + b * b)
            formula = "c = √(a² + b²)"
            substitution = "c = √(${format(a)}² + ${format(b)}²) = √(${format(a * a + b * b)})"
            explanation = "Sisi miring adalah sisi terpanjang dan berada di depan sudut siku-siku."
        } else {
            val c = hypotenuseValue ?: return null
            val knownLeg = legValue ?: return null
            if (c <= knownLeg) return null
            result = sqrt(c * c - knownLeg * knownLeg)
            formula = "a = √(c² − b²)"
            substitution = "a = √(${format(c)}² − ${format(knownLeg)}²) = √(${format(c * c - knownLeg * knownLeg)})"
            explanation = "Sisi yang dicari adalah sisi siku-siku; kuadrat sisi miring dikurangi kuadrat sisi yang diketahui."
        }
        if (!result.isFinite() || result <= 0.0) return null
        return buildString {
            append("Teorema Pythagoras\n")
            append("Diketahui: dua sisi = ${format(values[0])} dan ${format(values[1])} $unit.\n")
            append("Rumus: $formula\n")
            append("Substitusi: $substitution\n")
            append("Perhitungan: ${format(result)}\n")
            append("Penjelasan: $explanation\n")
            append("Jawaban: ${format(result)} $unit.")
        }
    }

    private fun labeledValue(text: String, labels: String): Double? {
        val match = Regex("""(?:$labels)\s*(?:adalah|=|sebesar)?\s*([0-9]+(?:[,.][0-9]+)?)""")
            .find(text) ?: return null
        return match.groupValues[1].replace(',', '.').toDoubleOrNull()
    }

    private fun format(value: Double): String =
        DecimalFormat("#,##0.########", DecimalFormatSymbols(locale)).format(value)
}
