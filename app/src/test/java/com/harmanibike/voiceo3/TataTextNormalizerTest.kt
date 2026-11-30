package com.harmanibike.voiceo3

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class TataTextNormalizerTest {
    @Test
    fun correctsCommonIndonesianTypos() {
        val result = TataTextNormalizer.normalize("Kenpa motor susah idup?")
        assertEquals("Kenapa motor susah hidup?", result.normalized)
        assertTrue(result.changed)
        assertEquals(listOf("Kenpa" to "kenapa", "idup" to "hidup"), result.corrections)
    }

    @Test
    fun correctsTechnicalTermsWithOneUnambiguousEdit() {
        assertEquals(
            "Apa fungsi alternator?",
            TataTextNormalizer.normalize("Apa pungsi alternatr?").normalized
        )
    }

    @Test
    fun normalizesCommonConversationalIndonesian() {
        assertEquals(
            "Bagaimana kalau motor tidak bisa hidup?",
            TataTextNormalizer.normalize("Gimana kalo motor nggak bisa hidup?").normalized
        )
        assertEquals(
            "Saya sudah bilang tadi, tapi belum selesai banget.",
            TataTextNormalizer.normalize("Saya udah bilang tadi, tp belum selesai bgt.").normalized
        )
    }

    @Test
    fun doesNotExpandAmbiguousAbbreviations() {
        val input = "Km 12, kode SY-DR"
        assertEquals(input, TataTextNormalizer.normalize(input).normalized)
    }

    @Test
    fun preservesUnknownWordsAndPotentiallyAmbiguousTypos() {
        val input = "Bagaimana memperbaiki komponen xzqtr?"
        val result = TataTextNormalizer.normalize(input)
        assertEquals(input, result.normalized)
        assertFalse(result.changed)
    }

    @Test
    fun keepsPunctuationAndDoesNotChangeNumbersOrCodes() {
        val input = "Aki 12V, kode AB-123!"
        assertEquals(input, TataTextNormalizer.normalize(input).normalized)
    }

    @Test
    fun handlesBlankInput() {
        val result = TataTextNormalizer.normalize("  ")
        assertEquals("  ", result.normalized)
        assertFalse(result.changed)
    }
}
