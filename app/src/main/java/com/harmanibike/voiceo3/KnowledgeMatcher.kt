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
        "bagaimana", "mengapa", "kenapa", "tolong", "jelaskan", "sebutkan", "tentang", "contoh", "contohnya", "proses",
        "the", "a", "an", "is", "are", "of", "to", "and", "in",
        "dong", "nih", "deh", "saja", "ya", "kah", "kok", "sih"
    )

    fun rank(query: String, entries: List<KnowledgeEntry>, limit: Int = 3): List<KnowledgeMatch> {
        val queryNormalized = normalize(query)
        val queryTokens = tokens(query)
        if (queryNormalized.isBlank() || limit <= 0) return emptyList()
        // A broad standalone entity/region word is not enough to identify a fact.
        if (queryTokens.size == 1 && queryTokens.first() in genericSingleMatchTerms) return emptyList()

        val queryIntent = intentOf(query)
        val documentFrequency = queryTokens.associateWith { token ->
            entries.count { entry ->
                (listOf(entry.question, entry.answer) + entry.keywords).flatMap(::tokens).contains(token)
            }
        }

        // Kata isi yang jarang muncul di basis pengetahuan berfungsi sebagai
        // pembeda konteks (negara, nama objek, tahun, istilah, dan sebagainya).
        // Kandidat wajib mendukung setiap pembeda tersebut; kemiripan kata umum
        // tidak boleh mengalahkan konteks yang berbeda.
        val rareContextTerms = queryTokens.filter { token ->
            (token.length >= 5 || token.any(Char::isDigit)) &&
                token !in genericSingleMatchTerms &&
                token !in canonicalTerms.values &&
                documentFrequency[token]!! <= maxOf(1, kotlin.math.ceil(entries.size * 0.25).toInt())
        }.toSet()

        return entries.mapNotNull { entry ->
            val questionNormalized = normalize(entry.question)
            val allTerms = listOf(entry.question, entry.answer) + entry.keywords
            val entryTokens = allTerms.flatMap(::tokens).toSet()
            if (rareContextTerms.any { it !in entryTokens }) return@mapNotNull null
            val overlap = queryTokens.intersect(entryTokens)
            val exactPhrase = questionNormalized == queryNormalized
            val phraseIsSpecific = queryTokens.size >= 2 ||
                (queryTokens.size == 1 && queryTokens.first().length >= 7 &&
                    queryTokens.first() !in genericSingleMatchTerms &&
                    queryTokens.first() !in canonicalTerms.values)
            val namedEntityPhrase = queryNormalized.contains("tata ai") &&
                questionNormalized.contains("tata ai")
            val containsPhrase = namedEntityPhrase || (phraseIsSpecific && (
                questionNormalized.contains(queryNormalized) ||
                    queryNormalized.contains(questionNormalized).takeIf { questionNormalized.length >= 8 } == true
                ))

            // Rare topic terms carry more weight than common words shared by many notes.
            val totalWeight = queryTokens.sumOf { token ->
                kotlin.math.ln((entries.size + 1.0) / (documentFrequency[token]!! + 1.0)) + 1.0
            }.coerceAtLeast(1.0)
            val matchedWeight = overlap.sumOf { token ->
                kotlin.math.ln((entries.size + 1.0) / (documentFrequency[token]!! + 1.0)) + 1.0
            }
            val coverage = matchedWeight / totalWeight
            val specificity = overlap.sumOf { token -> if (token.length >= 7) 1.5 else 1.0 }

            val entryIntent = intentOf(entry.question)
            val relatedIntentPair = setOf(queryIntent, entryIntent) == setOf(
                QuestionIntent.FUNCTION, QuestionIntent.MECHANISM
            )
            val intentMismatch = queryIntent != null && entryIntent != null &&
                queryIntent != entryIntent && !relatedIntentPair
            val intentAdjustment = when {
                queryIntent == null || entryIntent == null -> 0.0
                intentMismatch -> -7.0
                queryIntent == entryIntent -> 8.0
                else -> 4.0
            }
            val baseScore = when {
                exactPhrase -> 100.0
                namedEntityPhrase -> 30.0 + coverage * 10.0
                containsPhrase -> 20.0 + coverage * 10.0
                overlap.isEmpty() -> 0.0
                else -> coverage * 10.0 + specificity
            }
            val score = if (exactPhrase) baseScore else baseScore + intentAdjustment

            // A shared entity name alone is not enough when the requested answer type
            // conflicts with the stored note (e.g. repair instructions vs. a definition).
            val enoughEvidence = exactPhrase ||
                (!intentMismatch && namedEntityPhrase) ||
                (queryTokens.isNotEmpty() && containsPhrase && !intentMismatch) ||
                (!intentMismatch && overlap.size >= 2 && coverage >= 0.35) ||
                (!intentMismatch && overlap.size == 1 && queryTokens.size <= 3 &&
                    overlap.first().length >= 7 &&
                    (overlap.first() !in canonicalTerms.values || overlap.first() in distinctiveCanonicalTerms) &&
                    overlap.first() !in genericSingleMatchTerms)
            if (enoughEvidence && score > 0.0) KnowledgeMatch(entry, score) else null
        }.sortedByDescending { it.score }.take(limit)
    }

    private enum class QuestionIntent {
        DEFINITION, PERSON_IDENTITY, DATE_EVENT, DATE_DAY,
        FUNCTION, PROCEDURE, MECHANISM, CAUSE, EFFECT, COMPARISON
    }

    /** Detects the requested answer shape without guessing the topic's factual meaning. */
    private fun intentOf(value: String): QuestionIntent? {
        val text = normalize(value)
        return when {
            Regex("\\b(hari apa|hari apakah)\\b").containsMatchIn(text) ->
                QuestionIntent.DATE_DAY
            Regex("\\b(kapan|tanggal berapa)\\b").containsMatchIn(text) ->
                QuestionIntent.DATE_EVENT
            Regex("\\b(siapa (penemu|pencipta|pembuat|presiden|tokoh|pendiri)|siapa nama)\\b").containsMatchIn(text) ->
                QuestionIntent.PERSON_IDENTITY
            Regex("\\b(perbedaan|bedanya|berbeda|dibandingkan)\\b").containsMatchIn(text) ->
                QuestionIntent.COMPARISON
            Regex("\\b(penyebab|penyebabnya|alasan|mengapa|kenapa)\\b").containsMatchIn(text) ->
                QuestionIntent.CAUSE
            Regex("\\b(dampak|dampaknya|akibat|akibatnya)\\b").containsMatchIn(text) ->
                QuestionIntent.EFFECT
            Regex("\\b(fungsi|fungsinya|kegunaan|gunanya|manfaat|tujuan)\\b").containsMatchIn(text) ->
                QuestionIntent.FUNCTION
            // Check multi-word mechanism cues before the generic word "cara".
            Regex("\\b(cara kerja|proses kerja|mekanisme|bekerja)\\b").containsMatchIn(text) ->
                QuestionIntent.MECHANISM
            Regex("\\b(cara|langkah|panduan|memperbaiki|mengatasi|merawat|membuat|menggunakan)\\b").containsMatchIn(text) ->
                QuestionIntent.PROCEDURE
            Regex("\\b(pengertian|arti|maksud|apa itu|siapa itu|adalah|merupakan)\\b").containsMatchIn(text) ->
                QuestionIntent.DEFINITION
            else -> null
        }
    }

    /**
     * Small, deterministic Indonesian paraphrase map. Both the question and
     * stored keywords pass through it, so equivalent wording shares evidence.
     * Keep this conservative: it normalizes common wording, not factual meaning.
     */
    // Broad country/region and generic context words are not distinctive
    // enough to retrieve every record that happens to mention the same place.
    private val genericSingleMatchTerms = setOf(
        "indonesia", "indonesian", "negara", "nasional", "pemerintah",
        "masyarakat", "penduduk", "wilayah", "daerah", "kota"
    )

    private val distinctiveCanonicalTerms = setOf("khatulistiwa")

    private val canonicalTerms = mapOf(
        // Safe spelling variants and equivalent everyday terms.
        "ibukota" to "ibu_kota",
        "ponsel" to "telepongenggam",
        "handphone" to "telepongenggam",
        "smartphone" to "telepongenggam",
        "hp" to "telepongenggam",
        "telepon" to "telepon",
        "baterai" to "baterai",
        "batere" to "baterai",
        "menghitung" to "hitung",
        "dihitung" to "hitung",
        "perhitungan" to "hitung",
        "hitungan" to "hitung",
        "menampilkan" to "tampil",
        "ditampilkan" to "tampil",
        "menulis" to "tulis",
        "ditulis" to "tulis",
        "membaca" to "baca",
        "dibaca" to "baca",
        "aki" to "aki",
        "motor" to "motor",
        "sepeda_motor" to "motor",
        "biaya" to "biaya",
        "ongkos" to "biaya",
        "tanggal" to "tanggal",
        "tahun" to "tahun",
        // Common spelling and naming variants for the equator.
        "katulistiwa" to "khatulistiwa",
        "khatulistiwa" to "khatulistiwa",
        "ekuator" to "khatulistiwa",
        "equator" to "khatulistiwa",
        // Equivalent question wording.
        "fungsi" to "manfaat",
        "fungsinya" to "manfaat",
        "kegunaan" to "manfaat",
        "gunanya" to "manfaat",
        "manfaat" to "manfaat",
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
        "digunakan" to "gunakan",

        // Conservative Indonesian synonyms and common inflections.
        "susah" to "sulit",
        "sukar" to "sulit",
        "sulit" to "sulit",
        "menyala" to "start",
        "nyala" to "start",
        "hidup" to "start",
        "dihidupkan" to "start",
        "dinyalakan" to "start",
        "distarter" to "start",
        "distart" to "start",
        "menstarter" to "start",
        "starter" to "start",
        "start" to "start",
        "rusak" to "kerusak",
        "kerusakan" to "kerusak",
        "penyebab" to "sebab",
        "penyebabnya" to "sebab",
        "alasan" to "sebab",
        "faktor" to "sebab",
        "akibat" to "efek",
        "akibatnya" to "efek",
        "dampak" to "efek",
        "dampaknya" to "efek",
        "efek" to "efek",
        "pengertian" to "definisi",
        "definisi" to "definisi",
        "arti" to "definisi",
        "makna" to "definisi",
        "memperbaiki" to "perbaiki",
        "membetulkan" to "perbaiki",
        "perbaikan" to "perbaiki",
        "merawat" to "rawat",
        "perawatan" to "rawat",
        "pemeliharaan" to "rawat"
    )

    private fun tokens(value: String): Set<String> =
        normalize(value)
            // Idiomatic phrases that mean an engine cannot be started.
            .replace(Regex("\\btidak mau (distarter|distart|dihidupkan|dinyalakan)\\b"), "sulit start")
            .replace(Regex("\\b(susah|sukar|sulit) (hidup|menyala)\\b"), "sulit start")
            .replace(Regex("\\bsepeda motor\\b"), "motor")
            .replace(Regex("\\bibu kota\\b"), "ibu_kota")
            .replace(Regex("\\btelepon genggam\\b"), "telepongenggam")
            .replace(Regex("\\bhand phone\\b"), "telepongenggam")
            .split(' ')
            .filter { it.length >= 3 && it !in stopWords }
            .map { canonicalTerms[it] ?: stemIndonesian(it) }
            .toSet()

    /**
     * Conservative local Indonesian affix normalizer.
     * It removes at most one prefix and one suffix, preserves short roots,
     * and never changes numeric tokens. This is lexical normalization only.
     */
    private fun stemIndonesian(token: String): String {
        if (token.any(Char::isDigit) || token.length < 5) return token
        var value = token
        val prefixes = listOf(
            "meny", "peny",
            "ber", "bel", "be", "ter", "te", "di", "ke", "se", "per"
        )
        val prefix = prefixes.firstOrNull { value.startsWith(it) && value.length - it.length >= 4 }
        if (prefix != null) {
            value = value.removePrefix(prefix)
            if (prefix == "meny" && value.isNotEmpty()) value = "s$value"
            if (prefix == "peny" && value.isNotEmpty()) value = "s$value"
            if ((prefix == "meng" || prefix == "peng") && value.isNotEmpty() &&
                value.first() !in "aeiou") {
                // Keep the remaining consonant root unchanged.
            }
        }
        val suffix = listOf("kan", "an").firstOrNull {
            value.endsWith(it) && value.length - it.length >= 3
        }
        if (suffix != null) value = value.removeSuffix(suffix)
        return value.takeIf { it.length >= 3 } ?: token
    }

    internal fun normalizeLearningToken(value: String): String =
        canonicalTerms[value] ?: stemIndonesian(value)

    private fun normalize(value: String): String =
        value.lowercase(Locale("id", "ID"))
            .replace(Regex("\\bsepeda motor\\b"), "motor")
            .replace(Regex("\\bibu kota\\b"), "ibukota")
            .replace(Regex("\\b(ponsel|handphone|smartphone|hp|telepon genggam)\\b"), "telepongenggam")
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

    // Generic country/context words may remain inside meaningful phrases,
    // but must never become standalone retrieval hints.
    private val genericStandaloneTerms = setOf(
        "indonesia", "indonesian", "negara", "nasional", "pemerintah",
        "masyarakat", "penduduk", "wilayah", "daerah", "kota"
    )

    fun extract(question: String, reviewedAnswer: String, limit: Int = 20): List<String> {
        if (limit <= 0) return emptyList()
        val ranked = linkedMapOf<String, Int>()
        // Prioritaskan frasa dari pertanyaan agar tetap tersimpan saat daftar dibatasi.
        phraseHints(question).forEach { ranked[it] = 12 }
        tokens(question).filterNot { it in genericStandaloneTerms }
            .forEach { ranked[it] = maxOf(ranked[it] ?: 0, 11) }
        tokens(reviewedAnswer).filterNot { it in genericStandaloneTerms }
            .forEach { term -> ranked[term] = maxOf(ranked[term] ?: 0, 10) }
        phraseHints(reviewedAnswer).forEach { phrase ->
            ranked[phrase] = maxOf(ranked[phrase] ?: 0, 8)
        }

        // Simpan variasi ejaan agar "ibu kota" dan "ibukota" sama-sama dikenali.
        ranked.keys.toList().filter { it.contains("ibu kota") }.forEach { phrase ->
            ranked[phrase.replace("ibu kota", "ibukota")] = ranked[phrase] ?: 1
        }
        return ranked.entries
            .sortedWith(compareByDescending<Map.Entry<String, Int>> { it.value }.thenByDescending { it.key.length })
            .take(limit)
            .map { it.key }
    }

    private fun phraseHints(value: String): List<String> {
        val words = Regex("[\\p{L}\\d]{3,}")
            .findAll(value.lowercase(Locale("id", "ID")))
            .map { it.value }
            .filterNot { it in ignored }
            .toList()
        return (2..3).flatMap { size ->
            words.windowed(size).map { it.joinToString(" ") }
        }.distinct()
    }

    private fun tokens(value: String): List<String> =
        Regex("[\\p{L}\\d]{4,}")
            .findAll(value.lowercase(Locale("id", "ID")))
            .map { it.value }
            .filterNot { it in ignored || it in genericStandaloneTerms }
            .map { KnowledgeMatcher.normalizeLearningToken(it) }
            .distinct()
            .toList()
}
