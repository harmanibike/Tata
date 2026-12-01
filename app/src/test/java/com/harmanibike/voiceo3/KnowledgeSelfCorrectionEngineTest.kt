package com.harmanibike.voiceo3

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class KnowledgeSelfCorrectionEngineTest {
    @Test
    fun flagsShortAnswerAndMissingSourceWithoutInventingFacts() {
        val entry = KnowledgeEntry(
            question = "Apa itu garis khatulistiwa?",
            keywords = listOf("khatulistiwa"),
            answer = "Garis khayal",
            source = ""
        )
        val finding = KnowledgeSelfCorrectionEngine.evaluate(listOf(entry)).single()
        assertTrue(finding.issues.any { it.contains("sangat singkat") })
        assertTrue(finding.issues.any { it.contains("Sumber") })
        assertEquals("Garis khayal.", finding.suggestedAnswer)
    }

    @Test
    fun proposesOnlyWhitespaceAndPunctuationCleanup() {
        val entry = KnowledgeEntry(
            question = "Apa itu fotosintesis?",
            keywords = emptyList(),
            answer = "Fotosintesis   adalah proses tumbuhan membuat makanan",
            source = "Buku IPA"
        )
        val finding = KnowledgeSelfCorrectionEngine.evaluate(listOf(entry)).single()
        assertEquals("Fotosintesis adalah proses tumbuhan membuat makanan.", finding.suggestedAnswer)
        assertTrue(finding.issues.any { it.contains("tanpa mengubah isi fakta") })
    }

    @Test
    fun suggestsSentenceEndingWhenOnlyPunctuationIsMissing() {
        val entry = KnowledgeEntry(
            question = "Apa itu gravitasi?",
            keywords = emptyList(),
            answer = "Gravitasi adalah gaya tarik-menarik antar benda",
            source = "Buku IPA"
        )
        val finding = KnowledgeSelfCorrectionEngine.evaluate(listOf(entry)).single()
        assertEquals("Gravitasi adalah gaya tarik-menarik antar benda.", finding.suggestedAnswer)
    }

    @Test
    fun detectsDuplicateQuestionsRegardlessOfCasePunctuationAndSpacing() {
        val entries = listOf(
            KnowledgeEntry("Apa itu Bumi?", emptyList(), "Planet tempat kita tinggal.", "Buku"),
            KnowledgeEntry(" apa   itu bumi ", emptyList(), "Bumi adalah planet.", "Buku")
        )
        val findings = KnowledgeSelfCorrectionEngine.evaluate(entries)
        assertEquals(2, findings.size)
        assertTrue(findings.all { it.issues.any { issue -> issue.contains("duplikat") } })
    }

    @Test
    fun cleanCompleteRecordIsNotFlagged() {
        val entry = KnowledgeEntry(
            "Apa itu fotosintesis?",
            listOf("tumbuhan", "klorofil"),
            "Fotosintesis adalah proses tumbuhan membuat makanan dengan bantuan cahaya.",
            "Buku IPA"
        )
        assertTrue(KnowledgeSelfCorrectionEngine.evaluate(listOf(entry)).isEmpty())
    }

    @Test
    fun suggestedKeywordsAreDerivedFromQuestionAndAnswer() {
        val entry = KnowledgeEntry(
            "Apa itu garis khatulistiwa?",
            emptyList(),
            "Garis khatulistiwa adalah garis khayal yang membagi Bumi.",
            ""
        )
        val finding = KnowledgeSelfCorrectionEngine.evaluate(listOf(entry)).single()
        assertTrue(finding.issues.any { it.contains("Sumber") })
        assertTrue(finding.suggestedKeywords.contains("khatulistiwa"))
    }
}
