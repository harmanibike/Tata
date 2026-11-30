package com.harmanibike.voiceo3

import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class LearningTrainingCandidateExportTest {
    private fun record(
        id: Long,
        status: String,
        consent: Boolean,
        consentAt: Long = if (consent) 1234L else 0L
    ) = LearningRecord(
        id = id,
        question = "Pertanyaan contoh",
        correction = "Jawaban contoh",
        source = "Catatan sumber",
        status = status,
        createdAt = 1000L + id,
        trainingConsent = consent,
        trainingConsentAt = consentAt
    )

    @Test
    fun exportsOnlyConsentedRecordsInEligibleStatuses() {
        val preview = LearningTrainingCandidateExport.encode(listOf(
            record(1, "diterima", true),
            record(2, "diterapkan", true),
            record(3, "sudah_diuji", true),
            record(4, "perlu_ditinjau", true),
            record(5, "ditolak", true),
            record(6, "diterima", false),
            record(7, "diterima", true, consentAt = 0L)
        ), exportedAt = 5000L)

        val root = JSONObject(preview.json)
        val candidates = root.getJSONArray("candidates")
        assertEquals(3, preview.eligibleCount)
        assertEquals(4, preview.excludedCount)
        assertEquals(3, candidates.length())
        assertEquals("tata-training-candidates", root.getString("format"))
        assertFalse(root.getBoolean("training_started"))
        for (index in 0 until candidates.length()) {
            val item = candidates.getJSONObject(index)
            assertEquals("granted", item.getString("training_consent"))
            assertEquals("pending", item.getString("privacy_review"))
            assertEquals("pending", item.getString("quality_review"))
            assertEquals("unassigned", item.getString("split"))
            assertFalse(item.getBoolean("source_metadata_complete"))
        }
    }

    @Test
    fun neverExportsLocalDatabaseIdsOrDeviceIdentifiers() {
        val json = LearningTrainingCandidateExport.encode(
            listOf(record(987654321L, "diterima", true)), exportedAt = 5000L
        ).json
        assertFalse(json.contains("987654321"))
        assertFalse(json.contains("android_id"))
        assertFalse(json.contains("device_id"))
        assertTrue(json.contains("candidateId"))
    }

    @Test(expected = IllegalArgumentException::class)
    fun refusesOversizedCandidateSet() {
        LearningTrainingCandidateExport.encode(
            List(LearningTrainingCandidateExport.MAX_RECORDS + 1) {
                record(it.toLong(), "diterima", true)
            }
        )
    }
}
