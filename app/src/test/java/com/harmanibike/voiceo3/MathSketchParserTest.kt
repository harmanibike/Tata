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
    @Test fun parsesOvalAndEllipse() {
        assertEquals(MathSketchParser.Kind.OVAL, MathSketchParser.parseRequest("gambar oval")!!.kind)
        assertEquals(MathSketchParser.Kind.OVAL, MathSketchParser.parseRequest("buat sketsa elips")!!.kind)
    }
    @Test fun parsesNumericPolygonSideCounts() {
        for (sides in listOf(5, 6, 7, 8, 9, 10, 12, 20, 32)) {
            val result = MathSketchParser.parseRequest("gambar segi banyak $sides")!!
            assertEquals(MathSketchParser.Kind.POLYGON, result.kind)
            assertEquals(sides.toDouble(), result.a, 0.001)
        }
    }
    @Test fun defaultsUnspecifiedPolygonToPentagonAndRejectsUnsupportedCounts() {
        assertEquals(5.0, MathSketchParser.parseRequest("gambar segi banyak")!!.a, 0.001)
        assertNull(MathSketchParser.parseRequest("gambar segi banyak 40"))
    }
    @Test fun parsesNamedPolygons() {
        assertEquals(5.0, MathSketchParser.parseRequest("gambar segi lima")!!.a, 0.001)
        assertEquals(6.0, MathSketchParser.parseRequest("gambar segi enam")!!.a, 0.001)
        assertEquals(8.0, MathSketchParser.parseRequest("gambar segi delapan")!!.a, 0.001)
        assertEquals(9.0, MathSketchParser.parseRequest("gambar segi sembilan")!!.a, 0.001)
    }
    @Test fun formulaQuestionsAreNotMisreadAsSketchRequests() {
        assertNull(MathSketchParser.parseRequest("Rumus lingkaran"))
        assertNull(MathSketchParser.parseRequest("Berapa luas persegi"))
        assertNull(MathSketchParser.parseRequest("Apa itu lingkaran?"))
        assertEquals(MathSketchParser.Kind.CIRCLE, MathSketchParser.parseRequest("Gambar lingkaran")!!.kind)
    }
    @Test fun ignoresOrdinaryQuestions() {
        assertNull(MathSketchParser.parseRequest("berapa hasil 2 + 3"))
    }
}
