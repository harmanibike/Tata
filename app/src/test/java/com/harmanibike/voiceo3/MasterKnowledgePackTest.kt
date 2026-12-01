package com.harmanibike.voiceo3

import org.json.JSONArray
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

class MasterKnowledgePackTest {
    private fun loadLatestEntries(): List<KnowledgeEntry> {
        val file = File("src/main/assets/master_knowledge_id_v2.json")
        assertTrue("Latest bundled Master Database asset must exist", file.isFile)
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

    @Test
    fun latestDatabaseIsCompleteAndContainsPreviousAndNewTopics() {
        val entries = loadLatestEntries()
        assertTrue("Latest database must include all current materials", entries.size >= 215)
        assertTrue(entries.all {
            it.question.isNotBlank() && it.answer.isNotBlank() && it.source.isNotBlank()
        })
        assertEquals(entries.size, entries.map { it.question.lowercase() }.toSet().size)
        assertTrue(entries.any { it.question.contains("fotosintesis", ignoreCase = true) })
        assertTrue(entries.any { it.question.contains("anggaran", ignoreCase = true) })
        assertTrue(entries.any { it.question.contains("gempa", ignoreCase = true) })
        assertTrue(entries.any { it.question.contains("median", ignoreCase = true) })
        assertTrue(entries.any { it.question.contains("Hukum Newton", ignoreCase = true) })
        assertTrue(entries.any { it.question.contains("phishing", ignoreCase = true) })
        assertTrue(entries.any { it.question.contains("tas siaga", ignoreCase = true) })
    }

    @Test
    fun latestDatabaseCanRetrieveSchoolQuestion() {
        val matches = KnowledgeMatcher.rank("Apa yang dimaksud median?", loadLatestEntries(), 3)
        assertFalse("Expected latest database to answer a school question", matches.isEmpty())
        assertTrue(matches.first().entry.answer.contains("nilai tengah", ignoreCase = true))
    }

    @Test
    fun latestDatabaseCanRetrieveEverydaySafetyQuestion() {
        val matches = KnowledgeMatcher.rank(
            "Apa yang dilakukan jika mencium bau gas di rumah?", loadLatestEntries(), 3
        )
        assertFalse("Expected latest database to answer an everyday safety question", matches.isEmpty())
        assertTrue(matches.first().entry.answer.contains("sakelar", ignoreCase = true))
    }
}
