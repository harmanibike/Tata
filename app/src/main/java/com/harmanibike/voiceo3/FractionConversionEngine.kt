package com.harmanibike.voiceo3

import java.math.BigDecimal
import java.math.BigInteger
import java.math.RoundingMode
import java.util.Locale

/** Konversi pecahan/desimal lokal dengan representasi rasional eksak. */
internal class FractionConversionEngine {
    private data class Fraction(val numerator: BigInteger, val denominator: BigInteger) {
        fun reduced(): Fraction {
            require(denominator != BigInteger.ZERO) { "Penyebut tidak boleh nol." }
            val sign = if (denominator.signum() < 0) BigInteger.valueOf(-1) else BigInteger.ONE
            val n = numerator * sign
            val d = denominator.abs()
            val gcd = n.abs().gcd(d)
            return Fraction(n / gcd, d / gcd)
        }

        fun mixed(): String {
            val f = reduced()
            val whole = f.numerator.abs() / f.denominator
            val remainder = f.numerator.abs() % f.denominator
            val sign = if (f.numerator.signum() < 0) "-" else ""
            return when {
                remainder == BigInteger.ZERO -> "$sign$whole"
                whole == BigInteger.ZERO -> "$sign${remainder}/${f.denominator}"
                else -> "$sign$whole ${remainder}/${f.denominator}"
            }
        }
    }

    fun solve(rawText: String): String? {
        val text = rawText.lowercase(Locale("id", "ID")).trim()
            .removeSuffix("?").trim()
        val target = when {
            text.contains("desimal") -> "desimal"
            text.contains("pecahan") -> "pecahan"
            else -> return null
        }
        val numberPattern = "(-?\\\\d+\\\\s+\\\\d+\\\\s*/\\\\s*\\\\d+|-?\\\\d+\\\\s*/\\\\s*\\\\d+|-?\\\\d+(?:[,.]\\\\d+)?)"
        val number = Regex(numberPattern).find(text)?.value?.trim() ?: return null
        val fraction = parse(number) ?: return null

        return when (target) {
            "desimal" -> {
                val decimal = BigDecimal(fraction.numerator).divide(
                    BigDecimal(fraction.denominator), 8, RoundingMode.HALF_UP
                ).stripTrailingZeros()
                val exact = hasTerminatingDecimal(fraction.denominator)
                val rendered = decimal.toPlainString().replace('.', ',')
                buildString {
                    append("Konversi pecahan ke desimal.\\n")
                    append("Pecahan: ${fraction.numerator}/${fraction.denominator}.\\n")
                    append("Pembilang dibagi penyebut: ${fraction.numerator} ÷ ${fraction.denominator} = $rendered")
                    if (!exact) append(" (dibulatkan sampai 8 angka di belakang koma)")
                    append(".\\nJawaban: $rendered")
                    if (!exact) append(" (nilai pendekatan)")
                    append(".")
                }
            }
            else -> {
                val f = fraction.reduced()
                val mixed = f.mixed()
                buildString {
                    append("Konversi ke bentuk pecahan.\\n")
                    append("Nilai pecahan yang sudah disederhanakan: ${f.numerator}/${f.denominator}.\\n")
                    if (f.denominator != BigInteger.ONE && f.numerator.abs() >= f.denominator) {
                        append("Bentuk pecahan campuran: $mixed.\\n")
                    }
                    append("Jawaban: ${f.numerator}/${f.denominator}")
                    if (f.denominator != BigInteger.ONE) append(" ($mixed)")
                    append(".")
                }
            }
        }
    }

    private fun parse(raw: String): Fraction? {
        val mixed = Regex("^(-?)\\\\s*(\\\\d+)\\\\s+(\\\\d+)\\\\s*/\\\\s*(\\\\d+)$").matchEntire(raw)
        if (mixed != null) {
            val whole = mixed.groupValues[2].toBigInteger()
            val numerator = mixed.groupValues[3].toBigInteger()
            val denominator = mixed.groupValues[4].toBigInteger()
            if (denominator == BigInteger.ZERO || numerator >= denominator) return null
            val sign = if (mixed.groupValues[1] == "-") BigInteger.valueOf(-1) else BigInteger.ONE
            return Fraction((whole * denominator + numerator) * sign, denominator).reduced()
        }
        val simple = Regex("^(-?\\\\d+)\\\\s*/\\\\s*(\\\\d+)$").matchEntire(raw)
        if (simple != null) {
            val denominator = simple.groupValues[2].toBigInteger()
            if (denominator == BigInteger.ZERO) return null
            return Fraction(simple.groupValues[1].toBigInteger(), denominator).reduced()
        }
        val decimal = raw.replace(',', '.').toBigDecimalOrNull() ?: return null
        val scale = decimal.scale().coerceAtLeast(0)
        val denominator = BigInteger.TEN.pow(scale)
        return Fraction(decimal.unscaledValue(), denominator).reduced()
    }

    private fun hasTerminatingDecimal(input: BigInteger): Boolean {
        var denominator = input.abs()
        while (denominator.mod(BigInteger.TWO) == BigInteger.ZERO) denominator /= BigInteger.TWO
        while (denominator.mod(BigInteger.valueOf(5)) == BigInteger.ZERO) denominator /= BigInteger.valueOf(5)
        return denominator == BigInteger.ONE
    }
}
