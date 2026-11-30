package com.harmanibike.voiceo3

import java.util.ArrayDeque
import java.util.Locale

/**
 * Short-lived context for local generation. Nothing is persisted.
 * Previous turns are attached only when the new message looks like a follow-up.
 */
class LocalConversationContext(
    private val maxTurns: Int = 2,
    private val promptLimit: Int = 1400
) {
    private val turns = ArrayDeque<Pair<String, String>>()
    private var activeTopic: String = ""

    fun resolveQuestion(rawQuestion: String): String {
        val question = rawQuestion.trim()
        if (question.isBlank()) return question
        val inverted = normalizeInvertedQuestion(question)
        if (inverted != null) return inverted
        if (!isFollowUp(question)) return question
        val topic = activeTopic.ifBlank {
            extractTopic(turns.lastOrNull()?.first.orEmpty())
        }
        return if (topic.isBlank()) question else "$question $topic"

    /**
     * Reframes a clear Indonesian subject-first "why?" question without
     * inventing a topic. The original message is not modified in history.
     */
    private fun normalizeInvertedQuestion(question: String): String? {
        val clean = question.trim().trimEnd('?', '!', '.', ',')
        val lower = clean.lowercase(Locale("id", "ID"))
        val endings = listOf(
            " kenapa" to "Apa penyebab",
            " mengapa" to "Apa penyebab",
            " gimana" to "Bagaimana",
            " bagaimana" to "Bagaimana"
        )
        val ending = endings.firstOrNull { lower.endsWith(it.first) } ?: return null
        val subject = clean.dropLast(ending.first.length).trim()
        if (subject.split(Regex("\\s+")).size < 2 || subject.length < 6) return null
        return "${ending.second} ${subject.replaceFirstChar { it.lowercase(Locale("id", "ID")) }}?"
    }
    }

    private fun extractTopic(question: String): String {
        val clean = question.trim().trimEnd('?', '!', '.', ',')
        val lower = clean.lowercase(Locale("id", "ID"))
        // Remove common Indonesian question openings before extracting the subject.
        // This keeps follow-ups connected even when the first question is phrased
        // as a function, benefit, comparison, or how-it-works question.
        val markers = listOf(
            "apa yang dimaksud dengan ", "apa perbedaan ", "apa bedanya ",
            "apa fungsi ", "apa manfaat ", "apa tujuan ", "apa kegunaan ",
            "apa penyebab ", "apa dampak ", "apa akibat ", "apa alasan ",
            "bagaimana cara memperbaiki ", "bagaimana memperbaiki ",
            "bagaimana cara mengatasi ", "bagaimana mengatasi ",
            "bagaimana cara menggunakan ", "bagaimana menggunakan ",
            "bagaimana cara membuat ", "bagaimana membuat ",
            "bagaimana cara menghitung ", "bagaimana menghitung ",
            "bagaimana cara kerja ", "bagaimana mekanisme ",
            "bagaimana proses ", "bagaimana penerapan ",
            "berapa harga ", "berapa biaya ", "berapa lama ", "berapa banyak ",
            "mengapa ", "kenapa ", "siapa ", "kapan ", "dimana ", "di mana ",
            "berapa ", "apakah ", "apa itu ", "apa maksud ", "tentang ",
            "mengenai ", "jelaskan ", "terangkan ", "ceritakan tentang ",
            "berita tentang ", "informasi tentang ", "definisi ",
            "pengertian ", "sejarah ", "fungsi ", "manfaat "
        )
        val marker = markers.firstOrNull { lower.startsWith(it) }
        if (marker != null) return clean.drop(marker.length).trim().take(100)
        val aboutIndex = maxOf(lower.lastIndexOf(" tentang "), lower.lastIndexOf(" mengenai "))
        if (aboutIndex >= 0) return clean.substring(aboutIndex).trim().substringAfter(' ').trim().take(100)
        val adalah = lower.indexOf(" adalah ")
        if (adalah > 0) return clean.substring(0, adalah).trim().take(100)
        return ""
    }

    fun buildPrompt(rawQuestion: String): String {
        val question = rawQuestion.trim().take(700)
        if (question.isBlank()) return ""
        val recent = if (isFollowUp(question)) turns.toList().takeLast(maxTurns.coerceAtLeast(0)) else emptyList()
        if (recent.isEmpty()) return "Pertanyaan pengguna: $question"

        val history = recent.joinToString("\n") { pair ->
            "Pengguna: ${pair.first.take(180)}\nTata: ${pair.second.take(260)}"
        }
        return ("Riwayat percakapan sebelumnya (gunakan hanya bagian yang relevan):\n" +
            history + "\n\nPertanyaan terbaru pengguna: " + question).take(promptLimit.coerceAtLeast(200))
    }

    fun remember(question: String, answer: String) {
        val cleanQuestion = question.trim().take(180)
        val cleanAnswer = answer.trim().take(260)
        if (cleanQuestion.isBlank() || cleanAnswer.isBlank()) return
        val detectedTopic = extractTopic(cleanQuestion)
        // A new standalone question starts a new topic, even when its topic
        // cannot be extracted. Short follow-ups keep the current topic alive.
        if (!isFollowUp(cleanQuestion)) activeTopic = detectedTopic
        turns.addLast(cleanQuestion to cleanAnswer)
        while (turns.size > maxTurns.coerceAtLeast(1)) turns.removeFirst()
    }

    fun clear() {
        turns.clear()
        activeTopic = ""
    }

    fun size(): Int = turns.size

    private fun isFollowUp(rawText: String): Boolean {
        val text = rawText.lowercase(Locale("id", "ID"))
            .replace(Regex("[^a-z0-9 ]"), " ")
            .replace(Regex("\\s+"), " ")
            .trim()
        if (text.length > 100) return false
        val phrases = listOf(
            "lanjutkan", "lanjut", "teruskan", "terus",
            "jelaskan lagi", "perjelas", "lebih rinci", "lebih detail",
            "bagaimana cara memeriksanya", "bagaimana cara mengeceknya", "bagaimana cara mengujinya",
            "apa manfaatnya", "apa tujuannya", "apa fungsinya", "apa dampaknya",
            "apa kelebihannya", "apa kekurangannya", "apa penyebabnya",
            "apa dampaknya", "apa akibatnya", "bagaimana prosesnya",
            "bagaimana cara kerjanya", "contoh penerapannya", "mengapa", "kenapa",
            "contohnya", "apa contohnya", "contoh lainnya", "contoh lain", "contoh nyata",
            "berikan contoh", "beri contoh", "kasih contoh",
            "apa maksudnya", "maksudnya apa", "apa hubungannya",
            "bagaimana penerapannya", "apa penerapannya",
            "mengapa demikian",
            "kenapa begitu", "bagaimana dengan itu", "bagaimana tadi",
            "yang tadi", "hal tadi", "topik tadi", "itu bagaimana",
            "kalau sudah", "kalau begitu", "setelah diganti", "sesudah diganti",
            "masih sama", "tetap sama", "masih begitu", "tetap begitu",
            "kalau masih", "jika masih", "setelah diperbaiki", "sesudah diperbaiki",
            "itu maksudnya", "lalu bagaimana", "selanjutnya bagaimana"
        )
        return phrases.any { text == it || text.startsWith("$it ") } ||
            text in setOf("itu", "tersebut", "dia", "yang mana", "berapa tadi", "kapan", "siapa", "dimana", "di mana", "berapa", "apakah")
    }
}
