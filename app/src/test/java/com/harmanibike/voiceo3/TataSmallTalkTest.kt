package com.harmanibike.voiceo3

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Test

class TataSmallTalkTest {
    @Test
    fun respondsNaturallyToEverydayIndonesianPhrases() {
        val examples = mapOf(
            "Bisa bantu aku nggak?" to "Tentu bisa!",
            "Eh, ini AI apa ya?" to "Aku Tata AI",
            "Maksudku bukan gitu loh" to "Oh, begitu.",
            "Kamu pintar banget" to "Hehe, terima kasih!",
            "Maaf ya merepotkanmu" to "Nggak merepotkan kok.",
            "Terima kasih banyak" to "Sama-sama!"
        )

        examples.forEach { (input, expectedStart) ->
            val response = TataSmallTalk.respond(input)
            assertNotNull("No response for: $input", response)
            assertEquals(true, response!!.startsWith(expectedStart))
        }
    }

    @Test
    fun supportsCommonParaphrases() {
        assertNotNull(TataSmallTalk.respond("Makasih banyak ya"))
        assertNotNull(TataSmallTalk.respond("Maaf, aku salah bertanya"))
        assertNotNull(TataSmallTalk.respond("Bukan begitu maksud saya"))
        assertNotNull(TataSmallTalk.respond("Boleh minta bantuan?"))
    }

    @Test
    fun respondsNaturallyToAdditionalEverydayConversationPhrases() {
        val examples = mapOf(
            "Sini dong, aku mau tanya sesuatu" to "Sini, aku dengarkan.",
            "Coba bantu aku cari tahu soal ini ya" to "Tentu, aku bantu cari tahu.",
            "Hmm, agak kurang jelas penjelasannya" to "Maaf kalau penjelasanku tadi belum jelas.",
            "Kamu ngerti yang aku maksud?" to "Aku sedang berusaha memahami maksudmu.",
            "Bisa dijelaskan lebih gampang lagi?" to "Bisa. Aku akan menjelaskannya",
            "Terima kasih sudah sabar menungguku" to "Sama-sama!",
            "Kamu yakin dengan jawabanmu?" to "Aku bisa saja keliru",
            "Aku bingung sekali" to "Tidak apa-apa, kita pelan-pelan saja.",
            "Aku butuh teman ngobrol sebentar saja" to "Boleh, aku siap menemani percakapan ini.",
            "Bisa ringkas saja intinya?" to "Bisa. Aku akan fokus pada inti jawaban"
        )

        examples.forEach { (input, expectedStart) ->
            val response = TataSmallTalk.respond(input)
            assertNotNull("No response for: $input", response)
            assertEquals("Unexpected response for: $input", true, response!!.startsWith(expectedStart))
        }
    }

    @Test
    fun leavesSubstantiveQuestionsForTheNormalAnswerPipeline() {
        assertNull(TataSmallTalk.respond("Bagaimana cara memperbaiki rem sepeda?"))
        assertNull(TataSmallTalk.respond("Berapa harga servis sepeda?"))
    }
    @Test
    fun respondsToSimpleJokeRequestsOffline() {
        val response = TataSmallTalk.respond("Buatkan jokes dong")
        assertNotNull(response)
        assertEquals(true, response!!.isNotBlank())
    }

    @Test
    fun doesNotTreatUnrelatedRequestsAsJokes() {
        assertNull(TataSmallTalk.respond("Jelaskan fotosintesis"))
    }

}
