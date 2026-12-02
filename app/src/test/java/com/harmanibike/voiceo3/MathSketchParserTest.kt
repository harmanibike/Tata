package com.harmanibike.voiceo3

import org.junit.Assert.*
import org.junit.Test

class MathSketchParserTest {
    @Test fun parsesLinearFunction() {
        val result = MathSketchParser.parseRequest("Gambarkan grafik y = 2x + 3")!!
        assertEquals(MathSketchParser.Kind.FUNCTION, result.kind)
        assertEquals(2.0, result.b, 0.001)
        assertEquals(3.0, result.c, 0.001)
    }
    @Test fun parsesQuadraticFunction() {
        val result = MathSketchParser.parseRequest("gambar grafik y = x²")!!
        assertEquals(1.0, result.a, 0.001)
    }
    @Test fun parsesBasicShapes() {
        assertEquals(MathSketchParser.Kind.TRIANGLE, MathSketchParser.parseRequest("gambar segitiga")!!.kind)
        assertEquals(MathSketchParser.Kind.CIRCLE, MathSketchParser.parseRequest("sketsa lingkaran")!!.kind)
        assertEquals(MathSketchParser.Kind.SQUARE, MathSketchParser.parseRequest("gambar persegi")!!.kind)
    }
    @Test fun parsesRectangleBeforeSquare() {
        assertEquals(MathSketchParser.Kind.RECTANGLE, MathSketchParser.parseRequest("gambar persegi panjang")!!.kind)
        assertEquals(MathSketchParser.Kind.RECTANGLE, MathSketchParser.parseRequest("buat sketsa rectangle")!!.kind)
    }
    @Test fun parsesCommonQuadrilaterals() {
        assertEquals(MathSketchParser.Kind.PARALLELOGRAM, MathSketchParser.parseRequest("gambar jajar genjang")!!.kind)
        assertEquals(MathSketchParser.Kind.TRAPEZOID, MathSketchParser.parseRequest("buat sketsa trapesium")!!.kind)
        assertEquals(MathSketchParser.Kind.RHOMBUS, MathSketchParser.parseRequest("gambar belah ketupat")!!.kind)
    }
    @Test fun ignoresOrdinaryQuestions() {
        assertNull(MathSketchParser.parseRequest("berapa hasil 2 + 3"))
    }
}
