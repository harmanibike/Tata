package com.harmanibike.voiceo3

/**
 * Jalur orkestrasi penalaran lokal Tata.
 * Coordinator menangani konteks/logika dan menyerahkan seluruh matematika
 * kepada satu pintu: TataMathIntelligence.
 */
internal class TataReasoningCoordinator(
    private val logic: TataLogicReasoningEngine = TataLogicReasoningEngine(),
    private val legacyLogic: LogicContextEngine = LogicContextEngine(),
    private val mathIntelligence: TataMathIntelligence = TataMathIntelligence(),
    private val composer: TataGenerativeEngine = TataGenerativeEngine(),
    private val mathAnswerFormatter: MathAnswerFormatter = MathAnswerFormatter(),
    private val questionUnderstanding: QuestionUnderstandingEngine = QuestionUnderstandingEngine(),
    private val causalReasoning: CausalReasoningEngine = CausalReasoningEngine(),
    private val capabilityEngine: TataCapabilityEngine = TataCapabilityEngine()
) {
    enum class Kind {
        LOGIC,
        CALCULATION,
        MATH_EXPLANATION,
        STORY_PROBLEM,
        COMPOSITION
    }

    data class Result(val kind: Kind, val answer: String)

    fun solveDeterministic(rawText: String): Result? {
        val understanding = questionUnderstanding.analyze(rawText)
        causalReasoning.analyze(rawText)?.let { analysis ->
            val answer = buildString {
                append(analysis.conclusion)
                if (analysis.caveat.isNotBlank()) {
                    append("\n\nCatatan: ")
                    append(analysis.caveat)
                }
            }
            return checkedResult(Kind.LOGIC, answer)
        }
        if (understanding.intent == QuestionUnderstandingEngine.Intent.UNCLEAR) {
            understanding.clarification?.let { return checkedResult(Kind.LOGIC, it) }
        }

        // Semua perhitungan, soal cerita, rumus, dan penjelasan matematika
        // hanya melewati Math Engine; tidak ada fallback solver di coordinator.
        mathIntelligence.solveDetailed(rawText)?.let { math ->
            val kind = when (math.type) {
                TataMathIntelligence.AnswerType.CALCULATION -> Kind.CALCULATION
                TataMathIntelligence.AnswerType.MATH_EXPLANATION -> Kind.MATH_EXPLANATION
                TataMathIntelligence.AnswerType.STORY_PROBLEM -> Kind.STORY_PROBLEM
            }
            return checkedResult(kind, mathAnswerFormatter.format(rawText, math.text))
        }

        logic.analyze(rawText)?.takeIf { it.isNotBlank() }?.let {
            return checkedResult(Kind.LOGIC, it)
        }
        legacyLogic.analyze(rawText)?.takeIf { it.isNotBlank() }?.let {
            return checkedResult(Kind.LOGIC, it)
        }
        return null
    }

    private fun checkedResult(kind: Kind, answer: String): Result? =
        if (questionUnderstanding.isAnswerSane(answer)) Result(kind, answer) else null

    fun developCapability(request: String, topic: String = "", verifiedSource: String = ""): Result? =
        capabilityEngine.develop(request, topic, verifiedSource)
            ?.let { checkedResult(Kind.COMPOSITION, it.answer) }

    fun compose(rawText: String): Result? =
        composer.respond(rawText)
            ?.takeIf { it.isNotBlank() }
            ?.let { checkedResult(Kind.COMPOSITION, it) }
}
