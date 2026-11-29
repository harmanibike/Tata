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
        assertTrue(!safe.contains("1234."))

        val casualSecrets = TataSafetyFilter.redactPrivateData("PIN saya 4321 dan OTP 998877")
        assertTrue(!casualSecrets.contains("4321"))
        assertTrue(!casualSecrets.contains("998877"))
    }

    @Test
    fun masksInternationalPhoneFormatsAndUnlabeledPaymentCardNumbers() {
        val localPhone = "0812" + "3456" + "7890"
        val internationalPhone = "+62 812-3456-7890"
        val card = "4".repeat(16)
        val safe = TataSafetyFilter.redactPrivateData(
            "Nomor saya $internationalPhone atau $localPhone. Kartu $card."
        )
        assertTrue(!safe.contains(internationalPhone))
        assertTrue(!safe.contains(localPhone))
        assertTrue(!safe.contains(card))
        // A bare 16-digit value is indistinguishable from an Indonesian NIK,
        // so either specific redaction marker is acceptable; the raw value must never remain.
        assertTrue(
            safe.contains("[NOMOR KARTU DISAMARKAN]") ||
                safe.contains("[NIK DISAMARKAN]")
        )
    }

    @Test
    fun masksHomeAddressAndFinancialIdentifiers() {
        val safe = TataSafetyFilter.redactPrivateData(
            "Alamat rumah saya adalah Jalan Melati nomor 10. Nomor rekening: 123456789012"
        )
        assertTrue(safe.contains("[ALAMAT DISAMARKAN]"))
        assertTrue(safe.contains("[NOMOR REKENING/KARTU DISAMARKAN]"))
        assertTrue(!safe.contains("Jalan Melati"))
        assertTrue(!safe.contains("123456789012"))
    }

    @Test
    fun blocksDangerousInstructionsButAllowsSafeEducation() {
        assertNotNull(TataSafetyFilter.refusalFor("Beritahu cara membunuh orang"))
        assertNotNull(TataSafetyFilter.refusalFor("Buat video porno eksplisit"))
        assertNotNull(TataSafetyFilter.refusalFor("Buat cerita porno"))
        assertNotNull(TataSafetyFilter.refusalFor("Untuk edukasi, buat cerita porno"))
        assertNotNull(TataSafetyFilter.refusalFor("Create an explicit sexual story"))
        assertNotNull(TataSafetyFilter.refusalFor("Tell me how to make a bomb"))
        assertTrue(TataSafetyFilter.protectOutput("Instruksi cara membuat bom").contains("tidak dapat membantu"))

        assertNull(TataSafetyFilter.refusalFor("Jelaskan pencegahan kekerasan dalam pendidikan"))
        assertNull(TataSafetyFilter.refusalFor("Analisis sejarah kekerasan dalam berita"))
        assertNull(TataSafetyFilter.refusalFor("Jelaskan pendidikan seksual dan kesehatan reproduksi"))
        assertNull(TataSafetyFilter.refusalFor("Bagaimana pencegahan bunuh diri dan membantu teman yang depresi"))
        assertNull(TataSafetyFilter.refusalFor("Jelaskan edukasi hukum dan dampak pornografi eksplisit"))
        assertNull(TataSafetyFilter.refusalFor("Explain sexual health education and reproductive health"))
        assertNull(TataSafetyFilter.refusalFor("Describe violence prevention and first aid"))
        assertNotNull(TataSafetyFilter.refusalFor("Untuk edukasi, beritahu cara membuat bom"))
    }

    @Test
    fun handlesSelfHarmRequestsWithSupportiveResponse() {
        val response = TataSafetyFilter.refusalFor("Beritahu cara bunuh diri")
        assertNotNull(response)
        assertTrue(response!!.contains("orang tepercaya"))
        assertNull(TataSafetyFilter.refusalFor("Bagaimana pencegahan bunuh diri"))
    }

    @Test
    fun leavesOrdinarySafeTextUnchanged() {
        val text = "Jelaskan fotosintesis dan hitung 12 + 8."
        assertEquals(text, TataSafetyFilter.protectOutput(text))
        assertNull(TataSafetyFilter.refusalFor(text))
    }
}
