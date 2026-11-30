package com.harmanibike.voiceo3

import java.security.SecureRandom

/**
 * Generates an opaque filename for encrypted Tata transfers.
 * It deliberately contains no account, person, device, or content identifiers.
 */
internal object AnonymousTransferFileName {
    private const val RANDOM_BYTES = 6
    private val random = SecureRandom()

    fun create(): String {
        val bytes = ByteArray(RANDOM_BYTES).also(random::nextBytes)
        return try {
            "transfer-" + bytes.joinToString("") { "%02X".format(it.toInt() and 0xff) } + ".json"
        } finally {
            bytes.fill(0)
        }
    }
}
