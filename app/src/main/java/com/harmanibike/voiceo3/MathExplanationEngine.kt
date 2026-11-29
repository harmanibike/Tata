package com.harmanibike.voiceo3

import java.text.DecimalFormat
import java.text.DecimalFormatSymbols
import java.util.Locale

/**
 * Menyusun penjelasan langkah demi langkah untuk ekspresi aritmetika.
 * Mesin ini lokal, deterministik, dan tidak memakai API atau eval.
 */
internal class MathExplanationEngine {
    fun explain(rawText: String): String? {
        val normalizedText = rawText.lowercase(Locale("id", "ID")).trim()
        val requestsExplanation = Regex(
            "^(?:tolong\\s+)?(?:jelaskan|terangkan|uraikan|bagaimana\\s+cara\\s+(?:menyelesaikan|menghitung)|cara\\s+(?:menyelesaikan|menghitung))\\b"
        ).containsMatchIn(normalizedText)
        if (!requestsExplanation) return null

        val rawExpression = normalizedText
            .replace(Regex("^(?:tolong\\s+)?(?:jelaskan|terangkan|uraikan)(?:\\s+(?:cara|langkah|proses)\\s+(?:penyelesaian|perhitungannya?))?\\s*[:：]?\\s*"), "")
            .replace(Regex("^(?:bagaimana\\s+)?cara\\s+(?:menyelesaikan|menghitung)\\s*"), "")
            .trim().removeSuffix("=").trim()
        if (rawExpression.length !in 3..120 || !rawExpression.any { it in "+-*/^×x" }) return null
        if (!rawExpression.matches(Regex("[0-9.,+*/^()\\s×x-]+"))) return null
        // x and × are multiplication signs only between numeric/grouped operands.
        val expression = Regex("(?<=[0-9)])\\s*[x×]\\s*(?=[0-9(])")
            .replace(rawExpression) { "*" }
        if (Regex("[x×]").containsMatchIn(expression)) return null

        return runCatching {
            val rpn = toRpn(expression.replace(',', '.'))
            val values = ArrayDeque<Double>()
            val steps = mutableListOf<String>()
            for (token in rpn) {
                when (token) {
                    "u-" -> values.addLast(-values.removeLast())
                    "u+" -> values.addLast(values.removeLast())
                    "+", "-", "*", "/", "^" -> {
                        require(values.size >= 2)
                        val right = values.removeLast()
                        val left = values.removeLast()
                        if (token == "/") require(right != 0.0) { "Pembagian dengan nol" }
                        val result = when (token) {
                            "+" -> left + right
                            "-" -> left - right
                            "*" -> left * right
                            "/" -> left / right
                            else -> Math.pow(left, right)
                        }
                        require(result.isFinite())
                        steps += "${format(left)} ${symbol(token)} ${format(right)} = ${format(result)}"
                        values.addLast(result)
                    }
                    else -> values.addLast(token.toDouble())
                }
            }
            require(values.size == 1)
            val result = values.single()
            buildString {
                append("Mari kita selesaikan secara bertahap.\n")
                append("Soal: $expression\n")
                append("Aturan: kerjakan tanda kurung terlebih dahulu, kemudian pangkat, perkalian/pembagian, lalu penjumlahan/pengurangan. Operasi dengan tingkat prioritas sama dikerjakan dari kiri ke kanan.\n")
                append("Langkah penyelesaian:\n")
                steps.forEachIndexed { index, step -> append("\${index + 1}. $step\n") }
                val repeated = Regex("^\\s*(\\d+)\\s*[x×*]\\s*(\\d+)\\s*$").matchEntire(rawExpression)
                if (repeated != null) {
                    val multiplicand = repeated.groupValues[1].toIntOrNull()
                    val count = repeated.groupValues[2].toIntOrNull()
                    if (multiplicand != null && count != null && count in 1..20) {
                        append("Makna perkalian: $multiplicand × $count berarti angka $multiplicand dijumlahkan sebanyak $count kali.\n")
                        append("Penjumlahan berulang: ")
                        append(List(count) { multiplicand.toString() }.joinToString(" + "))
                        append(" = \${format(result)}.\n")
                    }
                }
                append("Kesimpulan: hasil akhirnya adalah \${format(result)}.")
            }
        }.getOrNull()
    }

    private fun toRpn(input: String): List<String> {
        val output = mutableListOf<String>()
        val operators = ArrayDeque<String>()
        var i = 0
        var expectOperand = true
        while (i < input.length) {
            val c = input[i]
            if (c.isWhitespace()) { i++; continue }
            if (c.isDigit() || c == '.') {
                val start = i
                while (i < input.length && (input[i].isDigit() || input[i] == '.')) i++
                val number = input.substring(start, i)
                require(number.count { it == '.' } <= 1 && number.toDoubleOrNull() != null)
                output += number
                expectOperand = false
                continue
            }
            when (c) {
                '(' -> { require(expectOperand); operators.addLast("("); i++; expectOperand = true }
                ')' -> {
                    require(!expectOperand)
                    while (operators.isNotEmpty() && operators.last() != "(") output += operators.removeLast()
                    require(operators.isNotEmpty() && operators.removeLast() == "(")
                    i++; expectOperand = false
                }
                '+', '-', '*', '/', '^' -> {
                    val op = if (expectOperand && (c == '+' || c == '-')) "u$c" else c.toString()
                    require(expectOperand || op !in listOf("u+", "u-"))
                    while (operators.isNotEmpty() && operators.last() != "(" && shouldPop(operators.last(), op)) {
                        output += operators.removeLast()
                    }
                    operators.addLast(op)
                    i++; expectOperand = true
                }
                else -> error("Karakter tidak dikenal")
            }
        }
        require(!expectOperand)
        while (operators.isNotEmpty()) {
            val op = operators.removeLast()
            require(op != "(")
            output += op
        }
        return output
    }

    private fun precedence(op: String): Int = when (op) {
        "+", "-" -> 1
        "*", "/" -> 2
        "u+", "u-" -> 3
        "^" -> 4
        else -> 0
    }

    private fun shouldPop(top: String, current: String): Boolean =
        precedence(top) > precedence(current) ||
            (precedence(top) == precedence(current) && current != "^" && current != "u+" && current != "u-")

    private fun symbol(op: String): String = when (op) {
        "*" -> "×"
        "/" -> "÷"
        else -> op
    }

    private fun format(value: Double): String =
        DecimalFormat("#,##0.########", DecimalFormatSymbols(Locale("id", "ID"))).format(value)
}
