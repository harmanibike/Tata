package com.harmanibike.voiceo3

import org.junit.Assert.*
import org.junit.Test

class KnowledgeAnswerComposerCountryScopeTest {
    @Test fun doesNotUseIndonesiaFactForMalaysiaQuestion() {
        val entry = KnowledgeEntry(
            question = "Presiden pertama Indonesia",
            keywords = listOf("presiden", "pertama", "indonesia"),
            answer = "Presiden pertama Indonesia adalah Ir. Soekarno."
        )
        assertNull(KnowledgeAnswerComposer.compose("Presiden pertama Malaysia", listOf(entry)))
    }

    @Test fun detectsCountrySpecificQuestions() {
        assertTrue(KnowledgeAnswerComposer.isCountrySpecific("Presiden pertama Malaysia"))
        assertFalse(KnowledgeAnswerComposer.isCountrySpecific("Siapa penemu telepon?"))
    }

    @Test fun keepsFactForRequestedCountry() {
        val entry = KnowledgeEntry(
            question = "Perdana Menteri pertama Malaysia",
            keywords = listOf("perdana menteri", "pertama", "malaysia"),
            answer = "Perdana Menteri pertama Malaysia adalah Tunku Abdul Rahman."
        )
        assertEquals(
            "Perdana Menteri pertama Malaysia adalah Tunku Abdul Rahman.",
            KnowledgeAnswerComposer.compose("Perdana Menteri pertama Malaysia", listOf(entry))
        )
    }
}
