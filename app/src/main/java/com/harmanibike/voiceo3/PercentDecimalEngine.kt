package com.harmanibike.voiceo3

import java.text.DecimalFormat
import java.text.DecimalFormatSymbols
import java.util.Locale

/** Persentase dan konversi desimal sederhana, seluruhnya dihitung lokal. */
internal class PercentDecimalEngine {
    private val locale = Locale("id", "ID")

    fun solve(rawText: String): String? {
        val text = rawText.lowercase(locale).trim().removeSuffix("?").trim()
        percentageOf(text)?.let { return it }
        whatPercent(text)?.let { return it }
        decimalToPercent(text)?.let { return it }
        percentToDecimal(text)?.let { return it }
        return null
    }

    private fun percentageOf(text: String): String? {
        val match = Regex("^(?:berapa\\s+)?(-?[0-9]+(?:[.,][0-9]+)?)\\s*%\\s+dari\\s+(-?[0-9]+(?:[.,][0-9]+)?)$").matchEntire(text) ?: return null
        val percent = number(match.groupValues[1]) ?: return null
        val whole = number(match.groupValues[2]) ?: return null
        val ratio = percent / 100.0
        val result = ratio * whole
        if (!result.isFinite()) return null
        return buildString {
            append("Untuk mencari persentase dari suatu jumlah, ubah persen menjadi desimal lalu kalikan.\\n")
            append("Langkah 1: ${format(percent)}% ÷ 100 = ${format(ratio)}.\\n")
            append("Langkah 2: ${format(ratio)} × ${format(whole)} = ${format(result)}.\\n")
            append("Jawaban: ${format(result)}.")
        }
    }

    private fun whatPercent(text: String): String? {
        val match = Regex("^(?:berapa\\s+persen\\s+)?(-?[0-9]+(?:[.,][0-9]+)?)\\s+(?:adalah\\s+)?dari\\s+(-?[0-9]+(?:[.,][0-9]+)?)$").matchEntire(text) ?: return null
        val part = number(match.groupValues[1]) ?: return null
        val whole = number(match.groupValues[2]) ?: return null
        if (whole == 0.0) return "Tidak bisa menghitung persentase karena nilai keseluruhan adalah nol."
        val result = part / whole * 100.0
        if (!result.isFinite()) return null
        return "Persentase = (bagian ÷ keseluruhan) × 100%\\n= (${format(part)} ÷ ${format(whole)}) × 100%\\n= ${format(result)}%.\\nJawaban: ${format(result)}%."
    }

    private fun decimalToPercent(text: String): String? {
        val match = Regex("^(?:ubah\\s+)?(-?[0-9]+(?:[.,][0-9]+)?)\\s+(?:menjadi|ke)\\s+persen(?:tase)?$").matchEntire(text)
            ?: Regex("^(?:ubah\\s+)?desimal\\s+(-?[0-9]+(?:[.,][0-9]+)?)\\s+menjadi\\s+persen(?:tase)?$").matchEntire(text)
            ?: return null
        val value = number(match.groupValues[1]) ?: return null
        val result = value * 100.0
        if (!result.isFinite()) return null
        return "Untuk mengubah desimal menjadi persen, kalikan dengan 100.\\n${format(value)} × 100% = ${format(result)}%.\\nJawaban: ${format(result)}%."
    }

    private fun percentToDecimal(text: String): String? {
        val match = Regex("^(?:ubah\\s+)?(-?[0-9]+(?:[.,][0-9]+)?)\\s*%\\s+(?:menjadi|ke)\\s+desimal$").matchEntire(text) ?: return null
        val value = number(match.groupValues[1]) ?: return null
        val result = value / 100.0
        if (!result.isFinite()) return null
        return "Untuk mengubah persen menjadi desimal, bagi dengan 100.\\n${format(value)}% ÷ 100 = ${format(result)}.\\nJawaban: ${format(result)}."
    }

    private fun number(value: String): Double? =
        value.replace(',', '.').toDoubleOrNull()?.takeIf { it.isFinite() }

    private fun format(value: Double): String =
        DecimalFormat("#,##0.########", DecimalFormatSymbols(locale)).format(value)
}
