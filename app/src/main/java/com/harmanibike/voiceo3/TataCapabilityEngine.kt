package com.harmanibike.voiceo3

import java.util.Locale

/**
 * Routes requests to small, composable offline capabilities.
 *
 * This is a language-composition layer, not a pretrained language model.
 * Factual expansion must be grounded in verifiedSource; the engine never
 * stores user data and never performs network access.
 */
class TataCapabilityEngine {

    enum class Capability {
        EXPLAIN_MORE,
        SUMMARIZE,
        GIVE_EXAMPLE,
        CAUSE_EFFECT,
        PLAN,
        COMPARE,
        BRAINSTORM,
        UNKNOWN
    }

    data class Result(
        val capability: Capability,
        val answer: String,
        val grounded: Boolean
    )

    fun detect(request: String): Capability {
        val text = normalize(request)
        if (text.isBlank()) return Capability.UNKNOWN

        return when {
            containsAny(text, "ringkas", "buat ringkasan", "simpulkan", "kesimpulannya") ->
                Capability.SUMMARIZE
            containsAny(text, "contohnya", "contoh", "beri contoh", "berikan contoh", "kasih contoh", "contoh penerapan") ->
                Capability.GIVE_EXAMPLE
            containsAny(text, "penyebab dan akibat", "sebab akibat", "apa dampaknya", "apa akibatnya", "kenapa", "mengapa", "apa alasannya", "apa penyebabnya") ->
                Capability.CAUSE_EFFECT
            containsAny(text, "jelaskan lebih", "jelaskan", "lebih rinci", "lebih detail", "lebih lengkap", "detailnya", "uraikan", "perjelas") ->
                Capability.EXPLAIN_MORE
            containsAny(text, "buatkan rencana", "susun rencana", "buat rencana", "langkah apa saja") ->
                Capability.PLAN
            containsAny(text, "bandingkan", "apa perbedaan", "apa beda", "bedanya") ->
                Capability.COMPARE
            containsAny(text, "beri ide", "berikan ide", "brainstorm", "kembangkan gagasan") ->
                Capability.BRAINSTORM
            else -> Capability.UNKNOWN
        }
    }

    /**
     * Develops a response using only the supplied verified answer.
     * When factual material is absent, asks for it instead of fabricating details.
     */
    fun develop(request: String, topic: String = "", verifiedSource: String = ""): Result? {
        val capability = detect(request)
        val cleanTopic = topic.trim().take(160)
        val source = verifiedSource.trim().take(2400)
        if (capability == Capability.UNKNOWN) return null

        if (capability in setOf(Capability.PLAN, Capability.COMPARE, Capability.BRAINSTORM)) {
            return null // Existing TataGenerativeEngine owns these capabilities.
        }

        if (source.isBlank()) {
            val topicText = cleanTopic.ifBlank { "topik tersebut" }
            val message = when (capability) {
                Capability.EXPLAIN_MORE -> "Saya bisa mengembangkan penjelasan tentang $topicText, tetapi saya perlu jawaban atau sumber awal agar tidak menambahkan fakta yang belum terverifikasi."
                Capability.SUMMARIZE -> "Kirimkan teks atau jawaban yang ingin diringkas agar saya tidak menghilangkan atau mengubah maknanya."
                Capability.GIVE_EXAMPLE -> "Saya bisa membuat contoh untuk $topicText. Berikan sedikit konteks atau jawaban dasarnya agar contoh tetap sesuai."
                Capability.CAUSE_EFFECT -> "Saya perlu informasi dasar tentang $topicText sebelum menguraikan sebab dan akibatnya."
                else -> return null
            }
            return Result(capability, message, grounded = false)
        }

        val sentences = splitSentences(source)
        val answer = when (capability) {
            Capability.SUMMARIZE -> {
                val summary = sentences.take(2).joinToString(" ").ifBlank { source }
                "Ringkasan:\n$summary"
            }
            Capability.EXPLAIN_MORE -> {
                val points = sentences.mapIndexed { index, sentence -> "${index + 1}. $sentence" }
                buildString {
                    append("Penjelasan berdasarkan informasi yang tersedia:\n")
                    append(points.joinToString("\n"))
                    append("\n\n")
                    append("Uraian ini memperjelas susunan informasi yang diberikan, bukan menambahkan fakta baru.")
                }
            }
            Capability.GIVE_EXAMPLE -> {
                val subject = cleanTopic.ifBlank { "hal yang dijelaskan" }
                "Contoh ilustratif tentang $subject:\n" +
                    "Bayangkan informasi berikut diterapkan pada situasi sederhana: $source\n\n" +
                    "Contoh ini hanya ilustrasi dari informasi yang diberikan, bukan bukti atau kejadian nyata."
            }
            Capability.CAUSE_EFFECT -> {
                val hasCausalLanguage = containsAny(
                    normalize(source), "karena", "sehingga", "akibat", "menyebabkan",
                    "oleh sebab itu", "dampaknya", "akibatnya"
                )
                if (!hasCausalLanguage) {
                    "Informasi yang tersedia belum menjelaskan hubungan sebab-akibat secara cukup. " +
                        "Saya tidak akan menyimpulkan penyebab atau dampak tanpa sumber tambahan.\n\n" +
                        "Informasi dasar: $source"
                } else {
                    "Hubungan sebab-akibat yang disebutkan dalam informasi:\n$source\n\n" +
                        "Catatan: hubungan yang tidak dinyatakan secara jelas dalam sumber tidak saya tambahkan."
                }
            }
            else -> return null
        }
        return Result(capability, answer, grounded = true)
    }

    private fun splitSentences(value: String): List<String> =
        value.split(Regex("(?<=[.!?])\\s+|\\n+"))
            .map { it.trim() }
            .filter { it.isNotBlank() }
            .take(8)

    private fun containsAny(text: String, vararg phrases: String): Boolean =
        phrases.any { text.contains(it) }

    private fun normalize(value: String): String =
        value.lowercase(Locale("id", "ID"))
            .replace(Regex("[^\\p{L}\\p{N} ]"), " ")
            .replace(Regex("\\s+"), " ")
            .trim()
}
