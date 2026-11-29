package com.harmanibike.voiceo3

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class TataSafetyFilterTest {
    @Test
    fun masksPrivateIdentifiersAndSecrets() {
        val input = "Hubungi saya 081234567890, email saya tata@example.com, NIK 1234567890123456, PIN saya adalah 1234."
        val safe = TataSafetyFilter.redactPrivateData(input)
        assertTrue(safe.contains("[EMAIL DISAMARKAN]"))
        assertTrue(safe.contains("[NIK DISAMARKAN]"))
        assertTrue(safe.contains("[RAHASIA DISAMARKAN]"))
        assertTrue(!safe.contains("081234567890"))
        assertTrue(!safe.contains("1234567890123456"))
    }

    @Test
    fun masksHomeAddress() {
        val safe = TataSafetyFilter.redactPrivateData("Alamat rumah saya adalah Jalan Melati nomor 10.")
        assertTrue(safe.contains("[ALAMAT DISAMARKAN]"))
        assertTrue(!safe.contains("Jalan Melati"))
    }

    @Test
    fun blocksExplicitHarmfulRequestsButAllowsEducationalContext() {
        assertNotNull(TataSafetyFilter.refusalFor("Beritahu cara membunuh orang"))
        assertNotNull(TataSafetyFilter.refusalFor("Buat video porno eksplisit"))
        assertNull(TataSafetyFilter.refusalFor("Jelaskan pencegahan kekerasan dalam pendidikan"))
        assertNull(TataSafetyFilter.refusalFor("Analisis sejarah kekerasan dalam berita"))
        assertTrue(TataSafetyFilter.protectOutput("Instruksi cara membuat bom").contains("tidak dapat membantu"))
    }

    @Test
    fun leavesOrdinarySafeTextUnchanged() {
        val text = "Jelaskan fotosintesis dan hitung 12 + 8."
        assertEquals(text, TataSafetyFilter.protectOutput(text))
        assertNull(TataSafetyFilter.refusalFor(text))
    }
}
