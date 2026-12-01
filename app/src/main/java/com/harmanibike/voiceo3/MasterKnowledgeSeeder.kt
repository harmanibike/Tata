package com.harmanibike.voiceo3

import android.content.Context
import org.json.JSONArray

/**
 * Memasang paket Master Database yang dikemas di APK.
 * Setiap versi memiliki marker sendiri agar upgrade menambahkan paket baru
 * tanpa menggandakan paket lama atau menyentuh pengetahuan pribadi/Learning Lab.
 */
class MasterKnowledgeSeeder(private val context: Context) {
    fun seedIfNeeded(store: KnowledgeStore): Int {
        var totalInserted = 0
        listOf(1, 2).forEach { packVersion ->
            val marker = "master_knowledge_seed_v" + packVersion
            if (store.getSetting(marker) == "complete") return@forEach

            val assetName = "master_knowledge_id_v" + packVersion + ".json"
            val raw = context.assets.open(assetName)
                .bufferedReader(Charsets.UTF_8).use { it.readText() }
            val array = JSONArray(raw)
            require(array.length() in 1..5000) {
                "Jumlah entri Master Database V" + packVersion + " tidak valid."
            }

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
                            source = item.optString(
                                "source",
                                "Tata AI Master Database ID V" + packVersion
                            ),
                            category = item.optString("category", "umum")
                        )
                    )
                }
            }
            require(items.all { it.question.isNotBlank() && it.answer.isNotBlank() }) {
                "Paket Master Database V" + packVersion + " memiliki pertanyaan atau jawaban kosong."
            }
            require(items.map { it.question.trim().lowercase() }.toSet().size == items.size) {
                "Paket Master Database V" + packVersion + " memiliki pertanyaan duplikat."
            }

            totalInserted += store.seedMasterKnowledge(items, packVersion)
            store.setSetting(marker, "complete")
        }
        return totalInserted
    }
}
