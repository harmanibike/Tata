package com.harmanibike.voiceo3

/** Parses explicit user intent for public web research. */
object ResearchIntent {
    private val prefix = Regex(
        "(?i)^\\s*(?:tolong\\s+)?(?:cari(?:kan)?|telusuri|search)\\s+" +
            "(?:\\d+\\s+)?" +
            "(?:(?:berita|kabar|layanan|jasa|tempat|produk|aplikasi)(?:\\s+(?:terbaru|terkini|hari\\s+ini))?(?:\\s+(?:di\\s+)?(?:internet|web))?|" +
            "(?:di\\s+)?(?:internet|web))\\s*(?:(?:tentang|mengenai|soal|untuk|di)\\s*)?"
    )
    private val requestedCount = Regex(
        "(?i)^\\s*(?:tolong\\s+)?(?:cari(?:kan)?|telusuri|search)\\s+(\\d+)\\s+"
    )
    private val datePhrases = listOf(
        Regex("(?i)\\b(?:dalam\\s+)?24\\s+jam\\s+terakhir\\b") to 1,
        Regex("(?i)\\b(?:dalam\\s+)?7\\s+hari\\s+terakhir\\b") to 7,
        Regex("(?i)\\b(?:dalam\\s+)?30\\s+hari\\s+terakhir\\b") to 30,
        Regex("(?i)\\bminggu\\s+ini\\b") to 7,
        Regex("(?i)\\bbulan\\s+ini\\b") to 30,
        Regex("(?i)\\bhari\\s+ini\\b") to 1
    )

    fun isExplicitWebSearch(rawText: String): Boolean = prefix.containsMatchIn(rawText)

    /**
     * Automatically research unanswered factual questions when the device is online.
     * Conversational commands and casual chat are intentionally excluded.
     */
    fun isFactualQuestion(rawText: String): Boolean {
        val query = rawText.trim().lowercase(java.util.Locale("id", "ID"))
        if (query.length < 8) return false
        val patterns = listOf(
            Regex("\\b(apa|siapa|kapan|dimana|di mana|mengapa|kenapa|bagaimana|berapa)\\b"),
            Regex("\\b(fungsi|manfaat|penyebab|perbedaan|pengertian|definisi|dampak|risiko|cara kerja|cara mengatasi|gejala|penanganan|rekomendasi)\\b")
        )
        return patterns.any { it.containsMatchIn(query) } ||
            query.endsWith("?") && query.split(Regex("\\s+")).size >= 4
    }

    fun isHealthQuestion(rawText: String): Boolean {
        val terms = listOf(
            "kesehatan", "penyakit", "obat", "gejala", "demam", "flu", "influenza",
            "diabetes", "hipertensi", "darah tinggi", "jantung", "stroke", "kanker",
            "infeksi", "virus", "bakteri", "kehamilan", "ibu hamil", "bayi", "anak",
            "dosis", "antibiotik", "vaksin", "imunisasi", "dbd", "dengue", "medis"
        )
        val query = rawText.lowercase(java.util.Locale.ROOT)
        return terms.any { query.contains(it) }
    }

    fun isNewsSearch(rawText: String): Boolean =
        Regex("(?i)\\b(?:berita|kabar|headline)\\b").containsMatchIn(rawText)

    fun resultLimit(rawText: String, default: Int = 5): Int {
        val requested = requestedCount.find(rawText)?.groupValues?.getOrNull(1)?.toIntOrNull()
        return (requested ?: default).coerceIn(1, 10)
    }

    fun dateWindowDays(rawText: String): Int? =
        datePhrases.firstOrNull { (pattern, _) -> pattern.containsMatchIn(rawText) }?.second

    fun cleanQuery(rawText: String): String {
        var query = rawText.replaceFirst(prefix, "").trim()
        datePhrases.forEach { (pattern, _) -> query = query.replace(pattern, " ") }
        return query.replace(Regex("\\s+"), " ").trim()
    }
}

/** Conservative topic relevance scoring shared by news and general web results. */
internal object NewsTopicMatcher {
    private val ignoredTerms = setOf(
        "cari", "carikan", "berita", "kabar", "terbaru", "terkini",
        "hari", "ini", "tentang", "mengenai", "soal", "di", "ke", "dari",
        "dan", "yang", "untuk", "pada", "dengan", "apa", "info", "informasi"
    )

    fun matches(query: String, title: String, description: String): Boolean {
        val terms = tokens(query).filterNot { it in ignoredTerms }.distinct()
        if (terms.isEmpty()) return true
        val haystack = tokens("$title $description").toSet()
        val matched = terms.count { it in haystack }
        // Multi-word queries must match at least half of their meaningful terms;
        // single-term queries must match exactly as a token.
        return matched >= if (terms.size == 1) 1 else (terms.size + 1) / 2
    }

    private fun tokens(value: String): List<String> =
        Regex("[\\p{L}\\p{N}]{2,}").findAll(value.lowercase(java.util.Locale.ROOT))
            .map { it.value }.toList()
}
