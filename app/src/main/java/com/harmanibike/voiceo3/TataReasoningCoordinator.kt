package com.harmanibike.voiceo3

/**
 * Jalur orkestrasi penalaran lokal Tata.
 *
 * Urutan deterministik: klasifikasi konteks/logika, lalu hitung.
 * Penyusunan jawaban kreatif hanya menjadi fallback setelah pengetahuan lokal,
 * percakapan, dan model lokal diberi kesempatan oleh CommandRouter.
 *
 * Klasifikasi intent bukan bukti fakta. Jawaban faktual tetap harus berasal
 * dari perhitungan yang dapat diuji atau sumber pengetahuan yang tersedia.
 */
internal class TataReasoningCoordinator(
    private val logic: TataLogicReasoningEngine = TataLogicReasoningEngine(),
    private val legacyLogic: LogicContextEngine = LogicContextEngine(),
    private val calculator: LocalReasoningEngine = LocalReasoningEngine(),
    private val basicMath: BasicMathUnderstandingEngine = BasicMathUnderstandingEngine(),
    private val geometry: GeometryMeasurementEngine = GeometryMeasurementEngine(),
    private val mathIntelligence: TataMathIntelligence = TataMathIntelligence(),
    private val numberTheory: NumberTheoryEngine = NumberTheoryEngine(),
    private val linearEquation: LinearEquationEngine = LinearEquationEngine(),
    private val ratioProportion: RatioProportionEngine = RatioProportionEngine(),
    private val percentDecimal: PercentDecimalEngine = PercentDecimalEngine(),
    private val fractionArithmetic: FractionArithmeticEngine = FractionArithmeticEngine(),
    private val fractionConversion: FractionConversionEngine = FractionConversionEngine(),
    private val mathExplainer: MathExplanationEngine = MathExplanationEngine(),
    private val multiStepStorySolver: MultiStepStoryProblemSolver = MultiStepStoryProblemSolver(),
    private val storySolver: StoryProblemSolver = StoryProblemSolver(),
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

    data class Result(
        val kind: Kind,
        val answer: String
    )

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
        // Satu pintu utama untuk seluruh mesin matematika spesialis Tata.
        // Mesin lama di bawah tetap menjadi fallback untuk kemampuan tambahan.
        mathIntelligence.solve(rawText)?.takeIf { it.isNotBlank() }?.let {
            return checkedResult(Kind.MATH_EXPLANATION, mathAnswerFormatter.format(rawText, it))
        }
        numberTheory.solve(rawText)?.takeIf { it.isNotBlank() }?.let {
            return checkedResult(Kind.MATH_EXPLANATION, mathAnswerFormatter.format(rawText, it))
        }
        percentDecimal.solve(rawText)?.takeIf { it.isNotBlank() }?.let {
            return checkedResult(Kind.MATH_EXPLANATION, mathAnswerFormatter.format(rawText, it))
        }
        fractionConversion.solve(rawText)?.takeIf { it.isNotBlank() }?.let {
            return checkedResult(Kind.MATH_EXPLANATION, mathAnswerFormatter.format(rawText, it))
        }
        fractionArithmetic.solve(rawText)?.takeIf { it.isNotBlank() }?.let {
            return checkedResult(Kind.MATH_EXPLANATION, mathAnswerFormatter.format(rawText, it))
        }
        ratioProportion.solve(rawText)?.takeIf { it.isNotBlank() }?.let {
            return checkedResult(Kind.MATH_EXPLANATION, mathAnswerFormatter.format(rawText, it))
        }
        linearEquation.solve(rawText)?.takeIf { it.isNotBlank() }?.let {
            return checkedResult(Kind.MATH_EXPLANATION, mathAnswerFormatter.format(rawText, it))
        }
        geometry.solve(rawText)?.takeIf { it.isNotBlank() }?.let {
            return checkedResult(Kind.MATH_EXPLANATION, mathAnswerFormatter.format(rawText, it))
        }
        basicMath.solve(rawText)?.takeIf { it.isNotBlank() }?.let {
            return checkedResult(Kind.MATH_EXPLANATION, mathAnswerFormatter.format(rawText, it))
        }
        mathExplainer.explain(rawText)?.takeIf { it.isNotBlank() }?.let {
            return checkedResult(Kind.MATH_EXPLANATION, mathAnswerFormatter.format(rawText, it))
        }
        calculator.calculate(rawText)?.takeIf { it.isNotBlank() }?.let {
            return checkedResult(Kind.CALCULATION, mathAnswerFormatter.format(rawText, it))
        }
        multiStepStorySolver.solve(rawText)?.takeIf { it.isNotBlank() }?.let {
            return checkedResult(Kind.STORY_PROBLEM, mathAnswerFormatter.format(rawText, it))
        }
        storySolver.solve(rawText)?.takeIf { it.isNotBlank() }?.let {
            return checkedResult(Kind.STORY_PROBLEM, mathAnswerFormatter.format(rawText, it))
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

    /** Develops a follow-up response from an already verified local answer. */
    fun developCapability(request: String, topic: String = "", verifiedSource: String = ""): Result? =
        capabilityEngine.develop(request, topic, verifiedSource)
            ?.let { checkedResult(Kind.COMPOSITION, it.answer) }

    fun compose(rawText: String): Result? =
        composer.respond(rawText)
            ?.takeIf { it.isNotBlank() }
            ?.let { checkedResult(Kind.COMPOSITION, it) }
}
