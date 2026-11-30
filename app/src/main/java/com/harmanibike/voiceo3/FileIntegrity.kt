package com.harmanibike.voiceo3

import java.io.File
import java.io.FileInputStream
import java.security.MessageDigest

/**
 * Streaming SHA-256 verification for downloaded/imported model packs.
 *
 * This detects corruption or unexpected replacement when the expected digest
 * comes from a trusted release manifest. A digest calculated from the same
 * untrusted file is not proof of authenticity.
 */
object FileIntegrity {
    private const val BUFFER_SIZE = 64 * 1024

    fun sha256(file: File): String {
        require(file.isFile) { "File tidak ditemukan." }
        val digest = MessageDigest.getInstance("SHA-256")
        FileInputStream(file).use { input ->
            val buffer = ByteArray(BUFFER_SIZE)
            while (true) {
                val count = input.read(buffer)
                if (count < 0) break
                digest.update(buffer, 0, count)
            }
            buffer.fill(0)
        }
        return digest.digest().joinToString("") { byte ->
            "%02x".format(byte.toInt() and 0xff)
        }
    }

    fun matchesSha256(file: File, expectedHex: String): Boolean {
        if (!file.isFile || !expectedHex.matches(Regex("(?i)[0-9a-f]{64}"))) return false
        val expected = decodeHex(expectedHex)
        val actual = MessageDigest.getInstance("SHA-256").digestFile(file)
        return MessageDigest.isEqual(actual, expected)
    }

    private fun decodeHex(value: String): ByteArray =
        ByteArray(value.length / 2) { index ->
            value.substring(index * 2, index * 2 + 2).toInt(16).toByte()
        }

    private fun MessageDigest.digestFile(file: File): ByteArray {
        FileInputStream(file).use { input ->
            val buffer = ByteArray(BUFFER_SIZE)
            try {
                while (true) {
                    val count = input.read(buffer)
                    if (count < 0) break
                    update(buffer, 0, count)
                }
            } finally {
                buffer.fill(0)
            }
        }
        return digest()
    }
}
