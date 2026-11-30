package com.harmanibike.voiceo3

import org.json.JSONObject
import org.junit.Assert.*
import org.junit.Test
import java.io.ByteArrayInputStream
import java.nio.file.Files
import java.security.KeyPairGenerator
import java.security.Signature
import java.security.spec.ECGenParameterSpec
import java.security.MessageDigest
import java.util.Base64

class SharedModelArtifactStoreTest {
    private fun sha(bytes: ByteArray) = MessageDigest.getInstance("SHA-256")
        .digest(bytes).joinToString("") { "%02x".format(it.toInt() and 0xff) }

    private fun fixture(): Triple<String, String, Pair<ByteArray, ByteArray>> {
        val model = "test-onnx-model".toByteArray()
        val tokenizer = """{"vocab":{}}""".toByteArray()
        val pair = KeyPairGenerator.getInstance("EC").run {
            initialize(ECGenParameterSpec("secp256r1"))
            generateKeyPair()
        }
        val manifest = JSONObject().apply {
            put("format", "tata-shared-model-release")
            put("format_version", 1)
            put("version", "0.1.0")
            put("channel", "stable")
            put("minimum_app_version_code", 7)
            put("runtime", "onnxruntime-android")
            put("artifact", JSONObject().apply {
                put("file", "model.onnx")
                put("size_bytes", model.size.toLong())
                put("sha256", sha(model))
            })
            put("tokenizer", JSONObject().apply {
                put("file", "tokenizer.json")
                put("sha256", sha(tokenizer))
            })
        }
        val placeholder = JSONObject(manifest.toString()).put("signature", JSONObject().apply {
            put("algorithm", "SHA256withECDSA")
            put("value", "A".repeat(64))
        })
        val parsed = SharedModelReleaseDescriptor.parseUntrusted(placeholder.toString())
        val signer = Signature.getInstance("SHA256withECDSA")
        signer.initSign(pair.private)
        signer.update(SharedModelManifestVerifier.canonicalPayload(parsed))
        manifest.put("signature", JSONObject().apply {
            put("algorithm", "SHA256withECDSA")
            put("value", Base64.getEncoder().encodeToString(signer.sign()))
        })
        val descriptor = SharedModelReleaseDescriptor.parseUntrusted(manifest.toString())
        return descriptor.let { Triple(manifest.toString(), Base64.getEncoder().encodeToString(pair.public.encoded), model to tokenizer) }
    }

    @Test fun installsBothVerifiedFilesAndActivatesVersion() {
        val (_, key, files) = fixture()
        val (json, _, _) = fixture()
        val descriptor = SharedModelReleaseDescriptor.parseUntrusted(json)
        val root = Files.createTempDirectory("tata-model-test").toFile()
        val store = SharedModelArtifactStore(root, { 2L * 1024 * 1024 * 1024 }, 0)
        val pack = store.installVerified(
            descriptor, key, 7,
            ByteArrayInputStream(files.first), ByteArrayInputStream(files.second)
        )
        assertEquals("0.1.0", store.activeVersion())
        assertTrue(pack.modelFile.isFile)
        assertTrue(pack.tokenizerFile.isFile)
    }

    @Test fun rejectsBadArtifactHashAndDoesNotActivate() {
        val (json, key, files) = fixture()
        val descriptor = SharedModelReleaseDescriptor.parseUntrusted(json)
        val root = Files.createTempDirectory("tata-model-test").toFile()
        val store = SharedModelArtifactStore(root, { 2L * 1024 * 1024 * 1024 }, 0)
        try {
            store.installVerified(
                descriptor, key, 7,
                ByteArrayInputStream("tampered".toByteArray()), ByteArrayInputStream(files.second)
            )
            fail("Expected hash mismatch")
        } catch (_: IllegalArgumentException) {
            assertNull(store.activeVersion())
        }
    }

    @Test fun rejectsInsufficientStorageBeforeReadingStreams() {
        val (json, key, files) = fixture()
        val descriptor = SharedModelReleaseDescriptor.parseUntrusted(json)
        val root = Files.createTempDirectory("tata-model-test").toFile()
        val store = SharedModelArtifactStore(root, { 1L }, 0)
        try {
            store.installVerified(descriptor, key, 7, ByteArrayInputStream(files.first), ByteArrayInputStream(files.second))
            fail("Expected storage rejection")
        } catch (_: IllegalArgumentException) {
            assertNull(store.activeVersion())
        }
    }

    @Test fun rejectsAppVersionBelowManifestMinimum() {
        val (json, key, files) = fixture()
        val descriptor = SharedModelReleaseDescriptor.parseUntrusted(json)
        val root = Files.createTempDirectory("tata-model-test").toFile()
        val store = SharedModelArtifactStore(root, { 2L * 1024 * 1024 * 1024 }, 0)
        try {
            store.installVerified(descriptor, key, 6, ByteArrayInputStream(files.first), ByteArrayInputStream(files.second))
            fail("Expected minimum version rejection")
        } catch (_: IllegalArgumentException) {
            assertNull(store.activeVersion())
        }
    }
}
