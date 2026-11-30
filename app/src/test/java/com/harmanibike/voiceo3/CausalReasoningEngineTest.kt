package com.harmanibike.voiceo3

import org.junit.Assert.*
import org.junit.Test

class CausalReasoningEngineTest {
    private val engine = CausalReasoningEngine()

    @Test fun identifiesCausalClaimWithoutPretendingItIsVerified() {
        val r = engine.analyze("Hujan menyebabkan jalan menjadi licin")!!
        assertEquals(CausalReasoningEngine.RelationType.CAUSAL_CLAIM, r.type)
        assertTrue(r.cause!!.contains("hujan"))
        assertTrue(r.effect!!.contains("jalan"))
        assertTrue(r.caveat.contains("bukan verifikasi"))
    }
    @Test fun recognizesBecauseStructure() {
        val r = engine.analyze("Motor sulit hidup karena aki lemah")!!
        assertEquals(CausalReasoningEngine.RelationType.CAUSAL_CLAIM, r.type)
        assertEquals("aki lemah", r.cause)
        assertEquals("motor sulit hidup", r.effect)
    }
    @Test fun separatesCorrelationFromCausation() {
        val r = engine.analyze("Penjualan berkaitan dengan cuaca")!!
        assertEquals(CausalReasoningEngine.RelationType.CORRELATION_ONLY, r.type)
        assertTrue(r.caveat.contains("Korelasi tidak otomatis"))
    }
    @Test fun recognizesModusPonens() {
        val r = engine.analyze("Jika mesin panas, maka kipas menyala, mesin panas, maka kipas menyala")!!
        assertEquals(CausalReasoningEngine.RelationType.CONDITIONAL_VALID, r.type)
    }
    @Test fun rejectsAffirmingTheConsequent() {
        val r = engine.analyze("Jika mesin panas, maka kipas menyala, kipas menyala, maka mesin panas")!!
        assertEquals(CausalReasoningEngine.RelationType.CONDITIONAL_INVALID, r.type)
        assertTrue(r.caveat.contains("penyebab lain"))
    }
    @Test fun rejectsDenyingTheAntecedent() {
        val r = engine.analyze("Jika mesin panas, maka kipas menyala, tidak mesin panas, maka tidak kipas menyala")!!
        assertEquals(CausalReasoningEngine.RelationType.CONDITIONAL_INVALID, r.type)
    }
    @Test fun recognizesModusTollens() {
        val r = engine.analyze("Jika mesin panas, maka kipas menyala, tidak kipas menyala, maka tidak mesin panas")!!
        assertEquals(CausalReasoningEngine.RelationType.CONDITIONAL_VALID, r.type)
    }
    @Test fun asksForContextInsteadOfInventingCause() {
        val r = engine.analyze("Mengapa hal itu terjadi?")!!
        assertEquals(CausalReasoningEngine.RelationType.INSUFFICIENT_INFORMATION, r.type)
        assertTrue(r.caveat.contains("tidak akan mengarang"))
    }
    @Test fun ignoresUnrelatedText() { assertNull(engine.analyze("Selamat pagi Tata")) }
}
