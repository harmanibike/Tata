package com.harmanibike.voiceo3

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class TataIdentityTest {

    @Test
    fun recognizesCommonIdentityQuestionAndStatementVariants() {
        val prompts = listOf(
            "Tata AI",
            "Siapa Tata AI?",
            "Apa itu Tata AI?",
            "Saya (Tata AI)",
            "Kamu (Tata AI)",
            "Dirimu (Tata AI)",
            "Siapa kamu?",
            "Ceritakan tentang dirimu",
            "Tata AI versi berapa?"
        )

        prompts.forEach { prompt ->
            assertTrue("Should recognize: $prompt", TataIdentity.isIdentityQuestion(prompt))
        }
    }

    @Test
    fun recognizesCapabilityQuestionsInNaturalIndonesian() {
        val prompts = listOf(
            "Kamu bisa apa?",
            "Bisa apa kamu?",
            "Biasa apa kamu?",
            "Apa kemampuanmu?",
            "Apa saja yang bisa kamu lakukan?",
            "Kamu dapat membantu apa?",
            "Fitur apa yang kamu punya?",
            "Apa kemampuan Tata AI?",
            "Tata AI bisa apa?",
            "Apa yang bisa kamu kerjakan?"
        )

        prompts.forEach { prompt ->
            assertTrue("Should recognize: $prompt", TataIdentity.isIdentityQuestion(prompt))
        }
    }

    @Test
    fun recognizesQuestionsAboutTataCreationAndDevelopment() {
        val prompts = listOf(
            "Bagaimana pembuatan nya?",
            "Bagaimana Tata dibuat?",
            "Siapa yang membuat Tata AI?",
            "Tata dibuat pakai apa?",
            "Menggunakan bahasa pemrograman apa?",
            "Kapan Tata dibuat?"
        )

        prompts.forEach { prompt ->
            assertTrue("Should recognize: $prompt", TataIdentity.isIdentityQuestion(prompt))
        }
    }

    @Test
    fun creationAnswerUsesKnownTechnicalFactsWithoutInventingUnknownDetails() {
        val answer = TataIdentity.answer("Bagaimana Tata dibuat?", "1.2.3")

        assertTrue(answer.contains("Kotlin"))
        assertTrue(answer.contains("offline"))
        assertTrue(answer.contains("RSS"))
        assertTrue(answer.contains("API AI eksternal"))
        assertTrue(answer.contains("tidak akan mengarang"))
        assertTrue(answer.contains("1.2.3"))
    }

    @Test
    fun doesNotClassifyUnrelatedQuestionsAsIdentityQuestions() {
        listOf("Bagaimana cuaca hari ini?", "Jelaskan fotosintesis", "Hitung 12 + 8")
            .forEach { prompt ->
                assertFalse("Should not recognize: $prompt", TataIdentity.isIdentityQuestion(prompt))
            }
    }

    @Test
    fun identityAnswerIncludesInstalledVersionAndAiMeaning() {
        val answer = TataIdentity.answer("Siapa kamu?", versionName = "1.2.3")

        assertTrue(answer.contains("Tata AI"))
        assertTrue(answer.contains("Artificial Intelligence"))
        assertTrue(answer.contains("kecerdasan buatan"))
        assertTrue(answer.contains("1.2.3"))
    }

    @Test
    fun capabilityAnswerDescribesAvailableFunctionsAndReportsModelState() {
        val inactive = TataIdentity.answer("Apa kemampuanmu?", "1.2.3", false)
        assertTrue(inactive.contains("perhitungan matematika"))
        assertTrue(inactive.contains("penalaran logika"))
        assertTrue(inactive.contains("berita RSS"))
        assertTrue(inactive.contains("belum aktif"))
        assertTrue(inactive.contains("tidak memakai API AI eksternal"))

        val active = TataIdentity.answer("Kamu bisa apa?", "1.2.3", true)
        assertTrue(active.contains("Model bahasa lokal sedang aktif"))
        assertTrue(active.contains("1.2.3"))
    }
}
