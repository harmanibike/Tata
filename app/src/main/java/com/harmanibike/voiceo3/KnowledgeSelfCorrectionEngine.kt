package com.harmanibike.voiceo3

/**
 * Conservative local audit for approved knowledge.
 * It may suggest presentation-only cleanup and flag records for review,
 * but never invents, replaces, or activates factual content.
 */
data class KnowledgeAuditFinding(
    val entry: KnowledgeEntry,
    val issues: List<String>,
    val suggestedAnswer: String?,
    val suggestedKeywords: List<String>
)

object KnowledgeSelfCorrectionEngine {
    fun evaluate(entries: List<KnowledgeEntry>): List<KnowledgeAuditFinding> {
        val normalizedQuestions = entries.map { normalize(it.question) }
        return entries.mapIndexedNotNull { index, entry ->
            val issues = mutableListOf<String>()
            val cleanedAnswer = cleanSpacing(entry.answer)
            val suggestedAnswer = cleanedAnswer
                .takeIf { it.isNotBlank() && it != entry.answer }
                ?.let(::ensureSentenceEnding)

            if (entry.question.isBlank()) issues += "Pertanyaan kosong."
            if (entry.answer.isBlank()) issues += "Jawaban kosong."
            if (entry.answer.trim().length in 1..35) {
                issues += "Jawaban sangat singkat; periksa apakah definisi atau konteksnya sudah lengkap."
            }
            if (normalize(entry.question) == normalize(entry.answer)) {
                issues += "Pertanyaan dan jawaban hampir sama; periksa apakah jawaban benar-benar menjawab."
            }
            if (normalizedQuestions.count { it.isNotBlank() && it == normalizedQuestions[index] } > 1) {
                issues += "Ada pertanyaan duplikat dengan susunan huruf/spasi yang setara."
            }
            if (entry.source.isBlank()) issues += "Sumber atau referensi belum dicantumkan."
            if (suggestedAnswer != null) {
                issues += "Format spasi/tanda baca dapat dirapikan tanpa mengubah isi fakta."
            }
            if (issues.isEmpty()) null else KnowledgeAuditFinding(
                entry = entry,
                issues = issues.distinct(),
                suggestedAnswer = suggestedAnswer,
                suggestedKeywords = LearningKeywordExtractor.extract(entry.question, suggestedAnswer ?: entry.answer)
            )
        }
    }

    private fun cleanSpacing(value: String): String =
        value.replace(Regex("[\\t\\n\\r ]+"), " ").trim()

    private fun ensureSentenceEnding(value: String): String =
        if (value.isBlank() || value.last() in ".!?…") value else "$value."

    private fun normalize(value: String): String =
        cleanSpacing(value).lowercase(java.util.Locale.ROOT)
            .replace(Regex("[^\\p{L}\\p{N} ]"), "")
}
