package com.harmanibike.voiceo3

import org.json.JSONArray
import org.json.JSONObject
import java.security.MessageDigest

/**
 * Explicit, local-only staging export. It is NOT a training corpus.
 * Every exported row still needs independent source, privacy, quality and license review.
 */
object LearningTrainingCandidateExport {
    const val FORMAT = "tata-training-candidates"
    const val SCHEMA_VERSION = 1
    const val MAX_RECORDS = 5000

    data class Preview(
        val eligibleCount: Int,
        val excludedCount: Int,
        val json: String
    )

    fun encode(records: List<LearningRecord>, exportedAt: Long = System.currentTimeMillis()): Preview {
        require(records.size <= MAX_RECORDS) { "Maksimal $MAX_RECORDS catatan per ekspor." }
        require(exportedAt > 0L) { "Waktu ekspor tidak valid." }
        val eligible = records.filter {
            it.trainingConsent &&
                LearningTrainingConsentPolicy.canGrant(it.status) &&
                it.trainingConsentAt > 0L &&
                it.question.isNotBlank() &&
                it.correction.isNotBlank()
        }
        val rows = JSONArray()
        eligible.forEach { record ->
            rows.put(JSONObject()
                .put("candidateId", fingerprint(record.question, record.correction))
                .put("question", record.question)
                .put("correction", record.correction)
                .put("source_note", record.source)
                .put("record_status", record.status)
                .put("created_at", record.createdAt)
                .put("training_consent", "granted")
                .put("training_consent_at", record.trainingConsentAt)
                .put("privacy_review", "pending")
                .put("quality_review", "pending")
                .put("split", "unassigned")
                .put("source_metadata_complete", false)
            )
        }
        val payload = rows.toString()
        val json = JSONObject()
            .put("format", FORMAT)
            .put("schemaVersion", SCHEMA_VERSION)
            .put("exportedAt", exportedAt)
            .put("candidateCount", eligible.size)
            .put("excludedCount", records.size - eligible.size)
            .put("payloadSha256", sha256(payload))
            .put("candidates", rows)
            .put("training_started", false)
            .put("note", "Kandidat lokal; belum menjadi korpus training. Wajib lengkapi register sumber dan lolos pemeriksaan privasi, kualitas, lisensi, serta persetujuan sebelum dipakai.")
            .toString(2)
        return Preview(eligible.size, records.size - eligible.size, json)
    }

    private fun fingerprint(question: String, correction: String): String =
        sha256(question.trim().lowercase().replace(Regex("\\s+"), " ") +
            "\u0000" + correction.trim().lowercase().replace(Regex("\\s+"), " "))

    private fun sha256(value: String): String {
        val bytes = MessageDigest.getInstance("SHA-256").digest(value.toByteArray(Charsets.UTF_8))
        return bytes.joinToString("") { "%02x".format(it.toInt() and 0xff) }
    }
}
