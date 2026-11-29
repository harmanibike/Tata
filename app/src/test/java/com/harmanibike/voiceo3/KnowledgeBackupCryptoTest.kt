package com.harmanibike.voiceo3

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.json.JSONObject
import org.junit.Assert.assertTrue
import org.junit.Test

class KnowledgeBackupCryptoTest {
    private val password = "KataSandi-Aman-2026".toCharArray()

    @Test
    fun encryptedBackupRoundTrips() {
        val original = """[{"question":"Apa itu Tata?","keywords":["identitas"],"answer":"Tata AI adalah asisten lokal."}]"""
        val encrypted = KnowledgeBackupCrypto.encrypt(original, password)
        assertTrue(KnowledgeBackupCrypto.isEncryptedBackup(encrypted))
        assertEquals(original, KnowledgeBackupCrypto.decrypt(encrypted, password))
    }

    @Test
    fun eachBackupUsesFreshRandomSaltAndNonce() {
        val first = KnowledgeBackupCrypto.encrypt("[]", password)
        val second = KnowledgeBackupCrypto.encrypt("[]", password)
        assertNotEquals(first, second)
    }

    @Test
    fun wrongPasswordIsRejected() {
        val encrypted = KnowledgeBackupCrypto.encrypt("[]", password)
        val error = runCatching {
            KnowledgeBackupCrypto.decrypt(encrypted, "password-yang-salah".toCharArray())
        }.exceptionOrNull()
        assertTrue(error is IllegalArgumentException)
        assertTrue(error?.message?.contains("Kata sandi salah") == true)
    }

    @Test
    fun tamperedCiphertextIsRejected() {
        val encrypted = KnowledgeBackupCrypto.encrypt("[]", password)
        val changed = encrypted.replaceFirst("ciphertext", "ciphertexT")
        assertTrue(KnowledgeBackupCrypto.isEncryptedBackup(changed))
        val tampered = JSONObject(encrypted).put("ciphertext", "AAAA").toString()
        val error = runCatching { KnowledgeBackupCrypto.decrypt(tampered, password) }.exceptionOrNull()
        assertTrue(error is Exception)
    }

    @Test
    fun supportsLearningLabSizedEncryptedBackup() {
        val original = "x".repeat(2_000_000)
        val encrypted = KnowledgeBackupCrypto.encrypt(original, password)
        assertTrue(encrypted.length <= KnowledgeBackupCrypto.MAX_ENVELOPE_BYTES)
        assertEquals(original, KnowledgeBackupCrypto.decrypt(encrypted, password))
    }

    @Test
    fun shortPasswordIsRejected() {
        val error = runCatching { KnowledgeBackupCrypto.encrypt("[]", "short".toCharArray()) }.exceptionOrNull()
        assertTrue(error is IllegalArgumentException)
    }
}
