package com.harmanibike.voiceo3

import org.junit.Assert.*
import org.junit.Test

class QuestionUnderstandingEngineTest {
    private val engine = QuestionUnderstandingEngine()

    @Test fun identifiesIntentAndImportantNumbers() {
        val result = engine.analyze("Berapa 25 persen dari 200?")
        assertEquals(QuestionUnderstandingEngine.Intent.PERCENTAGE, result.intent)
        assertTrue(result.importantInformation.containsAll(listOf("25", "200", "persen")))
        assertTrue(result.suggestedMethod.contains("nilai dasar"))
        assertTrue(result.confidence >= 0.8)
    }

    @Test fun distinguishesGeometryAndUnitConversion() {
        assertEquals(QuestionUnderstandingEngine.Intent.GEOMETRY,
            engine.analyze("Hitung luas persegi dengan sisi 4 cm").intent)
        assertEquals(QuestionUnderstandingEngine.Intent.UNIT_CONVERSION,
            engine.analyze("Ubah 2 km ke meter").intent)
    }

    @Test fun asksForClarificationWhenFollowUpHasNoReliableContext() {
        val result = engine.analyze("Contohnya bagaimana?")
        assertEquals(QuestionUnderstandingEngine.Intent.FOLLOW_UP, result.intent)
        assertNotNull(result.clarification)
        assertTrue(result.confidence < 0.5)
    }

    @Test fun admitsUnclearShortInputAndDoesNotGuess() {
        val result = engine.analyze("itu")
        assertEquals(QuestionUnderstandingEngine.Intent.UNCLEAR, result.intent)
        assertNotNull(result.clarification)
        assertEquals(0.35, result.confidence, 0.0)
    }

    @Test fun doesNotRequestClarificationForClearFactualQuestion() {
        val result = engine.analyze("Apa itu fotosintesis?")
        assertEquals(QuestionUnderstandingEngine.Intent.FACTUAL_QUESTION, result.intent)
        assertNull(result.clarification)
    }

    @Test fun sanityCheckRejectsEmptyAndNonFiniteAnswers() {
        assertFalse(engine.isAnswerSane(null))
        assertFalse(engine.isAnswerSane("Hasilnya NaN"))
        assertFalse(engine.isAnswerSane("Infinity"))
        assertTrue(engine.isAnswerSane("Hasilnya 50"))
        assertTrue(engine.isAnswerSane("Rencananya perlu diperiksa dari kiri ke kanan."))
    }

    @Test fun exposesReasoningChecklist() {
        val result = engine.analyze("Hitung 8 tambah 5")
        assertEquals(5, result.reasoningSteps.size)
        assertTrue(result.reasoningSteps.last().contains("Periksa"))
    }
}
