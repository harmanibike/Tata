package com.harmanibike.voiceo3

import org.junit.Assert.assertTrue
import org.junit.Test

class MathAnswerFormatterTest {
    private val formatter = MathAnswerFormatter()

    @Test fun formatsFiveSectionsInRequiredOrder() {
        val answer = formatter.format(
            "Ani punya 20 kelereng dan memberikan 3. Berapa sisanya?",
            "Langkah hitung: 20 − 3 = 17.\nPemeriksaan: 17 + 3 = 20.\nJawaban akhir: 17."
        )
        val sections = listOf(
            "1. DIKETAHUI",
            "2. DITANYA",
            "3. LANGKAH-LANGKAH",
            "4. PENJELASAN",
            "5. JAWABAN AKHIR"
        )
        val positions = sections.map { answer.indexOf(it) }
        assertTrue(positions.all { it >= 0 })
        assertTrue(positions.zipWithNext().all { it.first < it.second })
        assertTrue(answer.contains("5. JAWABAN AKHIR\n17."))
    }

    @Test fun extractsDirectCalculatorResult() {
        val answer = formatter.format("125 + 25=", "Hasil perhitungannya adalah 150.")
        assertTrue(answer.contains("5. JAWABAN AKHIR\n150."))
    }
}
