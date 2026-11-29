package com.harmanibike.voiceo3

import java.util.Locale

/**
 * Identitas inti Tata AI. Jawaban selalu menyebut nama, arti AI, dan versi
 * aplikasi yang benar-benar terpasang; tidak menebak versi.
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
            "tata ai",
            "saya tata ai",
            "aku tata ai",
            "kamu tata ai",
            "anda tata ai",
            "dirimu tata ai",
            "saya adalah tata ai",
            "aku adalah tata ai",
            "kamu adalah tata ai",
            "dirimu adalah tata ai"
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
            "versi aplikasi", "apa kemampuanmu", "kemampuan kamu",
            "kamu bisa apa", "fitur apa yang kamu punya"
        )
        val padded = " $text "
        return phrases.any { padded.contains(" $it ") } ||
            text.startsWith("tata ai siapa") ||
            text.startsWith("tata ai versi") ||
            text.startsWith("tata ai dapat") ||
            text.startsWith("tata ai bisa")
    }

    fun answer(command: String, versionName: String = ""): String {
        val text = normalize(command)
        val installedVersion = versionName.takeIf { it.isNotBlank() } ?: "belum dapat dibaca"

        val introduction = "Saya Tata AI. AI adalah singkatan dari Artificial Intelligence, " +
            "yang berarti kecerdasan buatan. Versi aplikasi yang terpasang saat ini $installedVersion."

        return when {
            text.contains("kemampuan") || text.contains("bisa apa") ||
                text.contains("fitur apa") || text.contains("dapat melakukan") ->
                "$introduction Saya membantu menjawab berdasarkan pengetahuan yang tersedia, " +
                    "melakukan perhitungan dan penalaran, serta mencari informasi di internet " +
                    "ketika perangkat terhubung. Kemampuan tertentu bergantung pada fitur yang aktif."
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
}
