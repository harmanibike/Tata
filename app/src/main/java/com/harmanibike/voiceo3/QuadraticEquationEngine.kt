package com.harmanibike.voiceo3

import java.text.DecimalFormat
import java.text.DecimalFormatSymbols
import java.util.Locale
import kotlin.math.sqrt

/** Solves numeric real-root equations ax² + bx + c = 0. */
internal class QuadraticEquationEngine {
    private val termPattern = Regex("([+-]?)(?:(\\d+(?:\\.\\d*)?|\\.\\d+)?x(\\^2|²)?|(\\d+(?:\\.\\d*)?|\\.\\d+))")

    fun solve(rawText: String): String? {
        val normalized = rawText.lowercase(Locale.ROOT).replace(" ", "")
            .replace('−', '-').replace(',', '.').replace("²", "^2")
        if (!normalized.contains('x') || normalized.count { it == '=' } != 1) return null
        val sides = normalized.split('=')
        if (sides.size != 2 || sides[1] != "0") return null
        val expression = sides[0]
        val matches = termPattern.findAll(expression).toList()
        if (matches.isEmpty() || matches.joinToString("") { it.value } != expression) return null

        var a = 0.0
        var b = 0.0
        var c = 0.0
        for (match in matches) {
            val sign = if (match.groupValues[1] == "-") -1.0 else 1.0
            val variableCoefficient = match.groupValues[2]
            val exponent = match.groupValues[3]
            val constant = match.groupValues[4]
            when {
                exponent.isNotEmpty() -> a += sign * (variableCoefficient.ifEmpty { "1" }.toDouble())
                variableCoefficient.isNotEmpty() || match.value.contains('x') ->
                    b += sign * (variableCoefficient.ifEmpty { "1" }.toDouble())
                constant.isNotEmpty() -> c += sign * constant.toDouble()
                else -> return null
            }
        }
        if (a == 0.0 || !a.isFinite() || !b.isFinite() || !c.isFinite()) return null

        val discriminant = b * b - 4.0 * a * c
        if (!discriminant.isFinite()) return null
        if (discriminant < 0.0) {
            return "Persamaan kuadrat tidak memiliki akar real. Diskriminan D = ${format(discriminant)}."
        }
        val root = sqrt(discriminant)
        val x1 = (-b + root) / (2.0 * a)
        val x2 = (-b - root) / (2.0 * a)
        if (!x1.isFinite() || !x2.isFinite()) return null
        val check1 = a * x1 * x1 + b * x1 + c
        val check2 = a * x2 * x2 + b * x2 + c
        return buildString {
            append("Persamaan kuadrat: ${sides[0]} = 0\\n")
            append("Diketahui: a = ${format(a)}, b = ${format(b)}, c = ${format(c)}.\\n")
            append("Diskriminan: D = b² − 4ac = ${format(discriminant)}.\\n")
            append("Rumus kuadrat: x = (−b ± √D) ÷ 2a.\\n")
            if (discriminant == 0.0) append("Akar kembar: x = ${format(x1)}.\\n")
            else {
                append("Akar pertama: x₁ = ${format(x1)}.\\n")
                append("Akar kedua: x₂ = ${format(x2)}.\\n")
            }
            append("Pemeriksaan substitusi: ${format(check1)} dan ${format(check2)} (keduanya seharusnya 0).\\n")
            append("Jawaban: x = ${format(x1)}")
            if (discriminant > 0.0) append(" atau x = ${format(x2)}")
            append(".")
        }
    }

    private fun format(value: Double): String =
        DecimalFormat("0.########", DecimalFormatSymbols(Locale("id", "ID"))).format(value)
}
