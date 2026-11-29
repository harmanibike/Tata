package com.harmanibike.voiceo3

import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class AnonymousTransferFileNameTest {
    @Test
    fun generatedFilenameIsGenericAndContainsNoPersonalIdentifier() {
        val filename = AnonymousTransferFileName.create()
        assertTrue(filename.matches(Regex("transfer-[A-F0-9]{12}\\\\.json")))
        assertTrue(!filename.contains("user", ignoreCase = true))
        assertTrue(!filename.contains("device", ignoreCase = true))
    }

    @Test
    fun eachExportGetsANewOpaqueFilename() {
        assertNotEquals(AnonymousTransferFileName.create(), AnonymousTransferFileName.create())
    }
}
