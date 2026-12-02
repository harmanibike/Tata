package com.harmanibike.voiceo3

import java.util.Locale

/**
 * Memecah pertanyaan majemuk yang ditandai secara eksplisit.
 * Parser tidak membuat fakta; ia hanya membentuk sub-pertanyaan agar setiap
 * bagian dijawab dan divalidasi secara terpisah oleh CommandRouter.
 */
object TataMultiIntentParser {
    fun parse(rawText: String): List<String> {
        val raw = rawText.trim()
        if (raw.isBlank()) return emptyList()

        // Satu kata tanya/perintah dapat menaungi beberapa objek:
        // "Sebutkan presiden pertama Indonesia dan perdana menteri pertama Malaysia".
        val coordinated = splitCoordinatedRequest(raw)
        if (coordinated.size >= 2) return coordinated

        val chunks = raw.split(Regex("""[,;]|\s+dan\s+|\s+serta\s+""", RegexOption.IGNORE_CASE))
            .map { it.trim().trimEnd('.', '?', '!', ':') }
            .filter { it.isNotBlank() }
        if (chunks.size < 2) return emptyList()

        val questionChunks = chunks.filter { isQuestionCue(it) }
        if (questionChunks.size < 2) return emptyList()

        val subject = chunks.takeWhile { !isQuestionCue(it) }
            .joinToString(" ").trim().takeIf { it.isNotBlank() }
        val tasks = questionChunks.mapNotNull { toQuestion(it, subject) }
            .distinctBy { it.lowercase(Locale("id", "ID")) }
        return tasks.takeIf { it.size >= 2 } ?: emptyList()
    }

    private fun splitCoordinatedRequest(raw: String): List<String> {
        val match = Regex(
            """^(siapa|apa|apakah|sebutkan|jelaskan|uraikan|bandingkan)\s+(.+)$""",
            RegexOption.IGNORE_CASE
        ).find(raw.trim().trimEnd('.', '?', '!')) ?: return emptyList()
        val cue = match.groupValues[1].lowercase(Locale("id", "ID"))
        // "Bandingkan A dan B" adalah satu tugas perbandingan, bukan dua pertanyaan.
        if (cue == "bandingkan") return emptyList()
        val tail = match.groupValues[2]
        val parts = tail.split(Regex("""\s+(?:dan|serta)\s+""", RegexOption.IGNORE_CASE))
            .map { it.trim().trimEnd('.', '?', '!') }
            .filter { it.isNotBlank() }
        if (parts.size < 2) return emptyList()
        // Jika bagian berikutnya sudah berupa pertanyaan mandiri, gunakan parser
        // multi-pertanyaan di bawah agar koma tidak ikut menjadi bagian kalimat.
        if (parts.drop(1).any { isQuestionCue(it) }) return emptyList()
        // Batasi pada daftar pendek dan pastikan setiap bagian mengandung isi bermakna.
        if (parts.size > 4 || parts.any { normalize(it).split(' ').size < 2 }) return emptyList()
        return parts.map { part ->
            cue.replaceFirstChar { it.titlecase(Locale("id", "ID")) } + " " + part + "?"
        }.distinctBy { it.lowercase(Locale("id", "ID")) }
            .takeIf { it.size >= 2 } ?: emptyList()
    }

    private fun isQuestionCue(value: String): Boolean {
        val text = normalize(value)
        return questionPrefixes.any { text == it || text.startsWith("$it ") } ||
            suffixCues.any { text.endsWith(it) }
    }

    private fun toQuestion(value: String, subject: String?): String? {
        val clean = value.trim().trimEnd('.', '?', '!', ':')
        val lower = normalize(clean)
        if (lower.isBlank()) return null

        val suffixRewrites = listOf(
            "apa penyebabnya" to "Apa penyebab",
            "apa dampaknya" to "Apa dampak",
            "apa akibatnya" to "Apa akibat",
            "bagaimana cara mengeceknya" to "Bagaimana cara mengecek",
            "bagaimana cara memeriksanya" to "Bagaimana cara memeriksa",
            "bagaimana cara mengujinya" to "Bagaimana cara menguji",
            "bagaimana cara memperbaikinya" to "Bagaimana cara memperbaiki",
            "bagaimana memperbaikinya" to "Bagaimana cara memperbaiki",
            "bagaimana cara mengatasinya" to "Bagaimana cara mengatasi",
            "bagaimana mengatasinya" to "Bagaimana cara mengatasi"
        )
        val rewrite = suffixRewrites.firstOrNull { lower == it.first }
        if (rewrite != null && !subject.isNullOrBlank()) {
            return "${rewrite.second} ${subject.trim().trimEnd('.', '?').replaceFirstChar { it.lowercase(Locale("id", "ID")) }}?"
        }
        if (lower.startsWith("apa penyebabnya") && !subject.isNullOrBlank()) {
            val detail = clean.substringAfter("apa penyebabnya", "").trim()
            return "Apa penyebab ${subject.trim()} ${detail}".trim().trimEnd() + "?"
        }
        return clean.replaceFirstChar { if (it.isLowerCase()) it.titlecase(Locale("id", "ID")) else it.toString() } + "?"
    }

    private fun normalize(value: String): String =
        value.lowercase(Locale("id", "ID"))
            .replace(Regex("[^a-z0-9 ]"), " ")
            .replace(Regex("""\s+"""), " ")
            .trim()

    private val questionPrefixes = listOf(
        "apa penyebab", "apa dampak", "apa akibat", "apa fungsi", "apa manfaat",
        "apa pengertian", "apa itu", "bagaimana", "mengapa", "kenapa", "kapan",
        "siapa", "berapa", "apakah", "jelaskan", "sebutkan"
    )
    private val suffixCues = listOf(
        "penyebabnya", "dampaknya", "akibatnya", "mengeceknya", "memeriksanya",
        "mengujinya", "memperbaikinya", "mengatasinya"
    )
}
