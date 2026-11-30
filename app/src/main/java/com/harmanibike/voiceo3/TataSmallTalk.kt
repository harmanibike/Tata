package com.harmanibike.voiceo3

import java.util.Locale

/**
 * Understands common Indonesian social and conversational phrases.
 * This is deterministic dialogue handling, not a generative language model.
 */
object TataSmallTalk {
    fun respond(rawText: String): String? {
        val text = normalize(rawText)
        if (text.isBlank()) return null

        return when {
            isOneOfOrStartsWith(text, helpPhrases) ->
                "Tentu bisa! Ceritakan saja apa yang ingin kamu lakukan atau masalah yang sedang kamu hadapi. Kita coba selesaikan bersama."
            isIdentityQuestion(text) ->
                "Aku Tata AI, asisten kecerdasan buatan yang dirancang untuk membantu menjawab pertanyaan dan mendukung aktivitasmu. Aku bisa bekerja secara offline dengan kemampuan yang tersedia di perangkat."
            isCorrection(text) ->
                "Oh, begitu. Maaf, tadi aku salah menangkap maksudmu. Coba jelaskan bagian yang kamu maksud, ya. Aku akan menyesuaikan jawabanku."
            isApology(text) ->
                "Nggak merepotkan kok. Kamu tidak perlu minta maaf. Aku di sini untuk membantu."
            isThanks(text) ->
                "Sama-sama! Senang kalau aku bisa membantu. Kalau masih ada yang ingin kamu tanyakan, bilang saja, ya."
            isCompliment(text) ->
                "Hehe, terima kasih! Aku masih terus dikembangkan, tapi aku senang kalau jawabanku terasa membantu."
            else -> null
        }
    }

    private fun normalize(value: String): String =
        value.lowercase(Locale("id", "ID"))
            .replace(Regex("[^a-z0-9 ]"), " ")
            .replace(Regex("\\s+"), " ")
            .trim()

    private fun isOneOfOrStartsWith(text: String, phrases: Set<String>): Boolean =
        phrases.any { text == it || text.startsWith("$it ") }

    private fun isIdentityQuestion(text: String): Boolean =
        text in setOf(
            "ini ai apa", "eh ini ai apa ya", "kamu ai apa", "kamu itu ai apa",
            "ini aplikasi apa", "siapa kamu", "kamu siapa", "apa itu tata ai"
        ) || text.startsWith("ini ai apa ") || text.startsWith("kamu ai apa ")

    private fun isCorrection(text: String): Boolean =
        text.startsWith("maksudku bukan") || text.startsWith("maksud saya bukan") ||
            text.startsWith("bukan begitu") || text.startsWith("bukan gitu") ||
            text.startsWith("bukan itu maksudku") || text.startsWith("bukan itu maksud saya") ||
            text.startsWith("aku maksudnya") || text.startsWith("yang aku maksud")

    private fun isApology(text: String): Boolean =
        text.startsWith("maaf") || text.startsWith("sorry") ||
            text.startsWith("mohon maaf") || text.startsWith("maaf ya")

    private fun isThanks(text: String): Boolean =
        text in setOf("terima kasih", "terima kasih banyak", "makasih", "makasih banyak", "thanks", "thank you") ||
            text.startsWith("terima kasih ") || text.startsWith("makasih ")

    private fun isCompliment(text: String): Boolean =
        text.startsWith("kamu pintar") || text.startsWith("kamu cerdas") ||
            text.startsWith("kamu hebat") || text.startsWith("pintar banget") ||
            text.startsWith("keren banget") || text.startsWith("jawabanmu bagus")
    
    private val helpPhrases = setOf(
        "bisa bantu aku", "bisa bantu saya", "boleh bantu aku", "boleh bantu saya",
        "bisa tolong aku", "bisa tolong saya", "aku butuh bantuan", "saya butuh bantuan",
        "minta bantuan dong", "boleh minta bantuan", "bisa bantu nggak", "bisa bantu gak"
    )
}
