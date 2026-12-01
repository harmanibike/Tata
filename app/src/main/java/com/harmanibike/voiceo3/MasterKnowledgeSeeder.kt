package com.harmanibike.voiceo3

import android.content.Context
import org.json.JSONArray

/**
 * Memasang paket Master Database yang ikut dikemas di APK.
 * Seed idempotent: tidak menggandakan baris dan tidak menyentuh data pribadi/Learning Lab.
 */
class MasterKnowledgeSeeder(private val context: Context) {
    fun seedIfNeeded(store: KnowledgeStore): Int {
        val packVersion = 1
        val marker = "master_knowledge_seed_v$packVersion"
        if (store.getSetting(marker) == "complete") return 0

        val raw = context.assets.open("master_knowledge_id_v1.json")
            .bufferedReader(Charsets.UTF_8).use { it.readText() }
        val array = JSONArray(raw)
        require(array.length() in 1..5000) { "Jumlah entri Master Database tidak valid." }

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
                        source = item.optString("source", "Tata AI Master Database ID v1"),
                        category = item.optString("category", "umum")
                    )
                )
            }
        }
        require(items.all { it.question.isNotBlank() && it.answer.isNotBlank() }) {
            "Paket Master Database memiliki pertanyaan atau jawaban kosong."
        }
        val inserted = store.seedMasterKnowledge(items, packVersion)
        store.setSetting(marker, "complete")
        return inserted
    }
}
