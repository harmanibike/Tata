package com.harmanibike.voiceo3

import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Test
import org.json.JSONObject

class SharedModelReleaseDescriptorTest {
    private fun manifest(
        version: String = "0.1.0-experimental",
        channel: String = "experimental",
        artifactFile: String = "tata-model.onnx",
        artifactSize: Long = 1024L,
        artifactSha: String = "a".repeat(64),
        tokenizerFile: String = "tokenizer.json",
        tokenizerSha: String = "b".repeat(64),
        runtime: String = "onnxruntime-android",
        algorithm: String = "SHA256withECDSA",
        signature: String = "A".repeat(64)
    ): String = JSONObject().apply {
        put("format", "tata-shared-model-release")
        put("format_version", 1)
        put("version", version)
        put("channel", channel)
        put("minimum_app_version_code", 7)
        put("runtime", runtime)
        put("artifact", JSONObject().apply {
            put("file", artifactFile)
            put("size_bytes", artifactSize)
            put("sha256", artifactSha)
        })
        put("tokenizer", JSONObject().apply {
            put("file", tokenizerFile)
            put("sha256", tokenizerSha)
        })
        put("signature", JSONObject().apply {
            put("algorithm", algorithm)
            put("value", signature)
        })
    }.toString()

    @Test
    fun parsesValidExperimentalDescriptorWithoutClaimingAuthentication() {
        val parsed = SharedModelReleaseDescriptor.parseUntrusted(manifest())
        assertEquals("0.1.0-experimental", parsed.version)
        assertEquals("tata-model.onnx", parsed.artifactFile)
        assertEquals(1024L, parsed.artifactSizeBytes)
        assertEquals("onnxruntime-android", parsed.runtime)
    }

    @Test
    fun rejectsUnknownFormatAndChannel() {
        assertThrows(IllegalArgumentException::class.java) {
            SharedModelReleaseDescriptor.parseUntrusted(manifest().replace(
                "tata-shared-model-release", "other-format"
            ))
        }
        assertThrows(IllegalArgumentException::class.java) {
            SharedModelReleaseDescriptor.parseUntrusted(manifest(channel = "public"))
        }
    }

    @Test
    fun rejectsPathTraversalAndDuplicateNames() {
        assertThrows(IllegalArgumentException::class.java) {
            SharedModelReleaseDescriptor.parseUntrusted(manifest(artifactFile = "../model.onnx"))
        }
        assertThrows(IllegalArgumentException::class.java) {
            SharedModelReleaseDescriptor.parseUntrusted(manifest(
                artifactFile = "same.bin", tokenizerFile = "same.bin"
            ))
        }
    }

    @Test
    fun rejectsInvalidHashesAndOversizedArtifacts() {
        assertThrows(IllegalArgumentException::class.java) {
            SharedModelReleaseDescriptor.parseUntrusted(manifest(artifactSha = "bad"))
        }
        assertThrows(IllegalArgumentException::class.java) {
            SharedModelReleaseDescriptor.parseUntrusted(manifest(
                artifactSize = 2L * 1024L * 1024L * 1024L + 1L
            ))
        }
    }

    @Test
    fun rejectsUnsupportedRuntimeAndSignatureAlgorithm() {
        assertThrows(IllegalArgumentException::class.java) {
            SharedModelReleaseDescriptor.parseUntrusted(manifest(runtime = "unknown-runtime"))
        }
        assertThrows(IllegalArgumentException::class.java) {
            SharedModelReleaseDescriptor.parseUntrusted(manifest(algorithm = "none"))
        }
    }

    @Test
    fun rejectsManifestLargerThanBound() {
        assertThrows(IllegalArgumentException::class.java) {
            SharedModelReleaseDescriptor.parseUntrusted(" ".repeat(32 * 1024 + 1))
        }
    }
}
