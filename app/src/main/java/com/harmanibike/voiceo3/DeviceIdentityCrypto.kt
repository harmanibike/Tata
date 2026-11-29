package com.harmanibike.voiceo3

import java.nio.charset.StandardCharsets
import java.security.KeyFactory
import java.security.KeyPair
import java.security.KeyPairGenerator
import java.security.MessageDigest
import java.security.PrivateKey
import java.security.PublicKey
import java.security.SecureRandom
import java.security.Signature
import java.security.spec.ECGenParameterSpec
import java.security.spec.X509EncodedKeySpec
import javax.crypto.KeyAgreement
import javax.crypto.Mac
import javax.crypto.spec.SecretKeySpec

/**
 * Cryptographic primitives for device-to-device identity.
 *
 * This class deliberately does not persist private keys. Persistence and wrapping
 * with Android Keystore will be implemented in a separate storage layer.
 */
internal object DeviceIdentityCrypto {
    private const val CURVE = "secp256r1"
    private const val SIGNATURE_ALGORITHM = "SHA256withECDSA"
    private const val KEY_AGREEMENT_ALGORITHM = "ECDH"
    private const val HKDF_MAC = "HmacSHA256"
    private const val HASH_BYTES = 32

    fun generateKeyPair(): KeyPair {
        return KeyPairGenerator.getInstance("EC").run {
            initialize(ECGenParameterSpec(CURVE), SecureRandom())
            generateKeyPair()
        }
    }

    fun exportPublicKey(publicKey: PublicKey): String {
        require(publicKey.algorithm.equals("EC", ignoreCase = true)) {
            "Kunci publik perangkat harus menggunakan EC."
        }
        return java.util.Base64.getEncoder().encodeToString(publicKey.encoded)
    }

    fun importPublicKey(encoded: String): PublicKey {
        require(encoded.length in 80..2048) { "Ukuran kunci publik tidak valid." }
        val bytes = java.util.Base64.getDecoder().decode(encoded)
        require(bytes.size in 64..1024) { "Ukuran kunci publik tidak valid." }
        return KeyFactory.getInstance("EC").generatePublic(X509EncodedKeySpec(bytes))
    }

    fun fingerprint(publicKey: PublicKey): String {
        val digest = MessageDigest.getInstance("SHA-256").digest(publicKey.encoded)
        return digest.joinToString("") { "%02X".format(it) }
            .chunked(4)
            .joinToString(":")
    }

    fun sign(message: ByteArray, privateKey: PrivateKey): ByteArray {
        require(privateKey.algorithm.equals("EC", ignoreCase = true)) {
            "Kunci privat perangkat harus menggunakan EC."
        }
        return Signature.getInstance(SIGNATURE_ALGORITHM).run {
            initSign(privateKey, SecureRandom())
            update(message)
            sign()
        }
    }

    fun verify(message: ByteArray, signature: ByteArray, publicKey: PublicKey): Boolean {
        if (!publicKey.algorithm.equals("EC", ignoreCase = true)) return false
        return runCatching {
            Signature.getInstance(SIGNATURE_ALGORITHM).run {
                initVerify(publicKey)
                update(message)
                verify(signature)
            }
        }.getOrDefault(false)
    }

    /**
     * Derives a 256-bit key using ECDH P-256 followed by HKDF-HMAC-SHA256.
     * Both devices must use the same salt and info context.
     */
    fun deriveSharedKey(
        privateKey: PrivateKey,
        peerPublicKey: PublicKey,
        salt: ByteArray,
        info: ByteArray = "Tata AI device share v1".toByteArray(StandardCharsets.UTF_8)
    ): ByteArray {
        require(privateKey.algorithm.equals("EC", ignoreCase = true))
        require(peerPublicKey.algorithm.equals("EC", ignoreCase = true))
        require(salt.size >= 16) { "Salt pertukaran kunci minimal 16 byte." }

        val agreement = KeyAgreement.getInstance(KEY_AGREEMENT_ALGORITHM)
        agreement.init(privateKey)
        agreement.doPhase(peerPublicKey, true)
        val sharedSecret = agreement.generateSecret()
        return try {
            hkdfSha256(sharedSecret, salt, info, HASH_BYTES)
        } finally {
            sharedSecret.fill(0)
        }
    }

    private fun hkdfSha256(
        inputKeyMaterial: ByteArray,
        salt: ByteArray,
        info: ByteArray,
        outputLength: Int
    ): ByteArray {
        require(outputLength in 1..(255 * HASH_BYTES))
        val actualSalt = if (salt.isEmpty()) ByteArray(HASH_BYTES) else salt
        val extract = Mac.getInstance(HKDF_MAC)
        extract.init(SecretKeySpec(actualSalt, HKDF_MAC))
        val pseudoRandomKey = extract.doFinal(inputKeyMaterial)
        try {
            val output = ByteArray(outputLength)
            var previous = ByteArray(0)
            var offset = 0
            var counter = 1
            while (offset < outputLength) {
                val expand = Mac.getInstance(HKDF_MAC)
                expand.init(SecretKeySpec(pseudoRandomKey, HKDF_MAC))
                expand.update(previous)
                expand.update(info)
                expand.update(counter.toByte())
                val block = expand.doFinal()
                previous.fill(0)
                previous = block
                val count = minOf(block.size, outputLength - offset)
                block.copyInto(output, offset, 0, count)
                offset += count
                counter++
            }
            previous.fill(0)
            return output
        } finally {
            pseudoRandomKey.fill(0)
        }
    }
}
