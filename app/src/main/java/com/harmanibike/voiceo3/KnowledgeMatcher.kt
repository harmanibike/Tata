package com.harmanibike.voiceo3

import java.util.Locale

data class KnowledgeMatch(
    val entry: KnowledgeEntry,
    val score: Double
)

/**
 * Conservative local retrieval over approved knowledge entries.
 * It ranks textual overlap only; it does not infer truth or create new facts.
 */
object KnowledgeMatcher {
    private val stopWords = setOf(
        "apa", "siapa", "kapan", "dimana", "di", "ke", "dari", "yang", "dan",
        "atau", "itu", "ini", "adalah", "ialah", "dengan", "untuk", "pada",
        "bagaimana", "mengapa", "kenapa", "tolong", "jelaskan", "sebutkan",
        "the", "a", "an", "is", "are", "of", "to", "and", "in"
    )

    fun rank(query: String, entries: List<KnowledgeEntry>, limit: Int = 3): List<KnowledgeMatch> {
        val queryNormalized = normalize(query)
        val queryTokens = tokens(query)
        if (queryNormalized.isBlank() || limit <= 0) return emptyList()

        return entries.mapNotNull { entry ->
            val questionNormalized = normalize(entry.question)
            val allTerms = listOf(entry.question) + entry.keywords
            val entryTokens = allTerms.flatMap(::tokens).toSet()
            val overlap = queryTokens.intersect(entryTokens)
            val exactPhrase = questionNormalized == queryNormalized
            // Avoid treating a broad one-word substring (for example, "sepeda")
            // as sufficient evidence. A single-token phrase must be distinctive.
            val phraseIsSpecific = queryTokens.size >= 2 ||
                (queryTokens.size == 1 && queryTokens.first().length >= 7)
            // "Tata AI" adalah nama entitas khusus. Izinkan pertanyaan
            // seperti "apa itu Tata AI?" menemukan catatan berjudul "Tata AI",
            // tanpa melonggarkan pencocokan satu kata umum untuk topik lain.
            val namedEntityPhrase = queryNormalized.contains("tata ai") &&
                questionNormalized.contains("tata ai")
            val containsPhrase = namedEntityPhrase || (phraseIsSpecific && (
                questionNormalized.contains(queryNormalized) ||
                    queryNormalized.contains(questionNormalized).takeIf { questionNormalized.length >= 8 } == true
                ))
            val coverage = overlap.size.toDouble() / queryTokens.size.toDouble()
            val specificity = overlap.sumOf { token -> if (token.length >= 7) 1.5 else 1.0 }
            val score = when {
                exactPhrase -> 100.0
                namedEntityPhrase -> 30.0 + coverage * 10.0
                containsPhrase -> 20.0 + coverage * 10.0
                overlap.isEmpty() -> 0.0
                else -> coverage * 10.0 + specificity
            }
            val enoughEvidence = exactPhrase || namedEntityPhrase ||
                (queryTokens.isNotEmpty() && containsPhrase) ||
                (overlap.size >= 2 && coverage >= 0.5) ||
                // A short paraphrase may share only one distinctive technical term
                // (for example, "mekanisme ratchet"). Allow that narrow case.
                (overlap.size == 1 && queryTokens.size <= 3 && overlap.first().length >= 7 && overlap.first() !in canonicalTerms.values)
            if (enoughEvidence && score > 0.0) KnowledgeMatch(entry, score) else null
        }.sortedByDescending { it.score }.take(limit)
    }

    /**
     * Small, deterministic Indonesian paraphrase map. Both the question and
     * stored keywords pass through it, so equivalent wording shares evidence.
     * Keep this conservative: it normalizes common wording, not factual meaning.
     */
    private val canonicalTerms = mapOf(
        "fungsi" to "manfaat",
        "fungsinya" to "manfaat",
        "kegunaan" to "manfaat",
        "gunanya" to "manfaat",
        "tujuan" to "manfaat",
        "tujuannya" to "manfaat",
        "mekanisme" to "mekanisme",
        "bekerja" to "mekanisme",
        "kerjanya" to "mekanisme",
        "operasi" to "mekanisme",
        "perbedaan" to "beda",
        "bedanya" to "beda",
        "berbeda" to "beda",
        "menggunakan" to "gunakan",
        "memakai" to "gunakan",
        "dipakai" to "gunakan",
        "digunakan" to "gunakan"
    )

    private fun tokens(value: String): Set<String> =
        normalize(value).split(' ')
            .filter { it.length >= 3 && it !in stopWords }
            .map { canonicalTerms[it] ?: it }
            .toSet()

    private fun normalize(value: String): String =
        value.lowercase(Locale("id", "ID"))
            .replace(Regex("[^a-z0-9 ]"), " ")
            .replace(Regex("\\s+"), " ")
            .trim()
}


/**
 * Builds lightweight retrieval hints from a human-reviewed Learning Lab entry.
 * These terms improve local lookup only; they do not verify facts or train model weights.
 */
object LearningKeywordExtractor {
    private val ignored = setOf(
        "yang", "dan", "atau", "untuk", "dengan", "dari", "pada", "dalam", "adalah",
        "ialah", "akan", "bisa", "dapat", "tidak", "juga", "lebih", "saat", "oleh",
        "karena", "apa", "siapa", "kapan", "dimana", "bagaimana", "mengapa", "kenapa",
        "tolong", "jelaskan", "sebutkan", "tentang", "mereka", "kami", "kita", "anda",
        "saya", "serta", "agar", "maka", "jika", "the", "and", "for", "with", "from",
        "this", "that", "are", "was", "were", "have", "has"
    )

    fun extract(question: String, reviewedAnswer: String, limit: Int = 20): List<String> {
        if (limit <= 0) return emptyList()
        val questionTerms = tokens(question)
        val answerTerms = tokens(reviewedAnswer)
        val ranked = linkedMapOf<String, Int>()
        questionTerms.forEach { ranked[it] = 4 }
        answerTerms.forEach { term -> ranked[term] = (ranked[term] ?: 0) + 1 }
        return ranked.entries
            .sortedWith(compareByDescending<Map.Entry<String, Int>> { it.value }.thenByDescending { it.key.length })
            .take(limit)
            .map { it.key }
    }

    private fun tokens(value: String): List<String> =
        Regex("[\\p{L}]{4,}")
            .findAll(value.lowercase(Locale("id", "ID")))
            .map { it.value }
            .filterNot { it in ignored }
            .distinct()
            .toList()
}
