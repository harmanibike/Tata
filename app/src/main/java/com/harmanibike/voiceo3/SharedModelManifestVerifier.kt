package com.harmanibike.voiceo3

import java.nio.charset.StandardCharsets
import java.security.KeyFactory
import java.security.PublicKey
import java.security.Signature
import java.security.spec.X509EncodedKeySpec
import java.util.Base64

/**
 * Authenticates a parsed shared-model descriptor against a public key embedded
 * in the application. Never pass a key supplied by the manifest or download host.
 *
 * The signed payload is a fixed, versioned UTF-8 representation; JSON whitespace
 * and property order therefore cannot change what is authenticated.
 */
object SharedModelManifestVerifier {
    private const val SIGNATURE_ALGORITHM = "SHA256withECDSA"
    private const val PAYLOAD_FORMAT = "tata-shared-model-release-signed-payload-v1"

    fun verify(
        descriptor: SharedModelReleaseDescriptor,
        pinnedPublicKeyX509Base64: String
    ): Boolean = runCatching {
        require(descriptor.signatureAlgorithm == SIGNATURE_ALGORITHM)
        val encodedKey = Base64.getDecoder().decode(pinnedPublicKeyX509Base64)
        val publicKey: PublicKey = KeyFactory.getInstance("EC")
            .generatePublic(X509EncodedKeySpec(encodedKey))
        val signatureBytes = Base64.getDecoder().decode(descriptor.signatureBase64)
        Signature.getInstance(SIGNATURE_ALGORITHM).run {
            initVerify(publicKey)
            update(canonicalPayload(descriptor))
            verify(signatureBytes)
        }
    }.getOrDefault(false)

    internal fun canonicalPayload(descriptor: SharedModelReleaseDescriptor): ByteArray {
        val fields = listOf(
            PAYLOAD_FORMAT,
            "format=tata-shared-model-release",
            "format_version=1",
            "version=${descriptor.version}",
            "channel=${descriptor.channel}",
            "artifact.file=${descriptor.artifactFile}",
            "artifact.size_bytes=${descriptor.artifactSizeBytes}",
            "artifact.sha256=${descriptor.artifactSha256}",
            "tokenizer.file=${descriptor.tokenizerFile}",
            "tokenizer.sha256=${descriptor.tokenizerSha256}",
            "minimum_app_version_code=${descriptor.minimumAppVersionCode}",
            "runtime=${descriptor.runtime}",
            "signature.algorithm=${descriptor.signatureAlgorithm}"
        )
        return fields.joinToString("\n", postfix = "\n")
            .toByteArray(StandardCharsets.UTF_8)
    }
}
