package com.harmanibike.voiceo3

import java.text.DecimalFormat
import java.text.DecimalFormatSymbols
import java.util.Locale
import kotlin.math.abs
import kotlin.math.sqrt

/** Penalaran matematika dasar lokal: pecahan dari keseluruhan dan akar kuadrat. */
internal class BasicMathUnderstandingEngine {
    private val locale = Locale("id", "ID")

    fun solve(rawText: String): String? {
        val text = rawText.lowercase(locale).trim().replace(',', '.').removeSuffix("?").trim()
        fractionOfWhole(text)?.let { return it }
        squareRoot(text)?.let { return it }
        return null
    }

    private fun fractionOfWhole(text: String): String? {
        val words = mapOf("setengah" to 2, "sepertiga" to 3, "seperempat" to 4,
            "seperlima" to 5, "seperenam" to 6, "sepertujuh" to 7,
            "seperdelapan" to 8, "sepersembilan" to 9, "sepersepuluh" to 10)
        val wordPattern = words.keys.joinToString("|") { Regex.escape(it) }
        val wordMatch = Regex("^(?:berapa\\s+)?($wordPattern)\\s+dari\\s+([0-9]+(?:\\.[0-9]+)?)$").matchEntire(text)
        val numericMatch = Regex("^(?:berapa\\s+)?([0-9]+)\\s*/\\s*([0-9]+)\\s+dari\\s+([0-9]+(?:\\.[0-9]+)?)$").matchEntire(text)
        val numerator: Double
        val denominator: Double
        val whole: Double
        if (wordMatch != null) {
            numerator = 1.0
            denominator = words[wordMatch.groupValues[1]]!!.toDouble()
            whole = wordMatch.groupValues[2].toDouble()
        } else if (numericMatch != null) {
            numerator = numericMatch.groupValues[1].toDouble()
            denominator = numericMatch.groupValues[2].toDouble()
            whole = numericMatch.groupValues[3].toDouble()
        } else return null

        if (denominator == 0.0 || numerator <= 0.0 || numerator > denominator || whole < 0.0) {
            return "Pecahan harus lebih dari 0 dan tidak lebih dari 1, penyebut tidak boleh nol, serta jumlah keseluruhan tidak boleh negatif."
        }
        val onePart = whole / denominator
        val result = onePart * numerator
        if (!result.isFinite()) return null
        return buildString {
            append("Kita mencari bagian dari suatu keseluruhan.\n")
            append("Pecahan: ${format(numerator)} / ${format(denominator)} dari ${format(whole)}.\n")
            append("Langkah 1: bagi keseluruhan dengan penyebut: ${format(whole)} ÷ ${format(denominator)} = ${format(onePart)}.\n")
            if (numerator != 1.0) append("Langkah 2: kalikan hasilnya dengan pembilang: ${format(onePart)} × ${format(numerator)} = ${format(result)}.\n")
            append("Pemeriksaan: ${format(result)} × ${format(denominator)} ÷ ${format(numerator)} = ${format(whole)}.\n")
            append("Jawaban: ${format(result)}.")
        }
    }

    private fun squareRoot(text: String): String? {
        val match = Regex("^(?:berapa\\s+)?(?:akar(?:\\s+kuadrat)?(?:\\s+dari)?|akar\\s+pangkat\\s+dua(?:\\s+dari)?)\\s*(-?[0-9]+(?:\\.[0-9]+)?)$").matchEntire(text) ?: return null
        val number = match.groupValues[1].toDoubleOrNull() ?: return null
        if (number < 0.0) return "Akar kuadrat bilangan negatif tidak menghasilkan bilangan real."
        val result = sqrt(number)
        if (!result.isFinite()) return null
        val squared = result * result
        val exact = abs(squared - number) <= maxOf(1e-10, abs(number) * 1e-10)
        return buildString {
            append("Akar kuadrat adalah bilangan yang jika dikalikan dengan dirinya sendiri menghasilkan bilangan semula.\n")
            append("√${format(number)} = ${format(result)}.\n")
            append("Pemeriksaan: ${format(result)} × ${format(result)} = ${format(squared)}")
            if (!exact) append(" (nilai pendekatan)")
            append(".\nJawaban: ${format(result)}")
            if (!exact) append(" (nilai akar pendekatan)")
            append(".")
        }
    }

    private fun format(value: Double): String =
        DecimalFormat("#,##0.########", DecimalFormatSymbols(locale)).format(value)
}
