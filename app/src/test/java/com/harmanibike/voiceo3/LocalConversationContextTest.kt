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

        assertTrue(context.resolveQuestion("jelaskan lagi").contains("manfaat olahraga"))
        context.remember("Berapa 5 dikali 6?", "Hasilnya 30.")
        assertFalse(context.resolveQuestion("contohnya").contains("manfaat olahraga"))
    }

    @Test
    fun extractsTopicFromFunctionQuestionForFollowUps() {
        val context = LocalConversationContext()
        context.remember("Apa fungsi freehub sepeda?", "Freehub meneruskan tenaga kayuhan.")

        assertEquals(
            "contohnya freehub sepeda",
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

        assertTrue(context.resolveQuestion("jelaskan lagi").contains("freehub dan freewheel"))
    }

    @Test
    fun newHowItWorksQuestionSetsTopicForNextFollowUp() {
        val context = LocalConversationContext()
        context.remember("Bagaimana cara kerja rem cakram?", "Kaliper menjepit rotor.")

        assertEquals(
            "apa kelebihannya? rem cakram",
            context.resolveQuestion("apa kelebihannya?")
        )
    }

    @Test
    fun extractsTopicsFromWhyWhoAndCauseQuestions() {
        val context = LocalConversationContext()

        context.remember("Mengapa langit berwarna biru?", "Karena hamburan Rayleigh.")
        assertEquals("contohnya langit berwarna biru", context.resolveQuestion("contohnya"))

        context.remember("Siapa penemu telepon?", "Pertanyaan sejarah yang perlu sumber.")
        assertEquals("kapan? penemu telepon", context.resolveQuestion("kapan?"))

        context.remember("Apa penyebab mesin motor sulit hidup?", "Ada beberapa kemungkinan.")
        assertEquals(
            "bagaimana cara memeriksanya? mesin motor sulit hidup",
            context.resolveQuestion("bagaimana cara memeriksanya?")
        )
    }

    @Test
    fun recognizesNaturalFollowUpPhrases() {
        val context = LocalConversationContext()
        context.remember("Jelaskan manfaat olahraga", "Olahraga membantu kebugaran.")

        assertTrue(context.resolveQuestion("contoh nyata").contains("manfaat olahraga"))
        assertTrue(context.resolveQuestion("apa hubungannya?").contains("manfaat olahraga"))
        assertTrue(context.resolveQuestion("bagaimana penerapannya?").contains("manfaat olahraga"))
    }

    @Test
    fun extractsTopicsFromRepairDefinitionAndPriceQuestions() {
        val context = LocalConversationContext()

        context.remember(
            "Bagaimana cara memperbaiki motor mogok?",
            "Periksa bahan bakar, pengapian, dan kompresi."
        )
        assertEquals("contohnya motor mogok", context.resolveQuestion("contohnya"))

        context.remember(
            "Apa yang dimaksud dengan gaya gravitasi?",
            "Gaya tarik antara benda yang memiliki massa."
        )
        assertEquals("apa manfaatnya? gaya gravitasi", context.resolveQuestion("apa manfaatnya?"))

        context.remember("Berapa harga servis sepeda?", "Biayanya bergantung pada jenis servis.")
        assertEquals("contohnya servis sepeda", context.resolveQuestion("contohnya"))
    }

    @Test
    fun recognizesCauseAndImpactAsFollowUps() {
        val context = LocalConversationContext()
        context.remember("Apa itu ban tubeless?", "Ban tanpa ban dalam.")
        
        assertEquals("apa penyebabnya? ban tubeless", context.resolveQuestion("apa penyebabnya?"))
        assertEquals("apa dampaknya? ban tubeless", context.resolveQuestion("apa dampaknya?"))
    }

    @Test
    fun understandsSubjectFirstWhyQuestions() {
        val context = LocalConversationContext()
        assertEquals(
            "Apa penyebab motor nggak hidup?",
            context.resolveQuestion("Motor nggak hidup kenapa?")
        )
        assertEquals(
            "Bagaimana aki cepat habis?",
            context.resolveQuestion("Aki cepat habis gimana?")
        )
    }

    @Test
    fun keepsEllipticalRepairFollowUpsConnectedToCurrentTopic() {
        val context = LocalConversationContext()
        context.remember(
            "Bagaimana cara memperbaiki motor mogok?",
            "Periksa bahan bakar, pengapian, dan kompresi."
        )
        assertTrue(context.resolveQuestion("Kalau sudah diganti masih sama?").contains("motor mogok"))
        assertTrue(context.resolveQuestion("Setelah diperbaiki tetap begitu?").contains("motor mogok"))
    }

    @Test
    fun doesNotInventContextForEllipticalQuestionWithoutHistory() {
        val context = LocalConversationContext()
        assertEquals("Kalau sudah diganti masih sama?", context.resolveQuestion("Kalau sudah diganti masih sama?"))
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

    @Test
    fun recognizesRiskCostAndNextStepFollowUps() {
        val context = LocalConversationContext()
        context.remember("Bagaimana cara memasang panel surya?", "Pastikan lokasi, rangka, dan instalasi listrik sesuai standar.")

        assertTrue(context.resolveQuestion("Apa risikonya?").contains("panel surya"))
        assertTrue(context.resolveQuestion("Berapa biayanya?").contains("panel surya"))
        assertTrue(context.resolveQuestion("Apa langkah berikutnya?").contains("panel surya"))
    }

    @Test
    fun recognizesMoreExamplesAndUsageFollowUps() {
        val context = LocalConversationContext()
        context.remember("Apa fungsi freehub sepeda?", "Freehub meneruskan tenaga kayuhan.")

        assertTrue(context.resolveQuestion("Contoh penggunaannya").contains("freehub sepeda"))
        assertTrue(context.resolveQuestion("Contoh dalam kehidupan").contains("freehub sepeda"))
    }

    @Test
    fun doesNotAttachOldTopicAfterConversationIsCleared() {
        val context = LocalConversationContext()
        context.remember("Apa itu fotosintesis?", "Proses tumbuhan membuat makanan.")
        context.clear()

        assertEquals("Apa risikonya?", context.resolveQuestion("Apa risikonya?"))
    }
}
