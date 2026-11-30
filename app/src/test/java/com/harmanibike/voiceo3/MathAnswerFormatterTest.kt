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

    @Test fun detectsElementaryStyleForSimpleStoryProblem() {
        val answer = formatter.format(
            "Ani punya 5 apel lalu membeli 2 lagi. Berapa jumlah apel?",
            "Langkah hitung: 5 + 2 = 7.\nJawaban: 7."
        )
        assertTrue(answer.contains("Kita kerjakan satu langkah demi satu langkah"))
    }

    @Test fun detectsJuniorHighStyleForPercentage() {
        val answer = formatter.format(
            "Berapa 25% dari 200?",
            "25% = 25/100.\n25/100 × 200 = 50.\nJawaban: 50."
        )
        assertTrue(answer.contains("Persentase menyatakan per seratus"))
    }

    @Test fun supportsExplicitSeniorHighStyle() {
        val answer = formatter.format(
            "Selesaikan 2x + 4 = 10",
            "Kurangi kedua ruas dengan 4.\n2x = 6.\nJawaban: x = 3.",
            MathAnswerFormatter.Level.SMA
        )
        assertTrue(answer.contains("Persamaan ekuivalen dipertahankan"))
        assertTrue(answer.contains("x = 3."))
    }

    @Test fun geometryFormulaIsNotMisclassifiedAsAlgebra() {
        val answer = formatter.format(
            "Luas persegi sisi 5 cm",
            "Rumus: L = s × s.\\nSubstitusi: 5 × 5.\\nJawaban: 25 cm²."
        )
        assertTrue(answer.contains("Bangun datar dan bangun ruang punya rumus berbeda"))
    }

    @Test fun ditanyaRecognizesConversionInstruction() {
        val answer = formatter.format("Ubah 0,75 menjadi pecahan", "0,75 = 3/4.\nJawaban: 3/4.")
        assertTrue(answer.contains("ubah 0,75 menjadi pecahan"))
    }
}
