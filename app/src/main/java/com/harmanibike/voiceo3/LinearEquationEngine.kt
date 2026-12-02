package com.harmanibike.voiceo3

import java.text.DecimalFormat
import java.text.DecimalFormatSymbols
import java.util.Locale

/** Penyelesai persamaan linear satu variabel, termasuk tanda kurung dan pecahan sederhana. */
internal class LinearEquationEngine {
    fun solve(rawText: String): String? {
        val text = rawText.lowercase(Locale("id", "ID"))
            .replace('−', '-')
            .replace(',', '.')
            .substringAfterLast("selesaikan", rawText.lowercase(Locale("id", "ID")))
            .replace(" ", "")
            .removeSuffix("?")
        if (text.count { it == '=' } != 1 || !text.contains('x')) return null
        val sides = text.split('=')
        if (sides.size != 2 || sides.any { it.isBlank() }) return null

        val left = runCatching { Parser(sides[0]).parse() }.getOrNull() ?: return null
        val right = runCatching { Parser(sides[1]).parse() }.getOrNull() ?: return null
        if (left.variableCount + right.variableCount == 0) return null

        val coefficient = left.coefficient - right.coefficient
        val constant = right.constant - left.constant
        if (coefficient == 0.0) {
            return if (constant == 0.0) {
                "Persamaan ini memiliki banyak solusi karena kedua ruas selalu sama."
            } else {
                "Persamaan ini tidak memiliki solusi karena kedua ruas tidak mungkin sama."
            }
        }
        val answer = constant / coefficient
        if (!answer.isFinite()) return null
        val leftCheck = left.coefficient * answer + left.constant
        val rightCheck = right.coefficient * answer + right.constant
        return buildString {
            append("Kita selesaikan persamaan dengan menjaga kedua ruas tetap seimbang.\n")
            append("Persamaan: $text\n")
            append("Langkah 1: sederhanakan tanda kurung dan pecahan pada kedua ruas.\n")
            append("Langkah 2: kumpulkan suku yang memuat x di satu ruas dan konstanta di ruas lainnya.\n")
            append("${format(coefficient)}x = ${format(constant)}\n")
            append("Langkah 3: bagi kedua ruas dengan ${format(coefficient)}.\n")
            append("x = ${format(constant)} ÷ ${format(coefficient)} = ${format(answer)}\n")
            append("Pemeriksaan: ruas kiri = ${format(leftCheck)}, ruas kanan = ${format(rightCheck)}.\n")
            append("Jawaban: x = ${format(answer)}.")
        }
    }

    private data class LinearForm(
        val coefficient: Double,
        val constant: Double,
        val variableCount: Int = 0
    ) {
        operator fun plus(other: LinearForm) = LinearForm(
            coefficient + other.coefficient, constant + other.constant,
            variableCount + other.variableCount
        )
        operator fun minus(other: LinearForm) = LinearForm(
            coefficient - other.coefficient, constant - other.constant,
            variableCount + other.variableCount
        )
        fun scale(value: Double) = LinearForm(
            coefficient * value, constant * value, variableCount
        )
    }

    private class Parser(private val input: String) {
        private var position = 0

        fun parse(): LinearForm {
            val result = expression()
            require(position == input.length) { "Karakter tidak dikenali" }
            require(result.coefficient.isFinite() && result.constant.isFinite())
            return result
        }

        private fun expression(): LinearForm {
            var value = term()
            while (true) {
                value = when {
                    consume('+') -> value + term()
                    consume('-') -> value - term()
                    else -> return value
                }
            }
        }

        private fun term(): LinearForm {
            var value = unary()
            while (true) {
                skipSpaces()
                when {
                    consume('*') -> value = multiply(value, unary())
                    consume('/') -> {
                        val divisor = unary()
                        require(divisor.coefficient == 0.0) { "Pembagi tidak boleh memuat x" }
                        require(divisor.constant != 0.0) { "Pembagian dengan nol" }
                        value = value.scale(1.0 / divisor.constant)
                    }
                    position < input.length && (input[position] == 'x' || input[position] == '(') ->
                        value = multiply(value, unary())
                    else -> return value
                }
            }
        }

        private fun multiply(a: LinearForm, b: LinearForm): LinearForm {
            require(a.coefficient == 0.0 || b.coefficient == 0.0) {
                "Perkalian dua suku yang memuat x bukan persamaan linear"
            }
            return LinearForm(
                a.coefficient * b.constant + b.coefficient * a.constant,
                a.constant * b.constant,
                a.variableCount + b.variableCount
            )
        }

        private fun unary(): LinearForm = when {
            consume('+') -> unary()
            consume('-') -> unary().scale(-1.0)
            else -> primary()
        }

        private fun primary(): LinearForm {
            skipSpaces()
            if (consume('x')) return LinearForm(1.0, 0.0, 1)
            if (consume('(')) {
                val value = expression()
                require(consume(')')) { "Kurung tidak lengkap" }
                return value
            }
            val start = position
            while (position < input.length &&
                (input[position].isDigit() || input[position] == '.')) position++
            require(position > start) { "Angka tidak ditemukan" }
            val value = input.substring(start, position).toDouble()
            require(value.isFinite())
            return LinearForm(0.0, value)
        }

        private fun consume(char: Char): Boolean {
            if (position < input.length && input[position] == char) {
                position++
                return true
            }
            return false
        }

        private fun skipSpaces() {
            while (position < input.length && input[position].isWhitespace()) position++
        }
    }

    private fun format(value: Double): String =
        DecimalFormat("#,##0.########", DecimalFormatSymbols(Locale("id", "ID"))).format(value)
}
