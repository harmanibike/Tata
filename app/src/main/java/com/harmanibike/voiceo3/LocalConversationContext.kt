package com.harmanibike.voiceo3

import java.util.ArrayDeque
import java.util.Locale

/**
 * Konteks percakapan singkat untuk penalaran lokal.
 * Hanya hidup di memori sesi; tidak ditulis ke database atau Learning Lab.
 */
class LocalConversationContext(
    private val maxTurns: Int = 3,
    private val promptLimit: Int = 1800
) {
    private val turns = ArrayDeque<Pair<String, String>>()
    private var activeTopic: String = ""

    fun resolveQuestion(rawQuestion: String): String {
        val question = rawQuestion.trim()
        if (question.isBlank()) return question
        val inverted = normalizeInvertedQuestion(question)
        if (inverted != null) return inverted
        if (!isFollowUp(question)) return question
        val topic = activeTopic.ifBlank { extractTopic(turns.lastOrNull()?.first.orEmpty()) }
        if (topic.isBlank()) return question
        return "$question $topic"
    }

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

    /** Ekstrak inti topik dari pola pertanyaan Indonesia yang umum. */
    private fun extractTopic(question: String): String {
        val clean = question.trim().trimEnd('?', '!', '.', ',')
        val lower = normalize(clean)
        if (lower.isBlank()) return ""

        val prefixes = listOf(
            "apa yang dimaksud dengan ", "apa perbedaan ", "apa bedanya ",
            "apa fungsi ", "apa manfaat ", "apa tujuan ", "apa kegunaan ",
            "apa penyebab ", "apa dampak ", "apa akibat ", "apa alasan ",
            "apa risiko ", "apa bahaya ", "apa hasil ", "berapa biaya ",
            "bagaimana cara memperbaiki ", "bagaimana cara mengatasi ",
            "bagaimana cara menggunakan ", "bagaimana cara membuat ",
            "bagaimana cara menghitung ", "bagaimana cara kerja ",
            "bagaimana proses ", "bagaimana mekanisme ", "bagaimana cara ",
            "bagaimana penerapan ", "bagaimana ", "berapa harga ",
            "berapa biaya ", "berapa lama ", "berapa banyak ", "berapa umur ",
            "berapa ", "mengapa ", "kenapa ", "siapa ", "kapan ",
            "dimana ", "di mana ", "apakah ", "apa itu ", "apa maksud ",
            "apa ", "tentang ", "mengenai ", "jelaskan ", "terangkan ",
            "ceritakan tentang ", "berita tentang ", "informasi tentang ",
            "definisi ", "pengertian ", "sejarah ", "fungsi ", "manfaat "
        )
        val prefix = prefixes.firstOrNull { lower.startsWith(it) }
        if (prefix != null) return clean.substring(prefix.length).trim().take(120)

        val aboutIndex = maxOf(lower.lastIndexOf(" tentang "), lower.lastIndexOf(" mengenai "))
        if (aboutIndex >= 0) {
            val separatorLength = if (lower.startsWith(" tentang ", aboutIndex)) 9 else 10
            return clean.substring(aboutIndex + separatorLength).trim().take(120)
        }
        val adalah = lower.indexOf(" adalah ")
        if (adalah > 0) return clean.substring(0, adalah).trim().take(120)
        return ""
    }

    fun buildPrompt(rawQuestion: String): String {
        val question = rawQuestion.trim().take(700)
        if (question.isBlank()) return ""
        val recent = if (isFollowUp(question)) turns.toList().takeLast(maxTurns.coerceAtLeast(0)) else emptyList()
        if (recent.isEmpty()) return "Pertanyaan pengguna: $question"
        val history = recent.joinToString("\n") { pair ->
            "Pengguna: ${pair.first.take(220)}\nTata: ${pair.second.take(320)}"
        }
        return ("Riwayat percakapan sebelumnya (gunakan hanya bagian yang relevan; jangan menganggap dugaan sebagai fakta):\n" +
            history + "\n\nPertanyaan terbaru pengguna: " + question)
            .take(promptLimit.coerceAtLeast(300))
    }

    fun remember(question: String, answer: String) {
        val cleanQuestion = question.trim().take(220)
        val cleanAnswer = answer.trim().take(320)
        if (cleanQuestion.isBlank() || cleanAnswer.isBlank()) return
        if (!isFollowUp(cleanQuestion)) activeTopic = extractTopic(cleanQuestion)
        turns.addLast(cleanQuestion to cleanAnswer)
        while (turns.size > maxTurns.coerceAtLeast(1)) turns.removeFirst()
    }

    fun clear() {
        turns.clear()
        activeTopic = ""
    }

    fun size(): Int = turns.size

    private fun isFollowUp(rawText: String): Boolean {
        val text = normalize(rawText)
        if (text.isBlank() || text.length > 120) return false
        val phrases = listOf(
            "lanjutkan", "lanjut", "teruskan", "terus",
            "jelaskan lagi", "perjelas", "lebih rinci", "lebih detail",
            "bagaimana cara memeriksanya", "bagaimana cara mengeceknya", "bagaimana cara mengujinya",
            "apa manfaatnya", "apa tujuannya", "apa fungsinya", "apa dampaknya",
            "apa kelebihannya", "apa kekurangannya", "apa penyebabnya",
            "apa akibatnya", "apa risikonya", "apa bahayanya", "apa hasilnya",
            "berapa biayanya", "berapa lama prosesnya", "apa langkah berikutnya",
            "bagaimana prosesnya", "bagaimana hasilnya", "bagaimana cara kerjanya",
            "contoh penerapannya", "contoh penggunaannya", "contoh dalam kehidupan",
            "jelaskan bagian", "uraikan bagian", "apa kelebihan", "apa kekurangan",
            "apa risiko", "apa bahayanya", "mengapa", "kenapa", "mengapa demikian",
            "kenapa begitu", "kenapa demikian", "contohnya", "apa contohnya",
            "contoh lainnya", "contoh lain", "contoh nyata", "berikan contoh",
            "beri contoh", "kasih contoh", "apa maksudnya", "maksudnya apa",
            "apa hubungannya", "bagaimana penerapannya", "apa penerapannya",
            "bagaimana dengan itu", "bagaimana tadi", "yang tadi", "hal tadi",
            "topik tadi", "itu bagaimana", "kalau sudah", "kalau begitu",
            "setelah diganti", "sesudah diganti", "masih sama", "tetap sama",
            "masih begitu", "tetap begitu", "kalau masih", "jika masih",
            "setelah diperbaiki", "sesudah diperbaiki", "itu maksudnya",
            "lalu bagaimana", "selanjutnya bagaimana", "apa maksudnya tadi"
        )
        if (phrases.any { text == it || text.startsWith("$it ") }) return true
        return text in setOf(
            "itu", "tersebut", "dia", "yang mana", "berapa tadi",
            "kapan", "siapa", "dimana", "di mana", "berapa", "apakah",
            "kenapa", "mengapa", "bagaimana", "contoh", "maksudnya"
        )
    }

    private fun normalize(value: String): String =
        value.lowercase(Locale("id", "ID"))
            .replace('’', '\'')
            .replace(Regex("[^\\p{L}\\p{N} ]"), " ")
            .replace(Regex("\\s+"), " ")
            .trim()
}
