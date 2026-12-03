package com.harmanibike.voiceo3

import java.math.BigDecimal
import java.math.MathContext
import java.util.Locale

/** Turunan dan integral tak tentu untuk polinomial satu variabel, tanpa API. */
internal class CalculusEngine {
    private data class Term(val coefficient: BigDecimal, val power: Int)

    fun solve(rawText: String): String? {
        val text = rawText.lowercase(Locale("id", "ID")).trim()
        val derivative = text.startsWith("turunan") || text.startsWith("diferensial")
        val integral = text.startsWith("integral") || text.startsWith("integralkan")
        if (!derivative && !integral) return null

        val expression = text
            .replace(Regex("^(turunan|diferensial)(\\s+dari)?\\s*"), "")
            .replace(Regex("^(integral|integralkan)(\\s+dari)?\\s*"), "")
            .replace(Regex("\\s+"), "")
            .replace("−", "-")
            .replace(",", ".")
            .removeSuffix("dx")
            .removeSuffix("=")
        if (expression.isBlank() || expression.length > 100) return null

        val pattern = Regex("""[+-]?(?:(?:\d+(?:\.\d+)?)\*?)?x(?:\^\d+)?|[+-]?\d+(?:\.\d+)?""")
        val matches = pattern.findAll(expression).toList()
        if (matches.isEmpty() || matches.joinToString("") { it.value } != expression) return null

        val terms = matches.map { match ->
            val token = match.value
            if (token.contains('x')) {
                val xIndex = token.indexOf('x')
                val coefficientText = token.substring(0, xIndex).removeSuffix("*")
                val coefficient = when (coefficientText) {
                    "", "+" -> BigDecimal.ONE
                    "-" -> BigDecimal.ONE.negate()
                    else -> coefficientText.toBigDecimal()
                }
                val power = token.substringAfter("^", "1").toInt()
                require(power in 0..20)
                Term(coefficient, power)
            } else {
                Term(token.toBigDecimal(), 0)
            }
        }

        val resultTerms = if (derivative) {
            terms.filter { it.power > 0 }.map {
                Term(it.coefficient.multiply(BigDecimal(it.power)), it.power - 1)
            }
        } else {
            terms.map {
                val newPower = it.power + 1
                Term(it.coefficient.divide(BigDecimal(newPower), MathContext.DECIMAL128), newPower)
            }
        }

        val rendered = render(resultTerms)
        val operation = if (derivative) "Turunan" else "Integral tak tentu"
        val formula = if (derivative) "d/dx" else "∫"
        val answer = if (derivative) rendered else "$rendered + C"
        return "$operation dari f(x) = $expression.\n$operation: $formula ($expression) = $answer."
    }

    private fun render(terms: List<Term>): String {
        if (terms.isEmpty()) return "0"
        val grouped = terms.groupBy { it.power }
            .map { (power, samePower) ->
                Term(samePower.fold(BigDecimal.ZERO) { sum, item -> sum.add(item.coefficient) }, power)
            }
            .filter { it.coefficient.compareTo(BigDecimal.ZERO) != 0 }
            .sortedByDescending { it.power }
        if (grouped.isEmpty()) return "0"
        return grouped.mapIndexed { index, item ->
            val negative = item.coefficient.signum() < 0
            val absolute = item.coefficient.abs().stripTrailingZeros().toPlainString()
            val coefficient = if (item.power > 0 && item.coefficient.abs().compareTo(BigDecimal.ONE) == 0) "" else absolute
            val variable = when (item.power) {
                0 -> ""
                1 -> "x"
                else -> "x^${item.power}"
            }
            val body = "$coefficient$variable"
            when {
                index == 0 && negative -> "-$body"
                index == 0 -> body
                negative -> " - $body"
                else -> " + $body"
            }
        }.joinToString("")
    }
}
