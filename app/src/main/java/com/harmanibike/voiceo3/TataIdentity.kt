package com.harmanibike.voiceo3

import java.util.Locale

/**
 * Identitas inti Tata AI. Jawaban menyebut nama, arti AI, dan versi aplikasi
 * yang benar-benar terpasang, serta membatasi klaim pada kemampuan yang tersedia.
 */
object TataIdentity {
    private fun normalize(command: String): String =
        command.lowercase(Locale("id", "ID"))
            .replace(Regex("[^\\p{L}\\p{N} ]"), " ")
            .replace(Regex("\\s+"), " ")
            .trim()

    fun isIdentityQuestion(command: String): Boolean {
        val text = normalize(command)
        if (text.isBlank()) return false

        val exactIdentityStatements = setOf(
            "tata ai", "saya tata ai", "aku tata ai", "kamu tata ai",
            "anda tata ai", "dirimu tata ai", "saya adalah tata ai",
            "aku adalah tata ai", "kamu adalah tata ai", "dirimu adalah tata ai"
        )
        if (text in exactIdentityStatements) return true

        val phrases = listOf(
            "siapa tata", "siapa tata ai", "tata ai itu siapa", "tata ai itu apa",
            "apa itu tata ai", "tentang tata ai", "jelaskan tata ai",
            "siapa kamu", "siapa dirimu", "siapa diri kamu", "siapa nama kamu",
            "siapa namamu", "nama kamu", "identitas kamu", "identitas dirimu",
            "tentang dirimu", "tentang diri kamu", "informasi tentang dirimu",
            "ceritakan tentang dirimu", "ceritakan dirimu", "perkenalkan dirimu",
            "perkenalkan diri", "apa arti ai", "apa itu ai", "jelaskan ai",
            "versi berapa", "versi tata", "versi tata ai", "kamu versi apa",
            "versi aplikasi", "apa kemampuanmu", "kemampuan kamu", "kemampuanmu apa",
            "kamu bisa apa", "bisa apa kamu", "biasa apa kamu", "apa yang bisa kamu lakukan",
            "apa saja yang bisa kamu lakukan", "apa yang dapat kamu lakukan",
            "kegunaan tata", "kegunaan tata ai", "fitur apa yang kamu punya",
            "apa saja fitur kamu", "bisa bantu apa", "kamu dapat membantu apa",
            "kemampuan tata ai", "fitur tata ai", "apa saja kemampuan",
            "apa yang bisa dilakukan tata ai", "apa yang dapat dilakukan tata ai",
            "apa yang bisa kamu kerjakan", "apa yang dapat kamu kerjakan", "apa tugasmu",
            "bagaimana pembuatan", "pembuatan tata", "pembuatan nya",
            "pembuat tata", "siapa yang membuat tata ai", "bagaimana tata dibuat",
            "tata dibuat pakai apa", "tata dibuat dengan apa", "dibuat pakai apa",
            "dibuat dengan apa", "menggunakan apa tata", "kapan tata dibuat",
            "kapan aplikasi tata dibuat", "sejak kapan tata ai dibuat",
            "menggunakan bahasa pemrograman apa"
        )
        val padded = " $text "
        return phrases.any { padded.contains(" $it ") } ||
            text.startsWith("bagaimana pembuatan") ||
            text.startsWith("cara pembuatan tata") ||
            text.startsWith("siapa yang membuat tata") ||
            text.startsWith("tata ai siapa") ||
            text.startsWith("tata ai versi") ||
            text.startsWith("tata ai dapat") ||
            text.startsWith("tata ai bisa") ||
            text.startsWith("tata dibuat pakai") ||
            text.startsWith("tata dibuat dengan")
    }

    fun answer(
        command: String,
        versionName: String = "",
        localModelActive: Boolean = false
    ): String {
        val text = normalize(command)
        val installedVersion = versionName.takeIf { it.isNotBlank() } ?: "belum dapat dibaca"
        val introduction = "Saya Tata AI. AI adalah singkatan dari Artificial Intelligence, " +
            "yang berarti kecerdasan buatan. Versi aplikasi yang terpasang saat ini $installedVersion."

        return when {
            isCreationQuestion(text) -> creationAnswer(introduction)
            isCapabilityQuestion(text) -> {
                val modelStatus = if (localModelActive) {
                    "Model bahasa lokal sedang aktif untuk membantu menyusun jawaban terbuka."
                } else {
                    "Model bahasa generatif lokal belum aktif, jadi saya belum dapat menjamin percakapan terbuka seperti AI generatif penuh."
                }
                "$introduction Kemampuan saya saat ini: melakukan perhitungan matematika dengan aturan operasi yang benar; " +
                    "menjelaskan langkah perhitungan; membantu penalaran logika dan memeriksa kesimpulan; " +
                    "menjawab dari pengetahuan lokal yang tersedia; mencari informasi dan berita RSS ketika Anda meminta pencarian dan internet tersedia; " +
                    "serta menjalankan beberapa perintah dasar Android seperti membuka aplikasi, memeriksa baterai, dan memberi informasi waktu. " +
                    "Saya juga mendukung percakapan suara sesuai layanan suara yang tersedia di perangkat. $modelStatus " +
                    "Saya tidak memakai API AI eksternal."
            }
            text.contains("arti ai") || text == "apa itu ai" || text == "jelaskan ai" ->
                "AI adalah singkatan dari Artificial Intelligence, yaitu kecerdasan buatan. " +
                    "Saya Tata AI, dan versi aplikasi yang terpasang saat ini $installedVersion."
            text.contains("versi") ->
                "Saya Tata AI. Versi aplikasi yang terpasang saat ini $installedVersion. " +
                    "AI berarti Artificial Intelligence atau kecerdasan buatan."
            text in setOf("saya tata ai", "aku tata ai", "saya adalah tata ai", "aku adalah tata ai") ->
                "Benar, ini Tata AI. $introduction"
            else -> introduction
        }
    }

    private fun creationAnswer(introduction: String): String =
        "$introduction Saya dikembangkan sebagai aplikasi Android menggunakan Kotlin. " +
            "Rancangannya mengutamakan penggunaan offline, dengan mesin lokal untuk perhitungan matematika, " +
            "penalaran logika, dan pengelolaan pengetahuan. Saat internet tersedia, Tata dapat mengambil " +
            "informasi melalui sumber RSS yang dikonfigurasi. Tata dirancang tanpa bergantung pada API AI eksternal. " +
            "Saya tidak akan mengarang nama pengembang, tanggal mulai, atau rincian proses yang belum tercatat di aplikasi."

    private fun isCreationQuestion(text: String): Boolean {
        val phrases = listOf(
            "pembuatan tata", "pembuatan nya", "pembuat tata", "siapa yang membuat tata",
            "siapa pembuat tata", "siapa pengembang tata", "siapa yang mengembangkan tata",
            "bagaimana tata dibuat", "bagaimana cara membuat tata", "bagaimana proses pembuatan",
            "tata dibuat dengan apa", "tata dibuat pakai apa", "dibuat pakai apa", "dibangun dengan apa",
            "menggunakan bahasa pemrograman apa", "bahasa pemrograman tata",
            "teknologi apa yang digunakan", "apakah tata dibuat sendiri",
            "apakah tata menggunakan api", "kapan tata dibuat", "sejak kapan tata dibuat",
            "asal usul tata", "riwayat pengembangan tata", "kapan aplikasi tata dibuat",
            "sejak kapan tata ai dibuat"
        )
        val padded = " $text "
        return phrases.any { padded.contains(" $it ") } ||
            text.startsWith("bagaimana pembuatan") ||
            text.startsWith("cara pembuatan tata") ||
            text.startsWith("siapa yang membuat tata") ||
            text.startsWith("tata dibuat pakai") ||
            text.startsWith("tata dibuat dengan")
    }

    private fun isCapabilityQuestion(text: String): Boolean {
        val terms = listOf(
            "kemampuan", "bisa apa", "biasa apa", "dapat melakukan",
            "bisa bantu", "dapat membantu", "kegunaan", "fitur apa",
            "fitur kamu", "yang bisa kamu lakukan", "bisa dilakukan",
            "bisa kamu kerjakan", "dapat kamu kerjakan", "tugasmu"
        )
        return terms.any { text.contains(it) }
    }
}
