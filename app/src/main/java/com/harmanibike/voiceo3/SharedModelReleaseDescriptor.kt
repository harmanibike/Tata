package com.harmanibike.voiceo3

import org.json.JSONObject

/**
 * Parses bounded release metadata only. This class does NOT authenticate a release.
 * Callers must verify the manifest signature with a pinned Tata release key and
 * verify each artifact SHA-256 before making any downloaded file active.
 */
data class SharedModelReleaseDescriptor(
    val version: String,
    val channel: String,
    val artifactFile: String,
    val artifactSizeBytes: Long,
    val artifactSha256: String,
    val tokenizerFile: String,
    val tokenizerSha256: String,
    val minimumAppVersionCode: Int,
    val runtime: String,
    val signatureAlgorithm: String,
    val signatureBase64: String
) {
    companion object {
        private const val MAX_ARTIFACT_BYTES = 2L * 1024L * 1024L * 1024L
        private val VERSION_PATTERN = Regex("[0-9]{1,4}\\.[0-9]{1,4}\\.[0-9]{1,4}(-[a-zA-Z0-9.-]{1,32})?")
        private val FILE_PATTERN = Regex("[A-Za-z0-9][A-Za-z0-9._-]{0,119}")
        private val SHA256_PATTERN = Regex("(?i)[0-9a-f]{64}")

        /**
         * Reads a release descriptor without trusting it. Signature verification is a
         * separate mandatory step; parsing alone must never authorize installation.
         */
        fun parseUntrusted(json: String): SharedModelReleaseDescriptor {
            require(json.toByteArray(Charsets.UTF_8).size <= 32 * 1024) {
                "Manifest model terlalu besar."
            }
            val root = JSONObject(json)
            require(root.getString("format") == "tata-shared-model-release") {
                "Format manifest model tidak dikenal."
            }
            require(root.getInt("format_version") == 1) {
                "Versi format manifest belum didukung."
            }

            val version = root.getString("version")
            require(VERSION_PATTERN.matches(version)) { "Versi model tidak valid." }

            val channel = root.getString("channel")
            require(channel == "experimental" || channel == "stable") {
                "Kanal rilis model tidak valid."
            }

            val artifact = root.getJSONObject("artifact")
            val artifactFile = safeFileName(artifact.getString("file"))
            val artifactSize = artifact.getLong("size_bytes")
            require(artifactSize in 1L..MAX_ARTIFACT_BYTES) {
                "Ukuran artefak model di luar batas yang diizinkan."
            }
            val artifactSha = artifact.getString("sha256")
            require(SHA256_PATTERN.matches(artifactSha)) { "Hash model tidak valid." }

            val tokenizer = root.getJSONObject("tokenizer")
            val tokenizerFile = safeFileName(tokenizer.getString("file"))
            val tokenizerSha = tokenizer.getString("sha256")
            require(SHA256_PATTERN.matches(tokenizerSha)) { "Hash tokenizer tidak valid." }
            require(artifactFile != tokenizerFile) { "Nama file model dan tokenizer harus berbeda." }

            val minimumAppVersion = root.getInt("minimum_app_version_code")
            require(minimumAppVersion > 0) { "Versi minimum aplikasi tidak valid." }

            val runtime = root.getString("runtime")
            require(runtime == "onnxruntime-android") {
                "Runtime model belum didukung."
            }

            val signature = root.getJSONObject("signature")
            val algorithm = signature.getString("algorithm")
            require(algorithm == "SHA256withECDSA") {
                "Algoritma tanda tangan belum didukung."
            }
            val signatureBase64 = signature.getString("value")
            require(signatureBase64.length in 40..512 &&
                signatureBase64.matches(Regex("[A-Za-z0-9+/]+={0,2}"))) {
                "Tanda tangan manifest tidak valid."
            }

            return SharedModelReleaseDescriptor(
                version = version,
                channel = channel,
                artifactFile = artifactFile,
                artifactSizeBytes = artifactSize,
                artifactSha256 = artifactSha.lowercase(),
                tokenizerFile = tokenizerFile,
                tokenizerSha256 = tokenizerSha.lowercase(),
                minimumAppVersionCode = minimumAppVersion,
                runtime = runtime,
                signatureAlgorithm = algorithm,
                signatureBase64 = signatureBase64
            )
        }

        private fun safeFileName(value: String): String {
            require(FILE_PATTERN.matches(value) &&
                !value.contains("..") &&
                !value.endsWith(".") &&
                !value.endsWith(" ")) {
                "Nama file artefak tidak aman."
            }
            return value
        }
    }
}
