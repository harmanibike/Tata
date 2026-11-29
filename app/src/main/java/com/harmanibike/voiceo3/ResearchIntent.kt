package com.harmanibike.voiceo3

/** Detects deliberate user requests to search the public web. */
object ResearchIntent {
    private val prefix = Regex(
        "(?i)^\\s*(?:tolong\\s+)?(?:cari|telusuri|search)\\s+(?:(?:berita|kabar)(?:\\s+(?:terbaru|terkini|hari\\s+ini))?(?:\\s+(?:di\\s+)?(?:internet|web))?|(?:di\\s+)?(?:internet|web))\\s*(?:(?:tentang|mengenai|soal)\\s*)?"
    )

    fun isExplicitWebSearch(rawText: String): Boolean = prefix.containsMatchIn(rawText)

    fun cleanQuery(rawText: String): String =
        rawText.replaceFirst(prefix, "")
            .trim()
            .ifBlank { rawText.trim() }
}
