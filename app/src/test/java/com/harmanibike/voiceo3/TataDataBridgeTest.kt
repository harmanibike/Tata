package com.harmanibike.voiceo3

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class TataDataBridgeTest {
    @Test
    fun roundTripsKnowledgeAndLearningLabTogether() {
        val knowledge = listOf(
            KnowledgeEntry("Apa ibu kota Indonesia?", listOf("ibu kota", "indonesia"), "Nusantara", "manual")
        )
        val learning = listOf(
            LearningRecord(1, "Apa itu AI?", "AI adalah kecerdasan buatan.", "uji", "perlu_ditinjau", 1_700_000_000_000L)
        )

        val decoded = TataDataBridge.decode(TataDataBridge.encode(knowledge, learning))

        assertTrue(TataDataBridge.isBackup(TataDataBridge.encode(knowledge, learning)))
        assertEquals(1, decoded.knowledgeCount)
        assertEquals("Apa ibu kota Indonesia?", org.json.JSONArray(decoded.knowledgeJson).getJSONObject(0).getString("question"))
        assertEquals(1, decoded.learningRecords.size)
        assertEquals("AI adalah kecerdasan buatan.", decoded.learningRecords.single().correction)
    }

    @Test
    fun rejectsUnsupportedBackupVersion() {
        val invalid = org.json.JSONObject()
            .put("format", TataDataBridge.FORMAT)
            .put("schemaVersion", 99)
            .put("exportedAt", System.currentTimeMillis())
            .put("knowledge", org.json.JSONArray())
            .put("learningLab", org.json.JSONObject())
            .toString()

        val result = runCatching { TataDataBridge.decode(invalid) }
        assertTrue(result.isFailure)
    }
}
