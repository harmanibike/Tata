package com.harmanibike.voiceo3

import java.net.URL
import java.util.Locale

/**
 * Lightweight evidence triage for web research.
 * Domain labels are heuristics, not a guarantee that a page is accurate.
 */
internal object ResearchEvidenceAnalyzer {
    fun sourceLabel(rawUrl: String): String {
        val host = runCatching { URL(rawUrl).host.lowercase(Locale.ROOT).removePrefix("www.") }
            .getOrDefault("")
        return when {
            host == "who.int" || host.endsWith(".who.int") ||
                host == "cdc.gov" || host.endsWith(".cdc.gov") ||
                host == "nhs.uk" || host.endsWith(".nhs.uk") ->
                "Organisasi kesehatan resmi (tetap periksa isi dan tanggal)"
            host.endsWith(".go.id") || host == "go.id" ||
                host.endsWith(".gov") || host.contains(".gov.") ->
                "Domain pemerintah (tetap periksa isi dan tanggal)"
            host.endsWith(".ac.id") || host.endsWith(".edu") ->
                "Domain pendidikan (tetap periksa penulis dan isi)"
            else -> "Situs umum (perlu verifikasi tambahan)"
        }
    }

    fun authorityScore(rawUrl: String): Int {
        val host = runCatching { URL(rawUrl).host.lowercase(Locale.ROOT).removePrefix("www.") }
            .getOrDefault("")
        return when {
            host == "who.int" || host.endsWith(".who.int") ||
                host == "cdc.gov" || host.endsWith(".cdc.gov") ||
                host == "nhs.uk" || host.endsWith(".nhs.uk") -> 3
            host.endsWith(".go.id") || host.endsWith(".gov") -> 2
            host.endsWith(".ac.id") || host.endsWith(".edu") -> 1
            else -> 0
        }
    }

    /**
     * Finds near-matching statements across different pages.
     * Similar wording is evidence of overlap only, not proof of truth or independence.
     */
    fun compareStatements(sourceTexts: List<String>, limit: Int = 3): List<String> {
        val stopWords = setOf(
            "yang", "dan", "atau", "untuk", "dengan", "dari", "pada", "dalam", "adalah",
            "akan", "bisa", "dapat", "juga", "lebih", "saat", "oleh", "karena",
            "para", "agar", "sebagai", "tersebut", "ini", "itu", "the", "and", "for",
            "with", "from", "that", "this", "are", "was", "were", "have", "has"
        )
        fun tokens(sentence: String): Set<String> =
            Regex("[\\p{L}\\p{N}]{3,}").findAll(sentence.lowercase(Locale.ROOT))
                .map { it.value }.filterNot { it in stopWords }.toSet()

        val sentences = sourceTexts.map { text ->
            text.split(Regex("(?<=[.!?])\\s+|\\n+"))
                .map { it.trim() }
                .filter { it.length >= 35 }
                .map { it.take(320) to tokens(it) }
                .filter { it.second.size >= 5 }
        }
        val matches = mutableListOf<String>()
        for (left in sentences.indices) {
            for (right in left + 1 until sentences.size) {
                for ((sentence, leftTokens) in sentences[left]) {
                    val best = sentences[right].map { candidate ->
                        val intersection = leftTokens.intersect(candidate.second).size
                        val union = leftTokens.union(candidate.second).size.coerceAtLeast(1)
                        Triple(candidate.first, intersection.toDouble() / union, intersection)
                    }.maxByOrNull { it.second }
                    if (best != null && best.second >= 0.55 && best.third >= 5) {
                        val negationTerms = setOf("tidak", "bukan", "belum", "tanpa", "never", "not", "no")
                        val leftNegated = leftTokens.any { it in negationTerms }
                        val rightNegated = best.first.lowercase(Locale.ROOT).let { candidate ->
                            Regex("[\\p{L}\\p{N}]{3,}").findAll(candidate)
                                .map { it.value }.any { it in negationTerms }
                        }
                        val note = if (leftNegated != rightNegated) {
                            "INDIKASI PERBEDAAN (ada/tidaknya penyangkalan berbeda; perlu baca konteks lengkap)"
                        } else {
                            "Kemiripan istilah, belum membuktikan kesepakatan fakta"
                        }
                        matches += "Sumber ${left + 1} dan ${right + 1}: $note. Pernyataan: “${sentence.take(170)}”"
                        if (matches.size >= limit.coerceIn(1, 5)) return matches.distinct()
                    }
                }
            }
        }
        return matches.distinct()
    }
    /**
     * Extracts sentences that explicitly contain a number and a recognizable
     * unit/date/measure cue. This is transcription of page text, not validation.
     */
    fun extractNumericStatements(sourceTexts: List<String>, limit: Int = 8): List<String> {
        val cue = Regex(
            "(%|\\\\bpersen\\\\b|\\\\btahun\\\\b|\\\\btanggal\\\\b|\\\\b(januari|februari|maret|april|mei|juni|juli|agustus|september|oktober|november|desember)\\\\b|\\\\brp\\\\b|\\\\brupiah\\\\b|\\\\busd\\\\b|\\\\bidr\\\\b|\\\\bdolar\\\\b|\\\\bjuta\\\\b|\\\\bmiliar\\\\b|\\\\btriliun\\\\b|\\\\b(km|kg|gram|meter|liter)\\\\b|°\\\\s?[cCfF]|\\\\bkasus\\\\b|\\\\borang\\\\b|\\\\bunit\\\\b|\\\\bhari\\\\b|\\\\bbulan\\\\b)",
            RegexOption.IGNORE_CASE
        )
        val output = mutableListOf<String>()
        sourceTexts.forEachIndexed { index, source ->
            source.split(Regex("(?<=[.!?])\\\\s+|\\\\n+"))
                .map { it.trim() }
                .filter { it.length >= 12 && it.any(Char::isDigit) && cue.containsMatchIn(it) }
                .forEach { sentence ->
                    val item = "Sumber ${index + 1}: ${sentence.take(240)}"
                    if (item !in output) output += item
                }
        }
        return output.take(limit.coerceIn(1, 12))
    }

}
