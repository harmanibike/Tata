package com.harmanibike.voiceo3

import org.junit.Assert.assertEquals
import org.junit.Test

class TataSpeechTextNormalizerTest {
    @Test
    fun readsTriangleAreaFormulaNaturallyInIndonesian() {
        assertEquals(
            "luas sama dengan setengah dikali alas dikali tinggi",
            TataSpeechTextNormalizer.normalize("L = 1/2 × a × t")
        )
    }

    @Test
    fun readsAsteriskAsMultiplicationRatherThanItsSymbolName() {
        assertEquals(
            "2 dikali 3 sama dengan 6",
            TataSpeechTextNormalizer.normalize("2 * 3 = 6")
        )
    }

    @Test
    fun readsOtherCommonMathSymbols() {
        assertEquals(
            "8 dibagi 2 ditambah 3 sama dengan 7",
            TataSpeechTextNormalizer.normalize("8 ÷ 2 + 3 = 7")
        )
        assertEquals(
            "x kuadrat dikurangi 4 sama dengan 0",
            TataSpeechTextNormalizer.normalize("x² − 4 = 0")
        )
    }

    @Test
    fun leavesOrdinaryIndonesianTextUntouched() {
        val input = "Rumus luas segitiga adalah setengah kali alas kali tinggi."
        assertEquals(input, TataSpeechTextNormalizer.normalize(input))
    }
}
