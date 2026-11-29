package com.harmanibike.voiceo3

import android.util.Base64
import org.json.JSONObject
import java.nio.charset.StandardCharsets
import java.security.SecureRandom
import javax.crypto.AEADBadTagException
import javax.crypto.Cipher
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.GCMParameterSpec
import javax.crypto.spec.PBEKeySpec
import javax.crypto.spec.SecretKeySpec

/**
 * Portable, password-protected backup format.
 * The password is never persisted; each backup gets a fresh salt and nonce.
 */
object KnowledgeBackupCrypto {
    private const val FORMAT = "tata-knowledge-backup"
    private const val VERSION = 1
    private const val ITERATIONS = 210_000
    private const val SALT_BYTES = 16
    private const val IV_BYTES = 12
    private const val KEY_BITS = 256
    private const val TAG_BITS = 128
    const val MAX_PLAINTEXT_BYTES = 1_500_000
    const val MAX_ENVELOPE_BYTES = 2_100_000
    private val AAD = "$FORMAT:$VERSION".toByteArray(StandardCharsets.UTF_8)
    private val random = SecureRandom()

    fun isEncryptedBackup(value: String): Boolean = runCatching {
        val header = JSONObject(value)
        header.optString("format") == FORMAT && header.optInt("version") == VERSION
    }.getOrDefault(false)

    fun encrypt(plainText: String, password: CharArray): String {
        require(password.size >= 10) { "Kata sandi cadangan minimal 10 karakter." }
        val plain = plainText.toByteArray(StandardCharsets.UTF_8)
        require(plain.size <= MAX_PLAINTEXT_BYTES) { "Ukuran data pengetahuan terlalu besar untuk dicadangkan." }

        val salt = ByteArray(SALT_BYTES).also(random::nextBytes)
        val iv = ByteArray(IV_BYTES).also(random::nextBytes)
        val key = deriveKey(password, salt, ITERATIONS)
        return try {
            val cipher = Cipher.getInstance("AES/GCM/NoPadding")
            cipher.init(Cipher.ENCRYPT_MODE, key, GCMParameterSpec(TAG_BITS, iv))
            cipher.updateAAD(AAD)
            val encrypted = cipher.doFinal(plain)
            JSONObject()
                .put("format", FORMAT)
                .put("version", VERSION)
                .put("kdf", "PBKDF2WithHmacSHA256")
                .put("iterations", ITERATIONS)
                .put("salt", Base64.encodeToString(salt, Base64.NO_WRAP))
                .put("iv", Base64.encodeToString(iv, Base64.NO_WRAP))
                .put("ciphertext", Base64.encodeToString(encrypted, Base64.NO_WRAP))
                .toString()
                .also { require(it.toByteArray(StandardCharsets.UTF_8).size <= MAX_ENVELOPE_BYTES) }
        } finally {
            plain.fill(0)
            salt.fill(0)
            iv.fill(0)
        }
    }

    fun decrypt(envelope: String, password: CharArray): String {
        require(password.isNotEmpty()) { "Kata sandi wajib diisi." }
        require(envelope.toByteArray(StandardCharsets.UTF_8).size <= MAX_ENVELOPE_BYTES) {
            "Ukuran file cadangan melebihi batas."
        }
        val json = JSONObject(envelope)
        require(json.optString("format") == FORMAT && json.optInt("version") == VERSION) {
            "Format cadangan Tata tidak dikenal."
        }
        require(json.optString("kdf") == "PBKDF2WithHmacSHA256") { "Metode pengamanan cadangan tidak didukung." }
        val iterations = json.optInt("iterations", -1)
        require(iterations in 100_000..500_000) { "Pengaturan keamanan cadangan tidak valid." }
        val salt = decodeField(json, "salt", SALT_BYTES)
        val iv = decodeField(json, "iv", IV_BYTES)
        val encrypted = Base64.decode(json.getString("ciphertext"), Base64.NO_WRAP)
        require(encrypted.size in 16..(MAX_PLAINTEXT_BYTES + 16)) { "Isi cadangan tidak valid atau terlalu besar." }
        val key = deriveKey(password, salt, iterations)
        return try {
            val cipher = Cipher.getInstance("AES/GCM/NoPadding")
            cipher.init(Cipher.DECRYPT_MODE, key, GCMParameterSpec(TAG_BITS, iv))
            cipher.updateAAD(AAD)
            val plain = cipher.doFinal(encrypted)
            try {
                require(plain.size <= MAX_PLAINTEXT_BYTES) { "Isi cadangan terlalu besar." }
                String(plain, StandardCharsets.UTF_8)
            } finally {
                plain.fill(0)
            }
        } catch (e: AEADBadTagException) {
            throw IllegalArgumentException("Kata sandi salah atau file cadangan telah diubah.", e)
        } finally {
            salt.fill(0)
            iv.fill(0)
            encrypted.fill(0)
        }
    }

    private fun decodeField(json: JSONObject, key: String, expectedSize: Int): ByteArray {
        val decoded = Base64.decode(json.getString(key), Base64.NO_WRAP)
        require(decoded.size == expectedSize) { "Metadata keamanan cadangan tidak valid." }
        return decoded
    }

    private fun deriveKey(password: CharArray, salt: ByteArray, iterations: Int): SecretKeySpec {
        val spec = PBEKeySpec(password, salt, iterations, KEY_BITS)
        return try {
            val bytes = SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256")
                .generateSecret(spec).encoded
            try {
                SecretKeySpec(bytes, "AES")
            } finally {
                bytes.fill(0)
            }
        } finally {
            spec.clearPassword()
        }
    }
}
