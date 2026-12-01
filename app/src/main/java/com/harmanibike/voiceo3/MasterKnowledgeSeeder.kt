package com.harmanibike.voiceo3

import android.content.Context
import org.json.JSONArray

/**
 * Memasang satu snapshot Master Database terbaru yang sudah mencakup seluruh materi.
 * Database dikemas di APK dan tersedia offline sejak aplikasi pertama dijalankan.
 */
class MasterKnowledgeSeeder(private val context: Context) {
    private val marker = "master_knowledge_seed_latest_v2"
    private val packVersion = 2

    fun seedIfNeeded(store: KnowledgeStore): Int {
        if (store.getSetting(marker) == "complete") return 0
        val items = readBundledItems()
        val inserted = store.seedMasterKnowledge(items, packVersion)
        store.setSetting(marker, "complete")
        return inserted
    }

    /** Pulihkan Master Database ke snapshot bawaan APK tanpa menyentuh data pribadi. */
    fun resetToBundledPack(store: KnowledgeStore): Int {
        val items = readBundledItems()
        val inserted = store.replaceMasterKnowledge(items, packVersion)
        store.setSetting(marker, "complete")
        return inserted
    }

    private fun readBundledItems(): List<MasterKnowledgeItem> {
        val raw = context.assets.open("master_knowledge_id_v2.json")
            .bufferedReader(Charsets.UTF_8).use { it.readText() }
        val array = JSONArray(raw)
        require(array.length() in 1..5000) { "Jumlah entri Master Database terbaru tidak valid." }

        val items = buildList {
            for (index in 0 until array.length()) {
                val item = array.getJSONObject(index)
                val keywordsJson = item.optJSONArray("keywords")
                val keywords = buildList {
                    if (keywordsJson != null) {
                        for (keywordIndex in 0 until keywordsJson.length()) {
                            val keyword = keywordsJson.optString(keywordIndex).trim()
                            if (keyword.isNotEmpty()) add(keyword)
                        }
                    }
                }
                add(
                    MasterKnowledgeItem(
                        question = item.optString("question").trim(),
                        keywords = keywords,
                        answer = item.optString("answer").trim(),
                        source = item.optString("source", "Tata AI Master Database ID terbaru"),
                        category = item.optString("category", "umum")
                    )
                )
            }
        }
        require(items.all { it.question.isNotBlank() && it.answer.isNotBlank() }) {
            "Master Database terbaru memiliki pertanyaan atau jawaban kosong."
        }
        require(items.map { it.question.trim().lowercase() }.toSet().size == items.size) {
            "Master Database terbaru memiliki pertanyaan duplikat."
        }
        return items
    }
}
