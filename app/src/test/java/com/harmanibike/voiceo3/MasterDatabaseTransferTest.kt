package com.harmanibike.voiceo3

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.json.JSONObject

class MasterDatabaseTransferTest {
    private val sample = listOf(
        MasterDatabaseTransferRecord(
            question = "Apa itu fotosintesis?",
            keywords = listOf("tumbuhan", "biologi"),
            answer = "Proses tumbuhan membuat makanan.",
            source = "Buku IPA",
            verificationStatus = MasterVerificationStatus.VERIFIED,
            verifiedBy = "Moderator A",
            verifiedAt = 1_765_000_000_000L,
            sourceUrl = "https://example.org/ipa"
        ),
        MasterDatabaseTransferRecord(
            question = "Apa itu ekosistem?",
            keywords = listOf("lingkungan"),
            answer = "Hubungan makhluk hidup dengan lingkungannya."
        )
    )

    @Test
    fun communityImportShowsOriginAndVerificationCounts() {
        val json = MasterDatabaseTransfer.encode(
            sample, MasterDatabaseOrigin.COMMUNITY, "Komunitas Belajar", "IPA Dasar",
            exportedAt = 1_765_000_000_000L
        )
        val preview = MasterDatabaseTransfer.decode(json)
        assertEquals("Database Komunitas", preview.displayOrigin)
        assertEquals("Komunitas Belajar", preview.publisherName)
        assertEquals(2, preview.records.size)
        assertEquals(1, preview.verifiedCount)
        assertEquals(1, preview.unverifiedCount)
        assertFalse(preview.publisherAuthenticityVerified)
    }

    @Test
    fun personalImportShowsPersonalOrigin() {
        val json = MasterDatabaseTransfer.encode(
            sample, MasterDatabaseOrigin.PERSONAL, "Pemilik", "Catatan Pribadi",
            exportedAt = 1_765_000_000_000L
        )
        assertEquals("Database Personal", MasterDatabaseTransfer.decode(json).displayOrigin)
    }

    @Test
    fun officialClaimIsNotTrustedWithoutTrustedSignatureVerifier() {
        val json = MasterDatabaseTransfer.encode(
            sample, MasterDatabaseOrigin.TATA_OFFICIAL, "Tata AI", "Master Resmi",
            signingKeyId = "tata-key-1",
            signature = "fake-signature",
            exportedAt = 1_765_000_000_000L
        )
        val preview = MasterDatabaseTransfer.decode(json)
        assertEquals("Klaim Tata AI Resmi · belum terverifikasi", preview.displayOrigin)
        assertFalse(preview.publisherAuthenticityVerified)
    }

    @Test
    fun officialSignatureRequiresTrustedVerifier() {
        val json = MasterDatabaseTransfer.encode(
            sample, MasterDatabaseOrigin.TATA_OFFICIAL, "Tata AI", "Master Resmi",
            signingKeyId = "tata-key-1",
            signature = "signature",
            exportedAt = 1_765_000_000_000L
        )
        val preview = MasterDatabaseTransfer.decode(json) { keyId, payload, signature ->
            keyId == "tata-key-1" && payload.isNotBlank() && signature == "signature"
        }
        assertTrue(preview.publisherAuthenticityVerified)
        assertEquals("Tata AI Resmi · penerbit terverifikasi", preview.displayOrigin)
    }

    @Test
    fun changedPayloadIsRejected() {
        val json = MasterDatabaseTransfer.encode(
            sample, MasterDatabaseOrigin.PERSONAL, "Pemilik", "Pribadi",
            exportedAt = 1_765_000_000_000L
        )
        val changed = JSONObject(json).put("records", org.json.JSONArray()).toString()
        val error = runCatching { MasterDatabaseTransfer.decode(changed) }.exceptionOrNull()
        assertTrue(error is IllegalArgumentException)
    }

    @Test
    fun duplicateQuestionsAreRejected() {
        val json = MasterDatabaseTransfer.encode(
            listOf(sample.first(), sample.first().copy(question = "  APA ITU FOTOSINTESIS? ")),
            MasterDatabaseOrigin.PERSONAL, "Pemilik", "Pribadi",
            exportedAt = 1_765_000_000_000L
        )
        val error = runCatching { MasterDatabaseTransfer.decode(json) }.exceptionOrNull()
        assertTrue(error is IllegalArgumentException)
    }
}
