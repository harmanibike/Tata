package com.harmanibike.voiceo3

import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class TataLogicReasoningEngineTest {
    private val engine = TataLogicReasoningEngine()

    @Test fun labelsHypotheticalWithoutCallingItFact() {
        val answer = engine.analyze("Jika ayam berubah menjadi batu, apa artinya?")!!
        assertTrue(answer.contains("HIPOTESIS/PENGANDAIAN"))
        assertTrue(answer.contains("dunia nyata"))
    }

    @Test fun distinguishesFictionFromRealWorldClaim() {
        val answer = engine.analyze("Dalam cerita fiksi, ayam disulap menjadi batu")!!
        assertTrue(answer.contains("FIKSI/FANTASI"))
        assertTrue(answer.contains("aturan cerita"))
    }

    @Test fun explainsContradictionWithContext() {
        val answer = engine.analyze("Jika saya mati, saya berbicara")!!
        assertTrue(answer.contains("pertentangan"))
        assertTrue(answer.contains("rekaman suara"))
    }

    @Test fun checksSimpleValidImplication() {
        val answer = engine.analyze("Semua kucing adalah hewan, maka semua kucing adalah hewan")!!
        assertTrue(answer.contains("valid secara bentuk"))
        assertTrue(answer.contains("premis awal benar"))
    }

    @Test fun leavesUnrecognizedQuestionsToOtherEngines() {
        assertTrue(engine.analyze("Siapa presiden Indonesia?") == null)
    }

    @Test fun asksForStatementWhenClassificationHasNoTarget() {
        val answer = engine.analyze("Bedakan fakta dan fiksi")!!
        assertNotNull(answer)
        assertTrue(answer.contains("Kirimkan"))
    }
}
