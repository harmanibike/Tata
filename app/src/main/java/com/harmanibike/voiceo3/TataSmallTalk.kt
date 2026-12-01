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
            isInvitingQuestion(text) ->
                "Sini, aku dengarkan. Mau tanya apa? Ceritakan saja, ya."
            isResearchRequest(text) ->
                "Tentu, aku bantu cari tahu. Kirim topik, pertanyaan, atau detail yang ingin kamu ketahui dulu, ya."
            isUnclearFeedback(text) ->
                "Maaf kalau penjelasanku tadi belum jelas. Aku bisa mencoba menjelaskannya ulang dengan bahasa yang lebih sederhana. Bagian mana yang masih membingungkan?"
            isSimplificationRequest(text) ->
                "Bisa. Aku akan menjelaskannya dengan kata-kata yang lebih sederhana dan langkah yang lebih mudah diikuti."
            isUnderstandingCheck(text) ->
                "Aku sedang berusaha memahami maksudmu. Kalau ada bagian yang belum kutangkap, ceritakan sedikit lagi supaya aku tidak salah menafsirkan."
            isConfidenceCheck(text) ->
                "Aku bisa saja keliru, jadi aku tidak mau asal mengaku yakin. Sebutkan jawaban atau bagian yang kamu ragukan, nanti kita periksa alasan dan sumbernya bersama."
            isConfusion(text) ->
                "Tidak apa-apa, kita pelan-pelan saja. Ceritakan bagian yang membuatmu bingung, nanti aku bantu uraikan satu per satu."
            isConversationRequest(text) ->
                "Boleh, aku siap menemani percakapan ini. Mau cerita tentang apa? Aku akan mendengarkan dan menanggapi sebisaku."
            isShortSummaryRequest(text) ->
                "Bisa. Aku akan fokus pada inti jawaban dan menghindari penjelasan yang bertele-tele."
            isApology(text) ->
                "Nggak merepotkan kok. Kamu tidak perlu minta maaf. Aku di sini untuk membantu."
            isThanks(text) ->
                "Sama-sama! Senang kalau aku bisa membantu. Kalau masih ada yang ingin kamu tanyakan, bilang saja, ya."
            isJokeRequest(text) ->
                listOf(
                    "Kenapa komputer suka masuk angin? Karena kebanyakan buka Windows!",
                    "Apa bedanya kalender dan kamu? Kalender punya tanggal, kalau kamu punya banyak cerita.",
                    "Kenapa buku matematika terlihat sedih? Karena terlalu banyak masalah."
                ).random()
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
            .replace(Regex("^(hmm+|eh+|emm+|anu)\\s+"), "")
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

    private fun isInvitingQuestion(text: String): Boolean =
        text.startsWith("sini dong") || text.startsWith("sini ya") ||
            text.startsWith("aku mau tanya") || text.startsWith("saya mau tanya") ||
            text.startsWith("ada yang mau aku tanyakan") || text.startsWith("ada yang ingin aku tanyakan")

    private fun isResearchRequest(text: String): Boolean =
        text.startsWith("coba bantu aku cari tahu") || text.startsWith("bantu aku cari tahu") ||
            text.startsWith("bantu saya cari tahu") || text.startsWith("tolong cari tahu") ||
            text.startsWith("coba cari tahu")

    private fun isUnclearFeedback(text: String): Boolean =
        text.startsWith("agak kurang jelas") || text.startsWith("penjelasannya kurang jelas") ||
            text.startsWith("penjelasanmu kurang jelas") || text.startsWith("aku kurang paham penjelasan") ||
            text.startsWith("saya kurang paham penjelasan")

    private fun isSimplificationRequest(text: String): Boolean =
        text.startsWith("bisa dijelaskan lebih gampang") || text.startsWith("jelaskan lebih gampang") ||
            text.startsWith("bisa jelaskan lebih sederhana") || text.startsWith("jelaskan dengan bahasa sederhana") ||
            text.startsWith("pakai bahasa yang lebih mudah") || text.startsWith("yang lebih mudah dipahami")

    private fun isUnderstandingCheck(text: String): Boolean =
        text.startsWith("kamu ngerti yang aku maksud") || text.startsWith("kamu paham maksudku") ||
            text.startsWith("kamu mengerti maksud saya") || text.startsWith("apa kamu paham maksudku")

    private fun isConfidenceCheck(text: String): Boolean =
        text.startsWith("kamu yakin dengan jawabanmu") || text.startsWith("kamu yakin jawabannya") ||
            text.startsWith("apa kamu yakin") || text.startsWith("seberapa yakin kamu")

    private fun isConfusion(text: String): Boolean =
        text.startsWith("aku bingung") || text.startsWith("saya bingung") ||
            text.startsWith("aku benar benar bingung") || text.startsWith("saya benar benar bingung")

    private fun isConversationRequest(text: String): Boolean =
        text.startsWith("aku butuh teman ngobrol") || text.startsWith("saya butuh teman ngobrol") ||
            text.startsWith("temani aku ngobrol") || text.startsWith("temani saya ngobrol") ||
            text.startsWith("aku ingin ngobrol sebentar") || text.startsWith("saya ingin ngobrol sebentar")

    private fun isShortSummaryRequest(text: String): Boolean =
        text.startsWith("bisa ringkas saja intinya") || text.startsWith("ringkas saja intinya") ||
            text.startsWith("singkat saja intinya") || text.startsWith("ambil intinya saja") ||
            text.startsWith("jawab singkat saja")

    private fun isApology(text: String): Boolean =
        text.startsWith("maaf") || text.startsWith("sorry") ||
            text.startsWith("mohon maaf") || text.startsWith("maaf ya")

    private fun isThanks(text: String): Boolean =
        text in setOf("terima kasih", "terima kasih banyak", "makasih", "makasih banyak", "thanks", "thank you") ||
            text.startsWith("terima kasih ") || text.startsWith("makasih ")

    private fun isJokeRequest(text: String): Boolean =
        text.startsWith("buatkan lelucon") || text.startsWith("buat lelucon") ||
            text.startsWith("buatkan jokes") || text.startsWith("buat jokes") ||
            text.startsWith("ceritakan lelucon") || text.startsWith("cerita jokes") ||
            text == "jokes dong" || text == "lelucon dong" || text == "kasih jokes"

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
