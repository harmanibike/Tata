package com.harmanibike.voiceo3

import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class GeometryMeasurementEngineTest {
    private val engine = GeometryMeasurementEngine()

    @Test fun calculatesSquareAreaAndPerimeter() {
        assertTrue(engine.solve("Luas persegi sisi 5 cm")!!.contains("Jawaban: 25 cm²"))
        assertTrue(engine.solve("Keliling persegi dengan sisi 5 cm")!!.contains("Jawaban: 20 cm"))
    }

    @Test fun calculatesRectangleAreaAndPerimeter() {
        assertTrue(engine.solve("Luas persegi panjang panjang 8 cm lebar 3 cm")!!.contains("Jawaban: 24 cm²"))
        assertTrue(engine.solve("Keliling persegi panjang panjang 8 cm lebar 3 cm")!!.contains("Jawaban: 22 cm"))
    }

    @Test fun treatsLengthAndWidthAsRectangleEvenWhenUserSaysPersegi() {
        val answer = engine.solve("Luas persegi dari panjang 10 dan lebar 5 adalah")
        assertNotNull(answer)
        assertTrue(answer!!.contains("dihitung sebagai persegi panjang"))
        assertTrue(answer.contains("panjang = 10 satuan, lebar = 5 satuan"))
        assertTrue(answer.contains("Jawaban: 50 satuan²"))
    }

    @Test fun calculatesTriangleArea() {
        assertTrue(engine.solve("Luas segitiga alas 10 cm tinggi 6 cm")!!.contains("Jawaban: 30 cm²"))
    }

    @Test fun calculatesCircleWithApproximationNote() {
        val answer = engine.solve("Luas lingkaran jari-jari 7 cm")
        assertNotNull(answer)
        assertTrue(answer!!.contains("π ≈ 3,14159265"))
        assertTrue(answer.contains("cm²"))
    }

    @Test fun calculatesCircleAreaFromDiameter() {
        val answer = engine.solve("Jika sebuah lingkaran berdiameter 28 cm maka luasnya")
        assertNotNull(answer)
        assertTrue(answer!!.contains("diameter = 28 cm, jari-jari = 14 cm"))
        assertTrue(answer.contains("π × 14 × 14"))
        assertTrue(answer.contains("Jawaban: 615,7521601 cm²"))
    }

    @Test fun calculatesCubeAndCuboidVolume() {
        assertTrue(engine.solve("Volume kubus sisi 3 cm")!!.contains("Jawaban: 27 cm³"))
        assertTrue(engine.solve("Volume balok panjang 4 cm lebar 3 cm tinggi 2 cm")!!.contains("Jawaban: 24 cm³"))
    }

    @Test fun rejectsMissingDimensionsAndUnsupportedTasks() {
        assertNull(engine.solve("Luas persegi panjang panjang 8 cm"))
        assertNull(engine.solve("Volume segitiga alas 4 tinggi 5"))
        assertNull(engine.solve("Luas kubus sisi 3 cm"))
        assertNull(engine.solve("Luas persegi sisi 0 cm"))
        assertNull(engine.solve("Luas persegi panjang panjang 2 m lebar 30 cm"))
    }
}
