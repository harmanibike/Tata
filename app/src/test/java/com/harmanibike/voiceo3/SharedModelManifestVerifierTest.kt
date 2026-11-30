package com.harmanibike.voiceo3

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.json.JSONObject
import java.security.KeyPairGenerator
import java.security.Signature
import java.security.spec.ECGenParameterSpec
import java.util.Base64

class SharedModelManifestVerifierTest {
    private fun keyPair() = KeyPairGenerator.getInstance("EC").run {
        initialize(ECGenParameterSpec("secp256r1"))
        generateKeyPair()
    }

    private fun unsignedManifest(): JSONObject = JSONObject().apply {
        put("format", "tata-shared-model-release")
        put("format_version", 1)
        put("version", "0.1.0-experimental")
        put("channel", "experimental")
        put("minimum_app_version_code", 7)
        put("runtime", "onnxruntime-android")
        put("artifact", JSONObject().apply {
            put("file", "tata-model.onnx")
            put("size_bytes", 1024L)
            put("sha256", "a".repeat(64))
        })
        put("tokenizer", JSONObject().apply {
            put("file", "tokenizer.json")
            put("sha256", "b".repeat(64))
        })
    }

    private fun signedDescriptor(publicManifest: JSONObject, privateKey: java.security.PrivateKey): String {
        val placeholder = JSONObject(publicManifest.toString()).put("signature", JSONObject().apply {
            put("algorithm", "SHA256withECDSA")
            put("value", "A".repeat(64))
        })
        val parsed = SharedModelReleaseDescriptor.parseUntrusted(placeholder.toString())
        val signer = Signature.getInstance("SHA256withECDSA")
        signer.initSign(privateKey)
        signer.update(SharedModelManifestVerifier.canonicalPayload(parsed))
        val signature = Base64.getEncoder().encodeToString(signer.sign())
        return JSONObject(publicManifest.toString()).put("signature", JSONObject().apply {
            put("algorithm", "SHA256withECDSA")
            put("value", signature)
        }).toString()
    }

    private fun isValid(json: String, publicKey: String): Boolean =
        SharedModelManifestVerifier.verify(
            SharedModelReleaseDescriptor.parseUntrusted(json),
            publicKey
        )

    @Test
    fun acceptsSignatureFromPinnedKey() {
        val pair = keyPair()
        val json = signedDescriptor(unsignedManifest(), pair.private)
        val publicKey = Base64.getEncoder().encodeToString(pair.public.encoded)
        assertTrue(isValid(json, publicKey))
    }

    @Test
    fun acceptsEquivalentJsonWithDifferentWhitespace() {
        val pair = keyPair()
        val json = signedDescriptor(unsignedManifest(), pair.private)
        val publicKey = Base64.getEncoder().encodeToString(pair.public.encoded)
        val reformatted = json.replace(",", ",\n  ").replace(":", " : ")
        assertTrue(isValid(reformatted, publicKey))
    }

    @Test
    fun rejectsModifiedReleaseMetadata() {
        val pair = keyPair()
        val json = signedDescriptor(unsignedManifest(), pair.private)
        val changed = JSONObject(json).put("version", "0.1.1-experimental")
        val publicKey = Base64.getEncoder().encodeToString(pair.public.encoded)
        assertFalse(isValid(changed.toString(), publicKey))
    }

    @Test
    fun rejectsModifiedArtifactDigestAndSize() {
        val pair = keyPair()
        val json = signedDescriptor(unsignedManifest(), pair.private)
        val original = JSONObject(json)
        val publicKey = Base64.getEncoder().encodeToString(pair.public.encoded)

        val changedDigest = JSONObject(original.toString())
        changedDigest.getJSONObject("artifact").put("sha256", "c".repeat(64))
        assertFalse(isValid(changedDigest.toString(), publicKey))

        val changedSize = JSONObject(original.toString())
        changedSize.getJSONObject("artifact").put("size_bytes", 2048L)
        assertFalse(isValid(changedSize.toString(), publicKey))
    }

    @Test
    fun rejectsModifiedTokenizerAndRuntimeRequirements() {
        val pair = keyPair()
        val json = signedDescriptor(unsignedManifest(), pair.private)
        val original = JSONObject(json)
        val publicKey = Base64.getEncoder().encodeToString(pair.public.encoded)

        val changedTokenizer = JSONObject(original.toString())
        changedTokenizer.getJSONObject("tokenizer").put("sha256", "d".repeat(64))
        assertFalse(isValid(changedTokenizer.toString(), publicKey))

        val changedChannel = JSONObject(original.toString()).put("channel", "stable")
        assertFalse(isValid(changedChannel.toString(), publicKey))

        val changedMinimumVersion = JSONObject(original.toString()).put("minimum_app_version_code", 8)
        assertFalse(isValid(changedMinimumVersion.toString(), publicKey))
    }

    @Test
    fun rejectsSignatureFromDifferentKey() {
        val signer = keyPair()
        val other = keyPair()
        val descriptor = SharedModelReleaseDescriptor.parseUntrusted(
            signedDescriptor(unsignedManifest(), signer.private)
        )
        val wrongPinnedKey = Base64.getEncoder().encodeToString(other.public.encoded)
        assertFalse(SharedModelManifestVerifier.verify(descriptor, wrongPinnedKey))
    }

    @Test
    fun rejectsMalformedPinnedKey() {
        val pair = keyPair()
        val descriptor = SharedModelReleaseDescriptor.parseUntrusted(
            signedDescriptor(unsignedManifest(), pair.private)
        )
        assertFalse(SharedModelManifestVerifier.verify(descriptor, "not-a-key"))
    }
}
