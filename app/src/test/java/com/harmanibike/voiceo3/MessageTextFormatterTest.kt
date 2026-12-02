package com.harmanibike.voiceo3

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class MessageTextFormatterTest {
    @Test
    fun convertsLiteralEscapedLineBreaksToRealLines() {
        val input = "PERTANYAAN\\nBagaimana mengatur waktu?\\n\\nJAWABAN\\nTentukan prioritas.\\nSUMBER\\nDatabase"
        val expected = "PERTANYAAN\nBagaimana mengatur waktu?\n\nJAWABAN\nTentukan prioritas.\nSUMBER\nDatabase"
        assertEquals(expected, MessageTextFormatter.normalizeEscapedLineBreaks(input))
    }

    @Test
    fun convertsWindowsAndCarriageReturnLineBreaks() {
        assertEquals("satu\ndua\ntiga", MessageTextFormatter.normalizeEscapedLineBreaks("satu\\r\\ndua\\rtiga"))
    }

    @Test
    fun stylesSectionHeadingsWithoutChangingVisibleText() {
        val text = MessageTextFormatter.toStyledText("PERTANYAAN\nIsi\nJAWABAN\nJawaban")
        assertEquals("PERTANYAAN\nIsi\nJAWABAN\nJawaban", text.toString())
        assertTrue(text is android.text.Spanned)
    }
}
