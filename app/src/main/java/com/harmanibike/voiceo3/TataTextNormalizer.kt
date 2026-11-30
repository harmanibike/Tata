package com.harmanibike.voiceo3

import java.util.Locale

/**
 * Conservative offline spelling normalization for Indonesian questions.
 *
 * Only high-confidence, single-token corrections are applied. Original user text
 * remains untouched by callers; ambiguous words and unknown technical terms pass through.
 */
object TataTextNormalizer {
    data class Result(
        val original: String,
        val normalized: String,
        val corrections: List<Pair<String, String>>
    ) {
        val changed: Boolean get() = corrections.isNotEmpty()
    }

    private val commonTypos = mapOf(
        "kenpa" to "kenapa",
        "knapa" to "kenapa",
        "mengpa" to "mengapa",
        "bagaimna" to "bagaimana",
        "bagimana" to "bagaimana",
        "bgmn" to "bagaimana",
        "pungsi" to "fungsi",
        "penyebap" to "penyebab",
        "penyebabnnya" to "penyebabnya",
        "dampaknnya" to "dampaknya",
        "pengertianx" to "pengertian",
        "jelaskn" to "jelaskan",
        "jelasin" to "jelaskan",
        "idup" to "hidup",
        "ngidupin" to "menghidupkan",
        "dihidupkn" to "dihidupkan",
        "menyalkn" to "menyalakan",
        "alternatr" to "alternator",
        "karburaror" to "karburator",
        "karburtor" to "karburator",
        "injektorr" to "injektor",
        "akiih" to "aki"
    )

    // Common conversational forms with a stable standard equivalent.
    // Ambiguous abbreviations (for example "km", "sy", "dr") are intentionally excluded.
    private val colloquialForms = mapOf(
        "gimana" to "bagaimana",
        "gmn" to "bagaimana",
        "kalo" to "kalau",
        "klo" to "kalau",
        "nggak" to "tidak",
        "enggak" to "tidak",
        "gak" to "tidak",
        "ga" to "tidak",
        "udah" to "sudah",
        "dah" to "sudah",
        "bgt" to "banget",
        "aja" to "saja",
        "tp" to "tapi",
        "utk" to "untuk",
        "yg" to "yang",
        "krn" to "karena"
    )

    // A deliberately small vocabulary: fuzzy matching outside this list is unsafe.
    private val correctionVocabulary = setOf(
        "bagaimana", "kenapa", "mengapa", "fungsi", "penyebab", "dampaknya",
        "pengertian", "jelaskan", "alternator", "karburator", "injektor",
        "fotosintesis", "baterai", "baterainya", "mesin", "motor", "sepeda",
        "starter", "pengapian", "rantai", "freehub", "ratchet", "perawatan",
        "memperbaiki", "menghidupkan", "dihidupkan", "menyalakan"
    )

    fun normalize(input: String): Result {
        if (input.isBlank()) return Result(input, input, emptyList())
        val corrections = mutableListOf<Pair<String, String>>()
        val output = Regex("[\\p{L}]+").replace(input) { match ->
            val originalWord = match.value
            val lower = originalWord.lowercase(Locale("id", "ID"))
            val corrected = commonTypos[lower] ?: colloquialForms[lower] ?: fuzzyCandidate(lower) ?: lower
            if (corrected == lower) originalWord
            else {
                corrections += originalWord to corrected
                if (originalWord.firstOrNull()?.isUpperCase() == true) {
                    corrected.replaceFirstChar { it.uppercase(Locale("id", "ID")) }
                } else corrected
            }
        }
        return Result(input, output, corrections)
    }

    private fun fuzzyCandidate(word: String): String? {
        if (word.length < 5 || word in correctionVocabulary) return null
        val matches = correctionVocabulary
            .asSequence()
            .filter { kotlin.math.abs(it.length - word.length) <= 1 }
            .map { it to editDistanceAtMostOne(word, it) }
            .filter { it.second }
            .map { it.first }
            .take(2)
            .toList()
        return matches.singleOrNull()
    }

    private fun editDistanceAtMostOne(left: String, right: String): Boolean {
        if (left == right) return true
        if (kotlin.math.abs(left.length - right.length) > 1) return false
        var i = 0
        var j = 0
        var edits = 0
        while (i < left.length && j < right.length) {
            if (left[i] == right[j]) {
                i++
                j++
            } else {
                edits++
                if (edits > 1) return false
                when {
                    left.length > right.length -> i++
                    right.length > left.length -> j++
                    else -> { i++; j++ }
                }
            }
        }
        if (i < left.length || j < right.length) edits++
        return edits <= 1
    }
}
