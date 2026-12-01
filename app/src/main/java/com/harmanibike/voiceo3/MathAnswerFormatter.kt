package com.harmanibike.voiceo3

import java.util.Locale

/**
 * Membuat jawaban matematika ringkas dan alami.
 * Tidak memaksakan format laporan berbagian pada setiap pertanyaan.
 */
internal class MathAnswerFormatter {
    enum class Level { AUTO, SD, SMP, SMA }

    fun format(question: String, rawAnswer: String, requestedLevel: Level = Level.AUTO): String {
        val clean = rawAnswer.trim()
        MathLearningCoach().teach(question, clean)?.let { return it }
        multiplicationExplanation(question, clean)?.let { return it }

        // Jawaban mesin spesialis yang sudah memiliki langkah dipertahankan.
        // Hanya label template lama yang dibuang; isi penjelasan tidak diulang.
        val normalized = clean.lines()
            .map { it.trim().replace(Regex("^\\d+[.)]\\s*"), "") }
            .filter { it.isNotBlank() }
            .map { line ->
                line.replace(
                    Regex("(?i)^(diketahui|ditanya|langkah-langkah|penjelasan|jawaban akhir)\\s*:?\\s*"),
                    ""
                ).trim()
            }
            .filter { it.isNotBlank() }
        return normalized.joinToString("\n").ifBlank { clean }
    }

    private fun multiplicationExplanation(question: String, answer: String): String? {
        val source = question.lowercase(Locale("id", "ID")).trim()
            .replace("×", "*")
            .replace(Regex("^(berapa hasil dari|hitunglah|hitung|berapa)\\s+"), "")
            .removeSuffix("?").removeSuffix("=").trim()
        val match = Regex("^(\\d{1,6})\\s*[x*]\\s*(\\d{1,6})$").matchEntire(source)
            ?: return null
        val a = match.groupValues[1].toLongOrNull() ?: return null
        val b = match.groupValues[2].toLongOrNull() ?: return null
        val product = runCatching { Math.multiplyExact(a, b) }.getOrNull() ?: return null
        val resultInAnswer = Regex("-?\\d+").findAll(answer).lastOrNull()?.value?.toLongOrNull()
        if (resultInAnswer != null && resultInAnswer != product) return null

        // Perkalian berulang dibuat saat jumlah suku masih wajar dibaca.
        return when {
            b in 1L..20L -> buildString {
                append("$a × $b berarti angka $a dijumlahkan sebanyak $b kali.\n")
                append(List(b.toInt()) { a.toString() }.joinToString(" + "))
                append(" = $product\n")
                append("Jadi, hasilnya $product.")
            }
            a in 1L..20L -> buildString {
                append("$a × $b sama dengan $b dijumlahkan sebanyak $a kali.\n")
                append(List(a.toInt()) { b.toString() }.joinToString(" + "))
                append(" = $product\n")
                append("Jadi, hasilnya $product.")
            }
            else -> "$a dikalikan $b menghasilkan $product.\nJadi, hasilnya $product."
        }
    }
}
