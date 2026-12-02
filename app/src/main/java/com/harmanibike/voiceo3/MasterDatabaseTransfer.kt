package com.harmanibike.voiceo3

import org.json.JSONArray
import org.json.JSONObject
import java.security.MessageDigest

enum class MasterDatabaseOrigin(val wireValue: String, val displayName: String) {
    TATA_OFFICIAL("tata_official", "Klaim Tata AI Resmi"),
    COMMUNITY("community", "Komunitas"),
    PERSONAL("personal", "Personal"),
    UNKNOWN("unknown", "Sumber tidak dikenal");

    companion object {
        fun fromWire(value: String): MasterDatabaseOrigin =
            entries.firstOrNull { it.wireValue == value } ?: UNKNOWN
    }
}

enum class MasterVerificationStatus(val wireValue: String) {
    VERIFIED("verified"),
    REVIEWED("reviewed"),
    UNVERIFIED("unverified"),
    REJECTED("rejected");

    companion object {
        fun fromWire(value: String): MasterVerificationStatus =
            entries.firstOrNull { it.wireValue == value } ?: UNVERIFIED
    }
}

data class MasterDatabaseTransferRecord(
    val question: String,
    val keywords: List<String>,
    val answer: String,
    val source: String = "",
    val category: String = "umum",
    val verificationStatus: MasterVerificationStatus = MasterVerificationStatus.UNVERIFIED,
    val verifiedBy: String = "",
    val verifiedAt: Long = 0L,
    val sourceUrl: String = ""
)

data class MasterDatabaseImportPreview(
    val declaredOrigin: MasterDatabaseOrigin,
    val displayOrigin: String,
    val publisherName: String,
    val databaseName: String,
    val records: List<MasterDatabaseTransferRecord>,
    val verifiedCount: Int,
    val reviewedCount: Int,
    val unverifiedCount: Int,
    val rejectedCount: Int,
    val integrityValid: Boolean,
    val publisherAuthenticityVerified: Boolean
)

/**
 * Portable Master Database format. The payload hash detects accidental damage;
 * it is NOT proof of publisher identity. Official status is granted only when
 * the caller validates the detached signature using a trusted Tata public key.
 */
object MasterDatabaseTransfer {
    const val FORMAT = "tata-master-database"
    const val SCHEMA_VERSION = 1
    const val MAX_RECORDS = 5000
    const val MAX_FILE_BYTES = 5 * 1024 * 1024

    fun encode(
        records: List<MasterDatabaseTransferRecord>,
        origin: MasterDatabaseOrigin,
        publisherName: String,
        databaseName: String,
        signingKeyId: String = "",
        signature: String = "",
        exportedAt: Long = System.currentTimeMillis()
    ): String {
        require(records.size <= MAX_RECORDS) { "Maksimal $MAX_RECORDS entri per file." }
        require(origin != MasterDatabaseOrigin.UNKNOWN) { "Asal database wajib dipilih." }
        require(publisherName.isNotBlank() && publisherName.length <= 120) { "Nama penerbit tidak valid." }
        require(databaseName.isNotBlank() && databaseName.length <= 120) { "Nama database tidak valid." }
        require(exportedAt > 0L) { "Waktu ekspor tidak valid." }
        val array = JSONArray()
        records.forEachIndexed { index, item ->
            require(item.question.isNotBlank() && item.answer.isNotBlank()) {
                "Pertanyaan dan jawaban entri ke-${index + 1} wajib diisi."
            }
            array.put(
                JSONObject()
                    .put("question", item.question.trim())
                    .put("keywords", JSONArray(item.keywords.map(String::trim).filter(String::isNotBlank)))
                    .put("answer", item.answer.trim())
                    .put("source", item.source.take(1000))
                    .put("category", item.category.ifBlank { "umum" }.take(120))
                    .put("verificationStatus", item.verificationStatus.wireValue)
                    .put("verifiedBy", item.verifiedBy.take(120))
                    .put("verifiedAt", item.verifiedAt)
                    .put("sourceUrl", item.sourceUrl.take(2000))
            )
        }
        val canonicalPayload = array.toString()
        val root = JSONObject()
            .put("format", FORMAT)
            .put("schemaVersion", SCHEMA_VERSION)
            .put("origin", origin.wireValue)
            .put("publisherName", publisherName.trim())
            .put("databaseName", databaseName.trim())
            .put("exportedAt", exportedAt)
            .put("recordCount", records.size)
            .put("payloadHash", sha256(canonicalPayload))
            .put("records", array)
        if (signingKeyId.isNotBlank() && signature.isNotBlank()) {
            root.put("signingKeyId", signingKeyId)
                .put("signature", signature)
        }
        val encoded = root.toString(2)
        require(encoded.toByteArray(Charsets.UTF_8).size <= MAX_FILE_BYTES) {
            "Ukuran database melebihi batas file."
        }
        return encoded
    }

    /**
     * signatureVerifier receives key id, canonical records JSON and detached signature.
     * Without a trusted verifier, a file claiming to be Tata AI Official is never
     * presented as authenticated official content.
     */
    fun decode(
        json: String,
        signatureVerifier: ((keyId: String, canonicalPayload: String, signature: String) -> Boolean)? = null
    ): MasterDatabaseImportPreview {
        require(json.toByteArray(Charsets.UTF_8).size <= MAX_FILE_BYTES) { "Ukuran file melebihi batas." }
        val root = JSONObject(json)
        require(root.optString("format") == FORMAT) { "Ini bukan Master Database Tata AI." }
        require(root.optInt("schemaVersion", -1) == SCHEMA_VERSION) { "Versi format Master Database tidak didukung." }
        val declaredOrigin = MasterDatabaseOrigin.fromWire(root.optString("origin"))
        require(declaredOrigin != MasterDatabaseOrigin.UNKNOWN) { "Asal database tidak dikenal." }
        val publisherName = root.optString("publisherName").trim()
        val databaseName = root.optString("databaseName").trim()
        require(publisherName.isNotBlank() && publisherName.length <= 120) { "Identitas penerbit tidak valid." }
        require(databaseName.isNotBlank() && databaseName.length <= 120) { "Nama database tidak valid." }
        val exportedAt = root.optLong("exportedAt", 0L)
        require(exportedAt > 0L && exportedAt <= System.currentTimeMillis() + 86_400_000L) {
            "Waktu ekspor tidak valid."
        }
        val array = root.optJSONArray("records") ?: throw IllegalArgumentException("Daftar pengetahuan tidak ditemukan.")
        require(array.length() <= MAX_RECORDS) { "Jumlah pengetahuan melebihi batas." }
        require(root.optInt("recordCount", -1) == array.length()) { "Jumlah pengetahuan tidak cocok." }
        val canonicalPayload = array.toString()
        require(root.optString("payloadHash") == sha256(canonicalPayload)) {
            "Pemeriksaan integritas gagal. File mungkin rusak atau telah diubah."
        }
        val records = mutableListOf<MasterDatabaseTransferRecord>()
        val seen = HashSet<String>()
        var verified = 0
        var reviewed = 0
        var unverified = 0
        var rejected = 0
        for (index in 0 until array.length()) {
            val item = array.optJSONObject(index)
                ?: throw IllegalArgumentException("Entri ke-${index + 1} tidak valid.")
            val question = item.optString("question").trim()
            val answer = item.optString("answer").trim()
            val source = item.optString("source").trim()
            val category = item.optString("category", "umum").trim()
            val keywordsArray = item.optJSONArray("keywords") ?: JSONArray()
            val keywords = (0 until keywordsArray.length()).map { keywordsArray.optString(it).trim() }
                .filter(String::isNotBlank)
            require(question.isNotBlank() && answer.isNotBlank()) { "Pertanyaan/jawaban entri ke-${index + 1} kosong." }
            require(question.length <= 2000 && answer.length <= 12000 && source.length <= 1000) {
                "Entri ke-${index + 1} melebihi batas panjang."
            }
            val identity = question.lowercase().replace(Regex("\\s+"), " ").trim()
            require(seen.add(identity)) { "Pertanyaan duplikat ditemukan pada entri ke-${index + 1}." }
            val status = MasterVerificationStatus.fromWire(item.optString("verificationStatus"))
            when (status) {
                MasterVerificationStatus.VERIFIED -> verified++
                MasterVerificationStatus.REVIEWED -> reviewed++
                MasterVerificationStatus.UNVERIFIED -> unverified++
                MasterVerificationStatus.REJECTED -> rejected++
            }
            records += MasterDatabaseTransferRecord(
                question = question,
                keywords = keywords,
                answer = answer,
                source = source,
                category = category.ifBlank { "umum" },
                verificationStatus = status,
                verifiedBy = item.optString("verifiedBy").take(120),
                verifiedAt = item.optLong("verifiedAt", 0L),
                sourceUrl = item.optString("sourceUrl").take(2000)
            )
        }
        val signature = root.optString("signature")
        val keyId = root.optString("signingKeyId")
        val authenticated = declaredOrigin == MasterDatabaseOrigin.TATA_OFFICIAL &&
            signature.isNotBlank() && keyId.isNotBlank() &&
            signatureVerifier?.invoke(keyId, canonicalPayload, signature) == true
        val displayOrigin = when (declaredOrigin) {
            MasterDatabaseOrigin.TATA_OFFICIAL ->
                if (authenticated) "Tata AI Resmi · penerbit terverifikasi" else "Klaim Tata AI Resmi · belum terverifikasi"
            MasterDatabaseOrigin.COMMUNITY -> "Database Komunitas"
            MasterDatabaseOrigin.PERSONAL -> "Database Personal"
            MasterDatabaseOrigin.UNKNOWN -> "Sumber tidak dikenal"
        }
        return MasterDatabaseImportPreview(
            declaredOrigin = declaredOrigin,
            displayOrigin = displayOrigin,
            publisherName = publisherName,
            databaseName = databaseName,
            records = records,
            verifiedCount = verified,
            reviewedCount = reviewed,
            unverifiedCount = unverified,
            rejectedCount = rejected,
            integrityValid = true,
            publisherAuthenticityVerified = authenticated
        )
    }

    private fun sha256(value: String): String =
        MessageDigest.getInstance("SHA-256").digest(value.toByteArray(Charsets.UTF_8))
            .joinToString("") { "%02x".format(it.toInt() and 0xff) }
}
