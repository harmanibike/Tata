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
import java.security.interfaces.ECPrivateKey
import java.security.interfaces.ECPublicKey
import java.security.spec.X509EncodedKeySpec
import javax.crypto.KeyAgreement
import javax.crypto.Mac
import javax.crypto.spec.SecretKeySpec

/**
 * Cryptographic primitives for anonymous-by-default device-to-device sharing.
 *
 * Keys generated here are in-memory session keys only. Callers must generate a fresh
 * pair for each transfer and must not persist or reuse it as a permanent device ID.
 * Android Keystore-backed trusted contacts are a separate, explicit opt-in feature.
 */
internal object DeviceIdentityCrypto {
    private const val CURVE = "secp256r1"
    private const val SIGNATURE_ALGORITHM = "SHA256withECDSA"
    private const val KEY_AGREEMENT_ALGORITHM = "ECDH"
    private const val HKDF_MAC = "HmacSHA256"
    private const val HASH_BYTES = 32

    /** Creates a fresh P-256 key pair for one transfer session; do not reuse it. */
    fun generateEphemeralKeyPair(): KeyPair = generateKeyPair()

    /** Compatibility helper; new sharing code should use generateEphemeralKeyPair. */
    fun generateKeyPair(): KeyPair {
        return KeyPairGenerator.getInstance("EC").run {
            initialize(ECGenParameterSpec(CURVE), SecureRandom())
            generateKeyPair()
        }
    }

    fun exportPublicKey(publicKey: PublicKey): String {
        require(isP256(publicKey)) { "Kunci publik harus menggunakan kurva P-256." }
        return java.util.Base64.getEncoder().encodeToString(publicKey.encoded)
    }

    fun importPublicKey(encoded: String): PublicKey {
        require(encoded.length in 80..2048) { "Ukuran kunci publik tidak valid." }
        val bytes = java.util.Base64.getDecoder().decode(encoded)
        require(bytes.size in 64..1024) { "Ukuran kunci publik tidak valid." }
        val key = KeyFactory.getInstance("EC").generatePublic(X509EncodedKeySpec(bytes))
        require(isP256(key)) { "Kunci publik harus menggunakan kurva P-256." }
        return key
    }

    fun fingerprint(publicKey: PublicKey): String {
        require(isP256(publicKey)) { "Fingerprint hanya didukung untuk kunci P-256." }
        val digest = MessageDigest.getInstance("SHA-256").digest(publicKey.encoded)
        return digest.joinToString("") { "%02X".format(it) }
            .chunked(4)
            .joinToString(":")
    }

    fun sign(message: ByteArray, privateKey: PrivateKey): ByteArray {
        require(isP256(privateKey)) { "Kunci privat harus menggunakan kurva P-256." }
        return Signature.getInstance(SIGNATURE_ALGORITHM).run {
            initSign(privateKey, SecureRandom())
            update(message)
            sign()
        }
    }

    fun verify(message: ByteArray, signature: ByteArray, publicKey: PublicKey): Boolean {
        if (!isP256(publicKey)) return false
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
        require(isP256(privateKey)) { "Kunci privat harus menggunakan kurva P-256." }
        require(isP256(peerPublicKey)) { "Kunci publik harus menggunakan kurva P-256." }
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

    private fun isP256(key: java.security.Key): Boolean {
        val params = when (key) {
            is ECPublicKey -> key.params
            is ECPrivateKey -> key.params
            else -> return false
        }
        return params.curve.field.fieldSize == 256 && params.order.bitLength() == 256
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
