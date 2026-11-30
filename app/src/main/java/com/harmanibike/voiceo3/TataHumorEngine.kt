package com.harmanibike.voiceo3

import java.util.Locale

/**
 * Lightweight, deterministic humor for casual Indonesian conversation.
 * It deliberately avoids adding jokes to serious, medical, safety, or distress topics.
 */
object TataHumorEngine {
    fun respond(rawText: String): String? {
        val text = normalize(rawText)
        if (text.isBlank()) return null

        return when {
            asksForJoke(text) ->
                "Siap, satu dulu. Kenapa kalender jarang stres? Karena hari-harinya sudah terjadwal. 😄"
            text in setOf("kamu pintar nggak", "kamu pintar gak", "kamu lucu nggak", "kamu lucu gak") ->
                "Aku berusaha pintar. Kalau soal lucu, aku masih latihan—setidaknya belum pernah bikin prosesor tertawa sampai hang. 😄"
            text.startsWith("tebak tebakan") || text.startsWith("ayo tebak tebakan") ->
                "Ayo! Aku mulai, ya: apa yang punya banyak gigi tetapi tidak bisa menggigit? Sisir. 😁"
            else -> null
        }
    }

    /** Adds a small witty touch only to a friendly, low-stakes social response. */
    fun addNaturalTouch(response: String, rawText: String): String {
        val text = normalize(rawText)
        if (response.isBlank() || isSeriousOrDistressed(text)) return response
        if (text.startsWith("kamu pintar") || text.startsWith("kamu cerdas")) {
            return "$response Kalau bisa, aku ingin pintar tanpa banyak gaya—biar RAM juga tetap tenang. 😄"
        }
        return response
    }

    private fun asksForJoke(text: String): Boolean =
        listOf("ceritakan lelucon", "cerita lelucon", "ceritakan jokes", "kasih jokes",
            "kasih lelucon", "buat lelucon", "lucu lucuan", "hibur aku dengan humor")
            .any { text == it || text.startsWith("$it ") }

    private fun isSeriousOrDistressed(text: String): Boolean =
        listOf("sedih", "meninggal", "berduka", "takut", "cemas", "depresi", "sakit",
            "darurat", "bahaya", "kecelakaan", "marah", "pusing memikirkan", "butuh bantuan")
            .any { text.contains(it) }

    private fun normalize(value: String): String =
        value.lowercase(Locale("id", "ID"))
            .replace(Regex("[^a-z0-9 ]"), " ")
            .replace(Regex("\\s+"), " ")
            .trim()
}
