package com.harmanibike.voiceo3

import org.junit.Assert.assertEquals
import org.junit.Test

class MessageTextFormatterTest {
    @Test
    fun convertsLiteralEscapedLineBreaksToRealLines() {
        val input = "PERTANYAAN\\\\nBagaimana mengatur waktu?\\\\n\\\\nJAWABAN\\\\nTentukan prioritas.\\\\nSUMBER\\\\nDatabase"
        val expected = "PERTANYAAN\\nBagaimana mengatur waktu?\\n\\nJAWABAN\\nTentukan prioritas.\\nSUMBER\\nDatabase"
        assertEquals(expected, MessageTextFormatter.normalizeEscapedLineBreaks(input))
    }

    @Test
    fun convertsWindowsAndCarriageReturnLineBreaks() {
        assertEquals("satu\\ndua\\ntiga", MessageTextFormatter.normalizeEscapedLineBreaks("satu\\\\r\\\\ndua\\\\rtiga"))
    }

    @Test
    fun findsSectionHeadingRangesWithoutAndroidRuntime() {
        val text = "PERTANYAAN\\nIsi\\nJAWABAN\\nJawaban\\nSUMBER"
        assertEquals(listOf(0..9, 14..21, 30..35), MessageTextFormatter.sectionHeadingRanges(text))
    }

    @Test
    fun ignoresHeadingWordsInsideSentences() {
        assertEquals(emptyList<IntRange>(), MessageTextFormatter.sectionHeadingRanges("Ini PERTANYAAN dan JAWABAN dalam kalimat."))
    }
}
