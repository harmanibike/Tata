package com.harmanibike.voiceo3

import org.json.JSONArray
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

class MasterKnowledgePackTest {
    private fun loadEntries(): List<KnowledgeEntry> {
        val file = File("src/main/assets/master_knowledge_id_v1.json")
        assertTrue("Bundled Master Database asset must exist", file.isFile)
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
    fun bundledPackHasBroadSchoolAndEverydayCoverage() {
        val entries = loadEntries()
        assertTrue("Expected a useful starter pack, not an empty fixture", entries.size >= 100)
        assertTrue(entries.any { it.question.contains("fotosintesis", ignoreCase = true) })
        assertTrue(entries.any { it.question.contains("anggaran", ignoreCase = true) })
        assertTrue(entries.any { it.question.contains("gempa", ignoreCase = true) })
        assertTrue(entries.all { it.question.isNotBlank() && it.answer.isNotBlank() && it.source.isNotBlank() })
        assertEquals(entries.size, entries.map { it.question.lowercase() }.toSet().size)
    }

    @Test
    fun schoolQuestionCanBeRetrievedFromBundledMasterPack() {
        val matches = KnowledgeMatcher.rank("Apa itu fotosintesis?", loadEntries(), 3)
        assertFalse("Expected the bundled pack to answer a basic school question", matches.isEmpty())
        assertTrue(matches.first().entry.answer.contains("tumbuhan", ignoreCase = true))
    }

    @Test
    fun everydayQuestionCanBeRetrievedFromBundledMasterPack() {
        val matches = KnowledgeMatcher.rank("Bagaimana cara menghemat air di rumah?", loadEntries(), 3)
        assertFalse("Expected the bundled pack to answer an everyday question", matches.isEmpty())
        assertTrue(matches.first().entry.answer.contains("keran", ignoreCase = true))
    }
}
