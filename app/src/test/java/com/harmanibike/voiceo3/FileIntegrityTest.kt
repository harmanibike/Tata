package com.harmanibike.voiceo3

import java.io.File
import java.security.MessageDigest
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class FileIntegrityTest {
    @Test
    fun verifiesExpectedSha256() {
        val file = File.createTempFile("tata-model", ".bin")
        try {
            file.writeText("Tata AI model pack")
            val expected = MessageDigest.getInstance("SHA-256")
                .digest("Tata AI model pack".toByteArray())
                .joinToString("") { "%02x".format(it.toInt() and 0xff) }

            assertTrue(FileIntegrity.matchesSha256(file, expected))
            assertFalse(FileIntegrity.matchesSha256(file, "0".repeat(64)))
            assertFalse(FileIntegrity.matchesSha256(file, "not-a-hash"))
        } finally {
            file.delete()
        }
    }
}
