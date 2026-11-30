package com.harmanibike.voiceo3

import java.util.Locale

/**
 * Menyeragamkan jawaban matematika agar mengikuti format belajar yang konsisten.
 * Isi perhitungan tetap berasal dari mesin spesialis; formatter tidak menghitung ulang.
 */
internal class MathAnswerFormatter {
    fun format(question: String, rawAnswer: String): String {
        val cleanAnswer = rawAnswer.trim()
        val lines = cleanAnswer.lines().filter { it.isNotBlank() }
        val answerIndex = lines.indexOfLast { line ->
            Regex("(?i)^(jawaban akhir|jawaban|hasil paling sederhana|hasil perhitungannya adalah)\\s*:?").containsMatchIn(line.trim())
        }
        val finalAnswer = if (answerIndex >= 0) {
            lines[answerIndex].trim().replace(
                Regex("(?i)^(jawaban akhir|jawaban|hasil paling sederhana|hasil perhitungannya adalah)\\s*:?\\s*"),
                ""
            ).trim()
        } else {
            lines.lastOrNull()?.trim().orEmpty()
        }
        val steps = if (answerIndex >= 0) {
            lines.take(answerIndex).joinToString("\n")
        } else {
            cleanAnswer
        }.ifBlank { cleanAnswer }

        val explanation = explainMethod(cleanAnswer)
        val asked = findAskedPart(question)
        return buildString {
            append("1. DIKETAHUI\n")
            append(question.trim())
            append("\n\n2. DITANYA\n")
            append(asked)
            append("\n\n3. LANGKAH-LANGKAH\n")
            append(steps)
            append("\n\n4. PENJELASAN\n")
            append(explanation)
            append("\n\n5. JAWABAN AKHIR\n")
            append(finalAnswer.ifBlank { cleanAnswer })
        }
    }

    private fun findAskedPart(question: String): String {
        val text = question.trim().removeSuffix("?").trim()
        val match = Regex("(?i)(berapa\\b.*|tentukan\\b.*|carilah\\b.*|hitunglah\\b.*|sederhanakan\\b.*)$")
            .find(text)
        return match?.value?.replaceFirstChar { it.lowercase(Locale("id", "ID")) }
            ?.ifBlank { null }
            ?: "Hasil yang diminta dari soal tersebut."
    }

    private fun explainMethod(answer: String): String {
        val text = answer.lowercase(Locale("id", "ID"))
        return when {
            text.contains("fpb") || text.contains("algoritma euclid") ->
                "FPB dicari dengan mencari faktor terbesar yang membagi bilangan-bilangan tersebut. Langkah pembagian berulang membantu memastikan faktor persekutuan terbesarnya."
            text.contains("kpk") ->
                "KPK adalah kelipatan positif terkecil yang dapat dibagi habis oleh semua bilangan pada soal."
            text.contains("persentase") || text.contains("%") ->
                "Persentase berarti bagian dari setiap 100. Karena itu, persen dapat diubah menjadi desimal dengan membagi 100, lalu digunakan sesuai hubungan bagian dan keseluruhan."
            text.contains("perbandingan") || text.contains("perkalian silang") ->
                "Perbandingan menyatakan hubungan dua besaran. Penyederhanaan membagi kedua bagian dengan faktor yang sama; pada proporsi, perkalian silang menjaga nilai kedua rasio tetap setara."
            text.contains("pecahan") || Regex("\\\\d+\\\\s*/\\\\s*\\\\d+").containsMatchIn(text) ->
                "Pecahan menyatakan pembilang sebagai bagian dari penyebut. Untuk penjumlahan atau pengurangan, penyebut perlu disamakan; untuk perkalian, kalikan pembilang dan penyebut; untuk pembagian, balik pecahan pembagi lalu kalikan."
            text.contains("persamaan") || Regex("\\\\bx\\\\s*=").containsMatchIn(text) ->
                "Persamaan diselesaikan dengan menjaga keseimbangan kedua ruas. Operasi yang dilakukan pada satu ruas harus diterapkan pada ruas lainnya."
            text.contains("akar kuadrat") || text.contains("√") ->
                "Akar kuadrat suatu bilangan adalah nilai yang jika dikalikan dengan dirinya sendiri menghasilkan bilangan tersebut."
            text.contains("pemeriksaan") ->
                "Setiap langkah diperiksa menggunakan operasi kebalikan atau substitusi. Jika hasil pemeriksaan kembali ke nilai awal, perhitungan konsisten."
            else ->
                "Pilih operasi berdasarkan hubungan informasi pada soal, kerjakan secara berurutan, lalu periksa kembali hasilnya. Langkah hitung di atas menunjukkan bagaimana hasil diperoleh."
        }
    }
}
