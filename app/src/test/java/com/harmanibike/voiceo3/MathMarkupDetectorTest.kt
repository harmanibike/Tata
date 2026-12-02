package com.harmanibike.voiceo3

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class MathMarkupDetectorTest {
    @Test
    fun detectsInlineLatex() {
        assertTrue(MathMarkupDetector.containsMath("Hasilnya adalah \\(a^2+b^2=c^2\\)."))
        assertTrue(MathMarkupDetector.containsMath("Nilai $\\pi$ adalah konstanta."))
    }

    @Test
    fun detectsDisplayLatex() {
        assertTrue(MathMarkupDetector.containsMath("Rumus:\\n\\[\\frac{a}{b}\\]"))
        assertTrue(MathMarkupDetector.containsMath("$$\\sqrt{x^2+1}$$"))
    }

    @Test
    fun ignoresOrdinaryTextAndUnpairedDollar() {
        assertFalse(MathMarkupDetector.containsMath("Ini pesan biasa tanpa rumus."))
        assertFalse(MathMarkupDetector.containsMath("Harga 10 dolar dan simbol $ saja."))
    }
}
