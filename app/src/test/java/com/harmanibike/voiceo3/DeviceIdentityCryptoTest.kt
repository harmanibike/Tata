package com.harmanibike.voiceo3

import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class DeviceIdentityCryptoTest {

    @Test
    fun eachTransferGetsADifferentEphemeralKeyPair() {
        val firstTransfer = DeviceIdentityCrypto.generateEphemeralKeyPair()
        val secondTransfer = DeviceIdentityCrypto.generateEphemeralKeyPair()

        assertNotEquals(
            DeviceIdentityCrypto.fingerprint(firstTransfer.public),
            DeviceIdentityCrypto.fingerprint(secondTransfer.public)
        )
    }

    @Test
    fun publicKeyCanBeExportedImportedAndFingerprintIsStable() {
        val identity = DeviceIdentityCrypto.generateKeyPair()
        val encoded = DeviceIdentityCrypto.exportPublicKey(identity.public)
        val imported = DeviceIdentityCrypto.importPublicKey(encoded)

        assertEquals(
            DeviceIdentityCrypto.fingerprint(identity.public),
            DeviceIdentityCrypto.fingerprint(imported)
        )
    }

    @Test
    fun ecdsaSignatureVerifiesOnlyForOriginalMessageAndKey() {
        val sender = DeviceIdentityCrypto.generateKeyPair()
        val other = DeviceIdentityCrypto.generateKeyPair()
        val message = "Tata AI learning export".toByteArray()
        val signature = DeviceIdentityCrypto.sign(message, sender.private)

        assertTrue(DeviceIdentityCrypto.verify(message, signature, sender.public))
        assertFalse(DeviceIdentityCrypto.verify("pesan berubah".toByteArray(), signature, sender.public))
        assertFalse(DeviceIdentityCrypto.verify(message, signature, other.public))
    }

    @Test
    fun bothDevicesDeriveSameSharedKey() {
        val first = DeviceIdentityCrypto.generateKeyPair()
        val second = DeviceIdentityCrypto.generateKeyPair()
        val salt = ByteArray(16) { it.toByte() }

        val firstKey = DeviceIdentityCrypto.deriveSharedKey(first.private, second.public, salt)
        val secondKey = DeviceIdentityCrypto.deriveSharedKey(second.private, first.public, salt)

        assertArrayEquals(firstKey, secondKey)
        assertEquals(32, firstKey.size)
        firstKey.fill(0)
        secondKey.fill(0)
    }

    @Test
    fun differentSaltProducesDifferentSharedKey() {
        val first = DeviceIdentityCrypto.generateKeyPair()
        val second = DeviceIdentityCrypto.generateKeyPair()

        val keyA = DeviceIdentityCrypto.deriveSharedKey(
            first.private, second.public, ByteArray(16) { 1 }
        )
        val keyB = DeviceIdentityCrypto.deriveSharedKey(
            first.private, second.public, ByteArray(16) { 2 }
        )

        assertNotEquals(keyA.toList(), keyB.toList())
        keyA.fill(0)
        keyB.fill(0)
    }

    @Test
    fun shortSaltIsRejected() {
        val first = DeviceIdentityCrypto.generateKeyPair()
        val second = DeviceIdentityCrypto.generateKeyPair()
        val error = runCatching {
            DeviceIdentityCrypto.deriveSharedKey(first.private, second.public, ByteArray(8))
        }.exceptionOrNull()

        assertTrue(error is IllegalArgumentException)
    }
}
