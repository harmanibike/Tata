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
    fun leavesSubstantiveQuestionsForTheNormalAnswerPipeline() {
        assertNull(TataSmallTalk.respond("Bagaimana cara memperbaiki rem sepeda?"))
        assertNull(TataSmallTalk.respond("Berapa harga servis sepeda?"))
    }
}
