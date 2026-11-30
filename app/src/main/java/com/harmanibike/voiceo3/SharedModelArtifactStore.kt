package com.harmanibike.voiceo3

import java.io.File
import java.io.FileOutputStream
import java.io.InputStream
import java.nio.file.Files
import java.nio.file.StandardCopyOption
import java.security.MessageDigest

/**
 * Installs an authenticated ONNX model + tokenizer as one versioned pack.
 *
 * Network transport is deliberately outside this class: callers must obtain
 * streams from a fixed HTTPS release origin, then pass the manifest through
 * SharedModelReleaseDescriptor.parseUntrusted and this signature gate.
 * A pack is made active only after both files have passed size/hash checks.
 */
class SharedModelArtifactStore(
    private val rootDirectory: File,
    private val availableBytes: () -> Long,
    private val minimumFreeBytes: Long = DEFAULT_MINIMUM_FREE_BYTES
) {
    data class InstalledPack(
        val version: String,
        val directory: File,
        val modelFile: File,
        val tokenizerFile: File
    )

    fun activeVersion(): String? {
        val pointer = File(rootDirectory, ACTIVE_VERSION_FILE)
        if (!pointer.isFile) return null
        return pointer.readText(Charsets.UTF_8).trim()
            .takeIf { VERSION_PATTERN.matches(it) && File(rootDirectory, it).isDirectory }
    }

    fun installVerified(
        descriptor: SharedModelReleaseDescriptor,
        pinnedPublicKeyX509Base64: String,
        appVersionCode: Int,
        modelInput: InputStream,
        tokenizerInput: InputStream
    ): InstalledPack {
        require(SharedModelManifestVerifier.verify(descriptor, pinnedPublicKeyX509Base64)) {
            "Tanda tangan rilis model tidak valid."
        }
        require(appVersionCode >= descriptor.minimumAppVersionCode) {
            "Versi Tata terlalu lama untuk model ini."
        }
        require(minimumFreeBytes >= 0L)
        require(descriptor.artifactSizeBytes <= Long.MAX_VALUE - MAX_TOKENIZER_BYTES - minimumFreeBytes) {
            "Ukuran paket model tidak aman."
        }
        val required = descriptor.artifactSizeBytes + MAX_TOKENIZER_BYTES + minimumFreeBytes
        require(availableBytes() >= required) {
            "Ruang penyimpanan tidak cukup untuk memasang model dengan aman."
        }
        require(VERSION_PATTERN.matches(descriptor.version)) { "Versi model tidak valid." }
        require(isSafeFileName(descriptor.artifactFile) && isSafeFileName(descriptor.tokenizerFile)) {
            "Nama artefak tidak aman."
        }

        if (!rootDirectory.exists()) require(rootDirectory.mkdirs()) {
            "Folder penyimpanan model tidak dapat dibuat."
        }
        require(rootDirectory.isDirectory) { "Lokasi penyimpanan model tidak valid." }
        val root = rootDirectory.canonicalFile
        val destination = File(root, descriptor.version)
        require(!destination.exists()) { "Versi model ini sudah terpasang." }

        val staging = File(root, ".installing-${descriptor.version}-${System.nanoTime()}")
        require(staging.mkdir()) { "Folder sementara model tidak dapat dibuat." }
        var published = false
        try {
            val model = File(staging, descriptor.artifactFile)
            val tokenizer = File(staging, descriptor.tokenizerFile)
            copyAndVerify(modelInput, model, descriptor.artifactSizeBytes, descriptor.artifactSha256, MAX_ARTIFACT_BYTES)
            copyAndVerify(tokenizerInput, tokenizer, null, descriptor.tokenizerSha256, MAX_TOKENIZER_BYTES)

            require(model.canonicalFile.parentFile == staging.canonicalFile &&
                tokenizer.canonicalFile.parentFile == staging.canonicalFile) {
                "Lokasi artefak tidak valid."
            }
            require(staging.renameTo(destination)) { "Paket model gagal dipublikasikan." }
            val pointerTemp = File(root, ".$ACTIVE_VERSION_FILE.tmp")
            try {
                FileOutputStream(pointerTemp).use { output ->
                    output.write(descriptor.version.toByteArray(Charsets.UTF_8))
                    output.fd.sync()
                }
                Files.move(
                    pointerTemp.toPath(),
                    File(root, ACTIVE_VERSION_FILE).toPath(),
                    StandardCopyOption.ATOMIC_MOVE,
                    StandardCopyOption.REPLACE_EXISTING
                )
            } catch (error: Exception) {
                pointerTemp.delete()
                throw error
            }
            published = true
            return InstalledPack(
                descriptor.version,
                destination,
                File(destination, descriptor.artifactFile),
                File(destination, descriptor.tokenizerFile)
            )
        } finally {
            if (!published) {
                staging.deleteRecursively()
                // If publication succeeded but activation failed, preserve the previous active pointer.
                if (destination.exists() && activeVersion() != descriptor.version) {
                    destination.deleteRecursively()
                }
            }
        }
    }

    private fun copyAndVerify(
        input: InputStream,
        destination: File,
        exactSize: Long?,
        expectedSha256: String,
        maximumSize: Long
    ) {
        require(expectedSha256.matches(SHA256_PATTERN)) { "Hash artefak tidak valid." }
        val digest = MessageDigest.getInstance("SHA-256")
        var copied = 0L
        input.use { source ->
            FileOutputStream(destination).use { output ->
                val buffer = ByteArray(COPY_BUFFER_SIZE)
                try {
                    while (true) {
                        val count = source.read(buffer)
                        if (count < 0) break
                        copied += count
                        require(copied <= maximumSize && (exactSize == null || copied <= exactSize)) {
                            "Ukuran artefak melebihi batas manifest."
                        }
                        require(availableBytes() >= minimumFreeBytes + (exactSize ?: MAX_TOKENIZER_BYTES) - copied) {
                            "Pemasangan dihentikan karena ruang penyimpanan menipis."
                        }
                        digest.update(buffer, 0, count)
                        output.write(buffer, 0, count)
                    }
                } finally {
                    buffer.fill(0)
                }
                output.fd.sync()
            }
        }
        require(exactSize == null || copied == exactSize) { "Ukuran artefak tidak sesuai manifest." }
        val actual = digest.digest().joinToString("") { "%02x".format(it.toInt() and 0xff) }
        require(MessageDigest.isEqual(
            actual.toByteArray(Charsets.US_ASCII),
            expectedSha256.lowercase().toByteArray(Charsets.US_ASCII)
        )) { "Hash SHA-256 artefak tidak cocok." }
    }

    private fun isSafeFileName(value: String): Boolean =
        FILE_PATTERN.matches(value) && !value.contains("..") && !value.endsWith(".")

    companion object {
        const val DEFAULT_MINIMUM_FREE_BYTES = 256L * 1024L * 1024L
        const val MAX_TOKENIZER_BYTES = 64L * 1024L * 1024L
        private const val MAX_ARTIFACT_BYTES = 2L * 1024L * 1024L * 1024L
        private const val COPY_BUFFER_SIZE = 64 * 1024
        private const val ACTIVE_VERSION_FILE = "active-version"
        private val VERSION_PATTERN = Regex("[0-9]{1,4}\\.[0-9]{1,4}\\.[0-9]{1,4}(-[a-zA-Z0-9.-]{1,32})?")
        private val FILE_PATTERN = Regex("[A-Za-z0-9][A-Za-z0-9._-]{0,119}")
        private val SHA256_PATTERN = Regex("(?i)[0-9a-f]{64}")
    }
}
