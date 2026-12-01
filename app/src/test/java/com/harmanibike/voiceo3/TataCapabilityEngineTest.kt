package com.harmanibike.voiceo3

import org.junit.Assert.*
import org.junit.Test

class TataCapabilityEngineTest {
    private val engine = TataCapabilityEngine()

    @Test
    fun detectsCommonIndonesianCapabilityRequests() {
        assertEquals(TataCapabilityEngine.Capability.EXPLAIN_MORE, engine.detect("Jelaskan lebih rinci"))
        assertEquals(TataCapabilityEngine.Capability.SUMMARIZE, engine.detect("Tolong ringkas"))
        assertEquals(TataCapabilityEngine.Capability.GIVE_EXAMPLE, engine.detect("Berikan contoh penerapan"))
        assertEquals(TataCapabilityEngine.Capability.CAUSE_EFFECT, engine.detect("Apa sebab akibatnya?"))
        assertEquals(TataCapabilityEngine.Capability.UNKNOWN, engine.detect("Halo Tata"))
    }

    @Test
    fun directQuestionsAskingForExamplesAreNotMisroutedAsIllustrations() {
        assertEquals(TataCapabilityEngine.Capability.UNKNOWN, engine.detect("Apa saja contoh energi terbarukan?"))
        assertEquals(TataCapabilityEngine.Capability.UNKNOWN, engine.detect("Sebutkan contoh sumber energi terbarukan"))
        assertEquals(TataCapabilityEngine.Capability.GIVE_EXAMPLE, engine.detect("Berikan contohnya!"))
        assertEquals(TataCapabilityEngine.Capability.GIVE_EXAMPLE, engine.detect("Contohnya?"))
    }

    @Test
    fun detectsShortNaturalFollowUps() {
        assertEquals(TataCapabilityEngine.Capability.GIVE_EXAMPLE, engine.detect("Contohnya?"))
        assertEquals(TataCapabilityEngine.Capability.CAUSE_EFFECT, engine.detect("Kenapa?"))
        assertEquals(TataCapabilityEngine.Capability.CAUSE_EFFECT, engine.detect("Mengapa demikian?"))
        assertEquals(TataCapabilityEngine.Capability.EXPLAIN_MORE, engine.detect("Jelaskan"))
        assertEquals(TataCapabilityEngine.Capability.EXPLAIN_MORE, engine.detect("Bisa lebih lengkap?"))
    }

    @Test
    fun asksForEvidenceBeforeExplainingCausality() {
        val result = engine.develop("Kenapa?", topic = "fotosintesis", verifiedSource = "Tumbuhan membutuhkan cahaya.")
        assertNotNull(result)
        assertTrue(result!!.answer.contains("belum menjelaskan hubungan sebab-akibat"))
    }

    @Test
    fun doesNotInventAnExplanationWhenSourceIsMissing() {
        val result = engine.develop("Jelaskan lebih rinci", topic = "fotosintesis")
        assertNotNull(result)
        assertFalse(result!!.grounded)
        assertTrue(result.answer.contains("perlu jawaban atau sumber awal"))
    }

    @Test
    fun explanationKeepsOnlyTheSuppliedSourceStatements() {
        val source = "Tumbuhan menyerap air melalui akar. Daun menyerap karbon dioksida."
        val result = engine.develop("Jelaskan lebih rinci", "fotosintesis", source)
        assertNotNull(result)
        assertTrue(result!!.grounded)
        assertTrue(result.answer.contains("Tumbuhan menyerap air melalui akar."))
        assertTrue(result.answer.contains("Daun menyerap karbon dioksida."))
        assertTrue(result.answer.contains("bukan menambahkan fakta baru"))
    }

    @Test
    fun summaryUsesTheFirstTwoSourceSentences() {
        val result = engine.develop(
            "Buat ringkasan",
            verifiedSource = "Kalimat pertama. Kalimat kedua. Kalimat ketiga."
        )
        assertNotNull(result)
        assertTrue(result!!.answer.contains("Kalimat pertama. Kalimat kedua."))
        assertFalse(result.answer.contains("Kalimat ketiga."))
    }

    @Test
    fun delegatesExistingCreativeCapabilitiesToLegacyComposer() {
        assertNull(engine.develop("Buatkan rencana untuk belajar Kotlin"))
        assertNull(engine.develop("Berikan ide untuk aplikasi"))
    }
}
