package com.harmanibike.voiceo3

import org.json.JSONArray
import org.json.JSONObject

data class TataDataBackup(
    val knowledgeJson: String,
    val learningRecords: List<TransferLearningRecord>,
    val knowledgeCount: Int
)

/**
 * One portable, versioned backup for active knowledge and Learning Lab.
 * Conversation history and device settings are intentionally excluded.
 */
object TataDataBridge {
    const val FORMAT = "tata-ai-full-backup"
    const val SCHEMA_VERSION = 1
    const val MAX_KNOWLEDGE_RECORDS = 10_000
    const val MAX_LEARNING_RECORDS = LearningLabTransfer.MAX_RECORDS

    fun encode(
        knowledge: List<KnowledgeEntry>,
        learning: List<LearningRecord>,
        exportedAt: Long = System.currentTimeMillis()
    ): String {
        require(knowledge.size <= MAX_KNOWLEDGE_RECORDS) { "Jumlah pengetahuan terlalu banyak." }
        require(learning.size <= MAX_LEARNING_RECORDS) { "Jumlah catatan Learning Lab terlalu banyak." }
        val knowledgeArray = JSONArray()
        knowledge.forEach { entry ->
            require(entry.question.isNotBlank() && entry.answer.isNotBlank()) {
                "Pengetahuan kosong tidak dapat dicadangkan."
            }
            knowledgeArray.put(
                JSONObject()
                    .put("question", entry.question)
                    .put("keywords", JSONArray(entry.keywords))
                    .put("answer", entry.answer)
                    .put("source", entry.source)
            )
        }
        val learningJson = JSONObject(LearningLabTransfer.encode(learning, exportedAt))
        return JSONObject()
            .put("format", FORMAT)
            .put("schemaVersion", SCHEMA_VERSION)
            .put("exportedAt", exportedAt)
            .put("knowledge", knowledgeArray)
            .put("learningLab", learningJson)
            .toString(2)
    }

    fun isBackup(json: String): Boolean = runCatching {
        JSONObject(json).optString("format") == FORMAT
    }.getOrDefault(false)

    fun decode(json: String): TataDataBackup {
        val root = JSONObject(json)
        require(root.optString("format") == FORMAT) { "Ini bukan cadangan lengkap Tata AI." }
        require(root.optInt("schemaVersion", -1) == SCHEMA_VERSION) {
            "Versi format cadangan tidak didukung."
        }
        val exportedAt = root.optLong("exportedAt", 0L)
        require(exportedAt > 0L && exportedAt <= System.currentTimeMillis() + 86_400_000L) {
            "Waktu cadangan tidak valid."
        }
        val knowledge = root.optJSONArray("knowledge")
            ?: throw IllegalArgumentException("Data pengetahuan tidak ditemukan.")
        require(knowledge.length() <= MAX_KNOWLEDGE_RECORDS) { "Jumlah pengetahuan melebihi batas." }
        val validated = JSONArray()
        for (index in 0 until knowledge.length()) {
            val item = knowledge.optJSONObject(index)
                ?: throw IllegalArgumentException("Pengetahuan ke-${index + 1} tidak valid.")
            val question = item.optString("question").trim()
            val answer = item.optString("answer").trim()
            require(question.isNotBlank() && answer.isNotBlank()) {
                "Pertanyaan atau jawaban pengetahuan ke-${index + 1} kosong."
            }
            val keywords = item.optJSONArray("keywords") ?: JSONArray()
            val cleanKeywords = JSONArray()
            for (keywordIndex in 0 until keywords.length()) {
                val keyword = keywords.optString(keywordIndex).trim()
                if (keyword.isNotBlank()) cleanKeywords.put(keyword)
            }
            validated.put(
                JSONObject()
                    .put("question", question)
                    .put("keywords", cleanKeywords)
                    .put("answer", answer)
                    .put("source", item.optString("source").take(1000))
            )
        }
        val learningObject = root.optJSONObject("learningLab")
            ?: throw IllegalArgumentException("Data Learning Lab tidak ditemukan.")
        val learningRecords = LearningLabTransfer.decode(learningObject.toString())
        return TataDataBackup(validated.toString(), learningRecords, validated.length())
    }
}
