package com.harmanibike.voiceo3

/** Detects deliberate user requests to search the public web. */
object ResearchIntent {
    private val prefix = Regex(
        "(?i)^\\s*(?:tolong\\s+)?(?:cari(?:kan)?|telusuri|search)\\s+" +
            "(?:(?:berita|kabar)(?:\\s+(?:terbaru|terkini|hari\\s+ini))?(?:\\s+(?:di\\s+)?(?:internet|web))?|" +
            "(?:di\\s+)?(?:internet|web))\\s*(?:(?:tentang|mengenai|soal)\\s*)?"
    )

    fun isExplicitWebSearch(rawText: String): Boolean = prefix.containsMatchIn(rawText)

    fun cleanQuery(rawText: String): String =
        rawText.replaceFirst(prefix, "").trim().ifBlank { rawText.trim() }
}

/** Conservative topic check so unrelated headlines are not presented as requested news. */
internal object NewsTopicMatcher {
    private val ignoredTerms = setOf(
        "cari", "carikan", "berita", "kabar", "terbaru", "terkini",
        "hari", "ini", "tentang", "mengenai", "soal", "di", "ke", "dari",
        "dan", "yang", "untuk", "pada", "dengan", "apa", "info", "informasi"
    )

    fun matches(query: String, title: String, description: String): Boolean {
        val terms = tokens(query).filterNot { it in ignoredTerms }
        if (terms.isEmpty()) return true
        val haystack = tokens("$title $description").toSet()
        return terms.any { it in haystack }
    }

    private fun tokens(value: String): List<String> =
        Regex("[\\p{L}\\p{N}]{2,}").findAll(value.lowercase(java.util.Locale.ROOT))
            .map { it.value }.toList()
}
