package com.harmanibike.voiceo3

import java.math.BigInteger

/** Operasi pecahan eksak menggunakan bilangan bulat besar agar tidak kehilangan presisi. */
internal class FractionArithmeticEngine {
    private data class Fraction(val numerator: BigInteger, val denominator: BigInteger) {
        fun normalized(): Fraction {
            val sign = if (denominator.signum() < 0) BigInteger.valueOf(-1) else BigInteger.ONE
            val n = numerator * sign
            val d = denominator.abs()
            val gcd = n.abs().gcd(d)
            return Fraction(n / gcd, d / gcd)
        }
    }

    fun solve(rawText: String): String? {
        val text = rawText.lowercase().trim().removeSuffix("?").trim()
            .replace(" ditambah ", " + ")
            .replace(" tambah ", " + ")
            .replace(" dikurangi ", " - ")
            .replace(" kurang ", " - ")
            .replace(" dikali ", " * ")
            .replace(" kali ", " * ")
            .replace(" dikalikan ", " * ")
            .replace(" dibagi ", " / ")
            .replace(" bagi ", " / ")
            .replace(" ÷ ", " / ")
            .replace(" × ", " * ")
        val match = Regex("^(-?[0-9]+)\\s*/\\s*([0-9]+)\\s*([+*/-])\\s*(-?[0-9]+)\\s*/\\s*([0-9]+)$").matchEntire(text)
            ?: return null
        val a = match.groupValues[1].toBigInteger()
        val b = match.groupValues[2].toBigInteger()
        val c = match.groupValues[4].toBigInteger()
        val d = match.groupValues[5].toBigInteger()
        if (b == BigInteger.ZERO || d == BigInteger.ZERO) {
            return "Penyebut pecahan tidak boleh nol."
        }
        val first = Fraction(a, b).normalized()
        val second = Fraction(c, d).normalized()
        val operator = match.groupValues[3]
        val result = when (operator) {
            "+" -> Fraction(
                first.numerator * second.denominator + second.numerator * first.denominator,
                first.denominator * second.denominator
            )
            "-" -> Fraction(
                first.numerator * second.denominator - second.numerator * first.denominator,
                first.denominator * second.denominator
            )
            "*" -> Fraction(first.numerator * second.numerator, first.denominator * second.denominator)
            "/" -> {
                if (second.numerator == BigInteger.ZERO) return "Tidak bisa membagi dengan pecahan bernilai nol."
                Fraction(first.numerator * second.denominator, first.denominator * second.numerator)
            }
            else -> return null
        }.normalized()
        val symbol = when (operator) {
            "+" -> "penjumlahan"
            "-" -> "pengurangan"
            "*" -> "perkalian"
            "/" -> "pembagian"
            else -> "operasi"
        }
        val step = when (operator) {
            "+" -> "Samakan penyebut, lalu jumlahkan pembilang."
            "-" -> "Samakan penyebut, lalu kurangkan pembilang."
            "*" -> "Kalikan pembilang dengan pembilang dan penyebut dengan penyebut."
            "/" -> "Balik pecahan kedua, lalu kalikan."
            else -> ""
        }
        return buildString {
            append("Ini adalah $symbol pecahan.\\n")
            append("$step\\n")
            if (operator == "+" || operator == "-") {
                val common = first.denominator * second.denominator
                append("Perhitungan: ($a × $d) $operator ($c × $b) / ($b × $d).\\n")
                append("= ${result.numerator}/${result.denominator}.\\n")
            } else if (operator == "*") {
                append("Perhitungan: ($a × $c) / ($b × $d).\\n")
                append("= ${result.numerator}/${result.denominator}.\\n")
            } else {
                append("Perhitungan: ($a × $d) / ($b × $c).\\n")
                append("= ${result.numerator}/${result.denominator}.\\n")
            }
            append("Hasil paling sederhana: ${display(result)}.")
        }
    }

    private fun display(value: Fraction): String {
        if (value.denominator == BigInteger.ONE) return value.numerator.toString()
        val glyph = when ("${value.numerator}/${value.denominator}") {
            "1/2" -> "½"; "1/3" -> "⅓"; "2/3" -> "⅔"
            "1/4" -> "¼"; "3/4" -> "¾"; "1/5" -> "⅕"
            "2/5" -> "⅖"; "3/5" -> "⅗"; "4/5" -> "⅘"
            "1/6" -> "⅙"; "5/6" -> "⅚"; "1/8" -> "⅛"
            "3/8" -> "⅜"; "5/8" -> "⅝"; "7/8" -> "⅞"
            "-1/2" -> "-½"; "-1/3" -> "-⅓"; "-1/4" -> "-¼"
            "-3/4" -> "-¾"
            else -> "${value.numerator}/${value.denominator}"
        }
        return "$glyph (${value.numerator}/${value.denominator})"
    }
}
