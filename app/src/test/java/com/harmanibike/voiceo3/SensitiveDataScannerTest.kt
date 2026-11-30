package com.harmanibike.voiceo3

import org.junit.Assert.assertTrue
import org.junit.Test

class SensitiveDataScannerTest {
    @Test
    fun detectsEmailPhoneAndNik() {
        val findings = SensitiveDataScanner.scan(
            listOf(SensitiveDataScanner.Field("catatan", "Hubungi 081234567890 atau tata@example.com. NIK 3201012345678901."))
        )
        val kinds = findings.map { it.kind }.toSet()
        assertTrue(kinds.contains(SensitiveDataScanner.Kind.INDONESIAN_PHONE))
        assertTrue(kinds.contains(SensitiveDataScanner.Kind.EMAIL))
        assertTrue(kinds.contains(SensitiveDataScanner.Kind.INDONESIAN_NIK))
    }

    @Test
    fun ordinaryTextHasNoFindings() {
        val findings = SensitiveDataScanner.scan(
            listOf(SensitiveDataScanner.Field("koreksi", "Tata AI adalah asisten Android yang bekerja offline."))
        )
        assertTrue(findings.isEmpty())
    }
}
