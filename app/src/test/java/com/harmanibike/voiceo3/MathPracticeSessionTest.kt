package com.harmanibike.voiceo3

import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class MathPracticeSessionTest {
    @Test fun correctAnswerCompletesPractice() {
        val session = MathPracticeSession.fromTutorAnswer("Coba latihan: 5 × 6. Gunakan penjumlahan berulang.")!!
        val feedback = session.answer("30")!!
        assertTrue(feedback.contains("Betul"))
        assertTrue(session.isComplete)
        assertNull(session.answer("30"))
    }

    @Test fun wrongAnswersReceiveHintsBeforeTheAnswerIsShown() {
        val session = MathPracticeSession.fromTutorAnswer("Coba latihan: 5 × 6.")!!
        val first = session.answer("20")!!
        assertTrue(first.contains("penjumlahan berulang"))
        assertFalse(first.contains("Jawaban yang benar"))
        val second = session.answer("21")!!
        assertTrue(second.contains("5 + 5 + 5 + 5 + 5 + 5"))
        assertFalse(second.contains("Jawaban yang benar"))
        val third = session.answer("22")!!
        assertTrue(third.contains("Jawaban yang benar adalah 30"))
        assertTrue(session.isComplete)
    }

    @Test fun additionAndDivisionPromptsAreSupported() {
        val addition = MathPracticeSession.fromTutorAnswer("Coba latihan: 8 + 4. Berapa jumlahnya?")!!
        assertTrue(addition.answer("12")!!.contains("Betul"))

        val division = MathPracticeSession.fromTutorAnswer("Coba latihan: 20 / 5. Berapa hasilnya?")!!
        assertTrue(division.answer("4")!!.contains("Betul"))
    }

    @Test fun spokenIndonesianNumberAnswersAreAccepted() {
        val multiplication = MathPracticeSession.fromTutorAnswer("Coba latihan: 5 × 5.")!!
        assertTrue(multiplication.answer("dua puluh lima")!!.contains("Betul"))

        val teens = MathPracticeSession.fromTutorAnswer("Coba latihan: 7 + 5.")!!
        assertTrue(teens.answer("dua belas")!!.contains("Betul"))

        val hundreds = MathPracticeSession.fromTutorAnswer("Coba latihan: 50 × 2.")!!
        assertTrue(hundreds.answer("seratus")!!.contains("Betul"))

        val hundredsWithTens = MathPracticeSession.fromTutorAnswer("Coba latihan: 100 + 25.")!!
        assertTrue(hundredsWithTens.answer("seratus dua puluh lima")!!.contains("Betul"))

        val thousands = MathPracticeSession.fromTutorAnswer("Coba latihan: 500 + 500.")!!
        assertTrue(thousands.answer("seribu")!!.contains("Betul"))
    }

    @Test fun invalidOrUnsupportedPracticePromptsAreIgnored() {
        assertNull(MathPracticeSession.fromTutorAnswer("Coba latihan: pecahan 1/2."))
        val session = MathPracticeSession.fromTutorAnswer("Coba latihan: 7 - 3.")!!
        assertNull(session.answer("Saya belum tahu"))
        assertFalse(session.isComplete)
    }
}
