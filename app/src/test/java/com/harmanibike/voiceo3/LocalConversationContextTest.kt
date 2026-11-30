package com.harmanibike.voiceo3

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class LocalConversationContextTest {
    @Test
    fun attachesCurrentTopicToShortFollowUp() {
        val context = LocalConversationContext()
        context.remember("Apa itu fotosintesis?", "Proses tumbuhan membuat makanan.")

        assertEquals(
            "contohnya fotosintesis",
            context.resolveQuestion("contohnya")
        )
    }

    @Test
    fun newStandaloneQuestionClearsPreviousTopic() {
        val context = LocalConversationContext()
        context.remember("Apa itu fotosintesis?", "Proses tumbuhan membuat makanan.")
        context.remember("Hitung 12 + 8", "Hasilnya 20.")

        assertEquals("contohnya", context.resolveQuestion("contohnya"))
    }

    @Test
    fun followUpKeepsTopicUntilAnotherStandaloneQuestion() {
        val context = LocalConversationContext()
        context.remember("Jelaskan manfaat olahraga", "Olahraga membantu kebugaran.")
        context.remember("Apa manfaatnya?", "Membantu kesehatan tubuh.")

        assertTrue(context.resolveQuestion("jelaskan lagi").contains("Topik percakapan: manfaat olahraga"))
        context.remember("Berapa 5 dikali 6?", "Hasilnya 30.")
        assertFalse(context.resolveQuestion("contohnya").contains("manfaat olahraga"))
    }

    @Test
    fun extractsTopicFromFunctionQuestionForFollowUps() {
        val context = LocalConversationContext()
        context.remember("Apa fungsi freehub sepeda?", "Freehub meneruskan tenaga kayuhan.")

        assertEquals(
            "contohnya\\nTopik percakapan: freehub sepeda",
            context.resolveQuestion("contohnya")
        )
    }

    @Test
    fun followUpContextRetrievesApprovedLearningLabKnowledge() {
        val context = LocalConversationContext()
        val approvedLesson = KnowledgeEntry(
            question = "Apa fungsi freehub sepeda?",
            keywords = listOf("freehub", "ratchet", "pawl"),
            answer = "Freehub meneruskan tenaga kayuhan dan memungkinkan roda meluncur."
        )
        context.remember("Apa fungsi freehub sepeda?", approvedLesson.answer)

        val contextualQuery = context.resolveQuestion("contohnya")
        val match = KnowledgeMatcher.rank(contextualQuery, listOf(approvedLesson)).firstOrNull()

        assertEquals(approvedLesson.answer, match?.entry?.answer)
    }

    @Test
    fun extractsTopicFromComparisonQuestionForFollowUps() {
        val context = LocalConversationContext()
        context.remember(
            "Apa perbedaan freehub dan freewheel?",
            "Letak mekanisme ratchet dan cara pemasangannya berbeda."
        )

        assertTrue(context.resolveQuestion("jelaskan lagi").contains("Topik percakapan: freehub dan freewheel"))
    }

    @Test
    fun newHowItWorksQuestionSetsTopicForNextFollowUp() {
        val context = LocalConversationContext()
        context.remember("Bagaimana cara kerja rem cakram?", "Kaliper menjepit rotor.")

        assertEquals(
            "apa kelebihannya?\\nTopik percakapan: rem cakram",
            context.resolveQuestion("apa kelebihannya?")
        )
    }

    @Test
    fun clearRemovesConversationHistoryAndTopic() {
        val context = LocalConversationContext()
        context.remember("Apa itu fotosintesis?", "Proses tumbuhan membuat makanan.")
        context.clear()

        assertEquals(0, context.size())
        assertEquals("lanjutkan", context.resolveQuestion("lanjutkan"))
        assertEquals("Pertanyaan pengguna: lanjutkan", context.buildPrompt("lanjutkan"))
    }
}
