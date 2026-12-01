package com.harmanibike.voiceo3

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class MathAnswerFormatterTest {
    private val formatter = MathAnswerFormatter()

    @Test fun simpleMultiplicationUsesRepeatedAdditionWithoutNumberedTemplate() {
        val answer = formatter.format("5x5", "Hasil perhitungannya adalah 25.")
        assertTrue(answer.contains("5 × 5"))
        assertTrue(answer.contains("5 + 5 + 5 + 5 + 5 = 25"))
        assertTrue(answer.contains("Jadi, hasilnya 25."))
        assertFalse(Regex("(?m)^\\s*\\d+[.)]\\s").containsMatchIn(answer))
        assertFalse(answer.contains("DIKETAHUI"))
        assertFalse(answer.contains("DITANYA"))
        assertFalse(answer.contains("JAWABAN AKHIR"))
    }

    @Test fun preservesUsefulSpecialistStepsWithoutNumberedHeadings() {
        val answer = formatter.format(
            "Ani punya 20 kelereng dan memberikan 3. Berapa sisanya?",
            "Langkah hitung: 20 − 3 = 17.\nPemeriksaan: 17 + 3 = 20.\nJawaban akhir: 17."
        )
        assertTrue(answer.contains("20 − 3 = 17"))
        assertTrue(answer.contains("17 + 3 = 20"))
        assertTrue(answer.contains("17"))
        assertFalse(answer.contains("1. DIKETAHUI"))
        assertFalse(answer.contains("5. JAWABAN AKHIR"))
    }

    @Test fun teachesAdditionSubtractionAndDivisionWithAReasonAndPractice() {
        val addition = formatter.format("8 + 3", "Hasil perhitungannya adalah 11.")
        assertTrue(addition.contains("menggabungkan dua kelompok"))
        assertTrue(addition.contains("8 + 3 = 11"))
        assertTrue(addition.contains("Coba latihan"))

        val subtraction = formatter.format("8 - 3", "Hasil perhitungannya adalah 5.")
        assertTrue(subtraction.contains("mengambil sebagian"))
        assertTrue(subtraction.contains("8 − 3 = 5"))
        assertTrue(subtraction.contains("Pemeriksaan"))

        val division = formatter.format("20 / 5", "Hasil perhitungannya adalah 4.")
        assertTrue(division.contains("membagi benda sama banyak"))
        assertTrue(division.contains("5 × 4 = 20"))
        assertTrue(division.contains("Coba latihan"))
    }

    @Test fun keepsOtherDirectCalculatorAnswersConcise() {
        val answer = formatter.format("125 + 25=", "Hasil perhitungannya adalah 150.")
        assertTrue(answer.contains("150"))
        assertFalse(answer.contains("DIKETAHUI"))
    }
}
