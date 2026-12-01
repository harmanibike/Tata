package com.harmanibike.voiceo3

import org.json.JSONArray
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

class MasterKnowledgePackTest {
    private fun loadEntries(version: Int): List<KnowledgeEntry> {
        val file = File("src/main/assets/master_knowledge_id_v" + version + ".json")
        assertTrue("Bundled Master Database V" + version + " asset must exist", file.isFile)
        val array = JSONArray(file.readText(Charsets.UTF_8))
        return (0 until array.length()).map { index ->
            val item = array.getJSONObject(index)
            val keywords = item.getJSONArray("keywords")
            KnowledgeEntry(
                question = item.getString("question"),
                keywords = (0 until keywords.length()).map { keywords.getString(it) },
                answer = item.getString("answer"),
                source = item.getString("source")
            )
        }
    }

    private fun assertPackIsValid(entries: List<KnowledgeEntry>, minimum: Int) {
        assertTrue("Expected a useful knowledge pack", entries.size >= minimum)
        assertTrue(entries.all {
            it.question.isNotBlank() && it.answer.isNotBlank() && it.source.isNotBlank()
        })
        assertEquals(entries.size, entries.map { it.question.lowercase() }.toSet().size)
    }

    @Test
    fun v1PackRemainsAvailableAsBaselineAndRollback() {
        val entries = loadEntries(1)
        assertPackIsValid(entries, 100)
        assertTrue(entries.any { it.question.contains("fotosintesis", ignoreCase = true) })
        assertTrue(entries.any { it.question.contains("anggaran", ignoreCase = true) })
        assertTrue(entries.any { it.question.contains("gempa", ignoreCase = true) })
    }

    @Test
    fun v2PackAddsNewSchoolAndEverydayTopics() {
        val entries = loadEntries(2)
        assertPackIsValid(entries, 100)
        assertTrue(entries.any { it.question.contains("median", ignoreCase = true) })
        assertTrue(entries.any { it.question.contains("Hukum Newton", ignoreCase = true) })
        assertTrue(entries.any { it.question.contains("phishing", ignoreCase = true) })
        assertTrue(entries.any { it.question.contains("tas siaga", ignoreCase = true) })
    }

    @Test
    fun v2SchoolQuestionCanBeRetrieved() {
        val matches = KnowledgeMatcher.rank("Bagaimana menghitung median?", loadEntries(2), 3)
        assertFalse("Expected V2 to answer a school question", matches.isEmpty())
        assertTrue(matches.first().entry.answer.contains("nilai tengah", ignoreCase = true))
    }

    @Test
    fun v2EverydayQuestionCanBeRetrieved() {
        val matches = KnowledgeMatcher.rank("Apa yang dilakukan jika mencium bau gas di rumah?", loadEntries(2), 3)
        assertFalse("Expected V2 to answer an everyday safety question", matches.isEmpty())
        assertTrue(matches.first().entry.answer.contains("sakelar", ignoreCase = true))
    }
}
