package com.harmanibike.voiceo3

import java.math.BigDecimal
import java.math.MathContext

/** Mesin matematika deterministik lokal, tanpa API, model, atau jaringan. */
internal object LocalMathEngine {
    private val mc = MathContext.DECIMAL128
    private val numberFormat = java.text.DecimalFormat("0.##########")

    fun answer(raw: String): String? {
        val normalized = raw.lowercase().trim().replace(Regex("""[?!.,]+$"""), "")
        if (normalized in setOf("rumus", "rumus matematika", "rumus matematika dasar", "daftar rumus matematika")) {
            return """**Rumus matematika**

Tata bisa membantu menampilkan rumus dan menjelaskan cara penggunaannya.

Pilih materi yang dibutuhkan:
- Aritmetika: pecahan, persen, dan operasi hitung
- Aljabar: persamaan dan pertidaksamaan
- Geometri: luas, keliling, dan volume
- Trigonometri: sinus, cosinus, dan tangen
- Statistika dan peluang
- Kalkulus: limit, turunan, dan integral

Contoh pertanyaan: *Rumus luas lingkaran*, *rumus Pythagoras*, atau *rumus volume tabung*."""
        }
        GeometryMeasurementEngine().solve(raw)?.let { return it }
        MathFormulaResponder.answer(raw)?.let { return it }
        solveLinearEquation(raw)?.let { return it }
        return calculateExpression(raw)
    }

    private fun calculateExpression(raw: String): String? {
        var expression = raw.lowercase()
            .replace("×", "*").replace("÷", "/").replace("−", "-").replace(",", ".").trim()
        listOf("berapa hasil dari", "hitunglah", "hitung", "berapa hasil", "hasil dari", "berapa", "calculate")
            .firstOrNull { expression.startsWith(it) }?.let { expression = expression.removePrefix(it).trim() }
        if (expression.isBlank() || expression.any { !(it.isDigit() || it in ".+-*/^()% ") }) return null
        if (!expression.any { it.isDigit() } || !expression.any { it in "+-*/^%" }) return null
        return runCatching {
            val parser = ArithmeticParser(expression)
            val result = parser.parse()
            buildString {
                append("**Hasil perhitungan**\n\nSoal: \\(").append(expression).append("\\)\n\n")
                if (parser.steps.isNotEmpty()) {
                    append("Langkah penyelesaian:\n")
                    parser.steps.forEachIndexed { i, step -> append(i + 1).append(". ").append(step).append('\n') }
                    append('\n')
                }
                append("Jawaban: **").append(format(result)).append("**")
            }
        }.getOrNull()
    }

    private fun solveLinearEquation(raw: String): String? {
        val q = raw.lowercase().replace("×", "*").replace("−", "-").replace(",", ".").trim()
        if (!q.contains("=") || !q.contains("x")) return null
        val equation = q.substringAfter("selesaikan", q).trim().let { it.substringAfter("persamaan", it).trim() }
        val parts = equation.split("=")
        if (parts.size != 2) return null
        return runCatching {
            val left = LinearParser(parts[0]).parse()
            val right = LinearParser(parts[1]).parse()
            val coefficient = left.x.subtract(right.x, mc)
            val constant = right.constant.subtract(left.constant, mc)
            require(coefficient.compareTo(BigDecimal.ZERO) != 0)
            val x = constant.divide(coefficient, mc)
            "**Penyelesaian persamaan linear**\n\n" +
                "Persamaan: \\(\\${parts[0]} = \\${parts[1]}\\)\n\n" +
                "1. Pindahkan suku yang memuat \\(x\\) ke kiri dan konstanta ke kanan.\n" +
                "2. \\( (\\${format(left.x)}-\\${format(right.x)})x = \\${format(right.constant)}-\\${format(left.constant)} \\)\n" +
                "3. \\( \\${format(coefficient)}x = \\${format(constant)} \\)\n" +
                "4. \\( x = \\${format(constant)} \\div \\${format(coefficient)} \\)\n\n" +
                "Jawaban: **x = ${format(x)}**"
        }.getOrNull()
    }

    private fun format(value: BigDecimal): String = numberFormat.format(value.stripTrailingZeros())

    private data class Linear(val x: BigDecimal, val constant: BigDecimal) {
        operator fun plus(o: Linear) = Linear(x.add(o.x, mc), constant.add(o.constant, mc))
        operator fun minus(o: Linear) = Linear(x.subtract(o.x, mc), constant.subtract(o.constant, mc))
        operator fun times(o: Linear): Linear {
            require(x.compareTo(BigDecimal.ZERO) == 0 || o.x.compareTo(BigDecimal.ZERO) == 0)
            return Linear(x.multiply(o.constant, mc).add(o.x.multiply(constant, mc), mc), constant.multiply(o.constant, mc))
        }
        operator fun div(o: Linear): Linear {
            require(o.x.compareTo(BigDecimal.ZERO) == 0 && o.constant.compareTo(BigDecimal.ZERO) != 0)
            return Linear(x.divide(o.constant, mc), constant.divide(o.constant, mc))
        }
    }

    private class LinearParser(source: String) {
        private val normalized = source.replace(" ", "").replace(Regex("""(\d)(x)""")) { match -> "${match.groupValues[1]}*${match.groupValues[2]}" }
        private val tokens = Regex("""\d+(?:\.\d+)?|x|[()+\-*/]""").findAll(normalized).map { it.value }.toList()
        private var index = 0
        fun parse(): Linear = expression().also { require(index == tokens.size) }
        private fun expression(): Linear {
            var v = term()
            while (peek() == "+" || peek() == "-") { val op = take(); val r = term(); v = if (op == "+") v + r else v - r }
            return v
        }
        private fun term(): Linear {
            var v = factor()
            while (peek() == "*" || peek() == "/") { val op = take(); val r = factor(); v = if (op == "*") v * r else v / r }
            return v
        }
        private fun factor(): Linear {
            val t = take()
            return when (t) {
                "+" -> factor()
                "-" -> factor().let { Linear(it.x.negate(), it.constant.negate()) }
                "(" -> expression().also { require(take() == ")") }
                "x" -> Linear(BigDecimal.ONE, BigDecimal.ZERO)
                else -> Linear(BigDecimal.ZERO, BigDecimal(t))
            }
        }
        private fun peek() = tokens.getOrNull(index)
        private fun take() = tokens.getOrNull(index++).also { require(it != null) }!!
    }

    private class ArithmeticParser(private val source: String) {
        private val tokens = Regex("""\d+(?:\.\d+)?|[()+\-*/^%]""").findAll(source.replace(" ", "")).map { it.value }.toList()
        private var index = 0
        val steps = mutableListOf<String>()
        fun parse(): BigDecimal = expression().also { require(index == tokens.size) }
        private fun expression(): BigDecimal {
            var v = term()
            while (peek() == "+" || peek() == "-") {
                val op = take(); val r = term(); val before = v
                v = if (op == "+") v.add(r, mc) else v.subtract(r, mc)
                steps += "\\${format(before)} $op \\${format(r)} = \\${format(v)}"
            }
            return v
        }
        private fun term(): BigDecimal {
            var v = power()
            while (peek() == "*" || peek() == "/" || peek() == "%") {
                val op = take(); val r = power(); val before = v
                v = when (op) { "*" -> v.multiply(r, mc); "/" -> v.divide(r, mc); else -> v.remainder(r, mc) }
                steps += "\\${format(before)} $op \\${format(r)} = \\${format(v)}"
            }
            return v
        }
        private fun power(): BigDecimal {
            val base = unary()
            if (peek() != "^") return base
            take()
            val exponent = unary().intValueExact()
            require(kotlin.math.abs(exponent) <= 100)
            return if (exponent >= 0) base.pow(exponent, mc) else BigDecimal.ONE.divide(base.pow(-exponent, mc), mc)
        }
        private fun unary(): BigDecimal = when (peek()) {
            "+" -> { take(); unary() }
            "-" -> { take(); unary().negate(mc) }
            else -> atom()
        }
        private fun atom(): BigDecimal {
            val t = take()
            return if (t == "(") expression().also { require(take() == ")") } else BigDecimal(t)
        }
        private fun peek() = tokens.getOrNull(index)
        private fun take() = tokens.getOrNull(index++).also { require(it != null) }!!
    }
}
