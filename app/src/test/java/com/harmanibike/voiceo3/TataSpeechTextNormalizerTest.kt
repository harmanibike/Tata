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
    fun readsComparisonOperatorsInIndonesian() {
        assertEquals(
            "x lebih besar atau sama dengan 2",
            TataSpeechTextNormalizer.normalize("x ≥ 2")
        )
        assertEquals(
            "3 lebih kecil atau sama dengan 5",
            TataSpeechTextNormalizer.normalize("3 <= 5")
        )
        assertEquals(
            "x tidak sama dengan 0",
            TataSpeechTextNormalizer.normalize("x != 0")
        )
        assertEquals(
            "hasil kira-kira sama dengan 3,14",
            TataSpeechTextNormalizer.normalize("hasil ≈ 3,14")
        )
    }

    @Test
    fun readsPowersAndPercentAsIndonesianWords() {
        assertEquals(
            "2 pangkat 4 sama dengan 16",
            TataSpeechTextNormalizer.normalize("2^4 = 16")
        )
        assertEquals(
            "diskon 25 persen",
            TataSpeechTextNormalizer.normalize("diskon 25%")
        )
    }

    @Test
    fun leavesOrdinaryIndonesianTextUntouched() {
        val input = "Rumus luas segitiga adalah setengah kali alas kali tinggi."
        assertEquals(input, TataSpeechTextNormalizer.normalize(input))
    }

    @Test
    fun removesMarkdownBoldMarkersWithoutSpeakingAsterisks() {
        assertEquals(
            "Hasil perhitungan\\n\\nSoal:\\n10 dibagi 3\\n\\nLangkah penyelesaian:",
            TataSpeechTextNormalizer.normalize("**Hasil perhitungan**\\n\\nSoal:\\n**10/3**\\n\\n**Langkah penyelesaian:**")
        )
    }

    @Test
    fun removesItalicAndUnderscoreFormatting() {
        assertEquals(
            "Judul penting dan nama produk",
            TataSpeechTextNormalizer.normalize("*Judul penting* dan nama_produk")
        )
    }

    @Test
    fun keepsAsteriskMultiplicationAsAnOperator() {
        assertEquals(
            "2 dikali 3 sama dengan 6",
            TataSpeechTextNormalizer.normalize("2 * 3 = 6")
        )
    }

    @Test
    fun removesLeakedLatexEscapeSlashes() {
        assertEquals(
            "10 dibagi 3 sama dengan 3,33",
            TataSpeechTextNormalizer.normalize("\\\\10 / \\\\3 = \\\\3,33")
        )
    }
}
