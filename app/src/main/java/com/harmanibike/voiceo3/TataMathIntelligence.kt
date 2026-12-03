package com.harmanibike.voiceo3

/**
 * Satu-satunya pintu pemrosesan matematika Tata.
 * Seluruh solver spesialis dipanggil dari sini; coordinator tidak membuat
 * atau memanggil solver matematika secara langsung.
 * Semua pemrosesan lokal, deterministik, tanpa API/GGUF.
 */
internal class TataMathIntelligence {
    private val trigonometry = TrigonometryEngine()
    private val quadratic = QuadraticEquationEngine()
    private val spltv = SpltvEngine()
    private val spldv = SpldvEngine()
    private val inequalities = LinearInequalityEngine()
    private val linear = LinearEquationEngine()
    private val pythagorean = PythagoreanEngine()
    private val geometry = GeometryMeasurementEngine()
    private val fractions = FractionArithmeticEngine()
    private val fractionConversion = FractionConversionEngine()
    private val percentages = PercentDecimalEngine()
    private val ratios = RatioProportionEngine()
    private val numberTheory = NumberTheoryEngine()
    private val basic = BasicMathUnderstandingEngine()
    private val multiStepStory = MultiStepStoryProblemSolver()
    private val story = StoryProblemSolver()
    private val calculator = LocalReasoningEngine()
    private val explanation = MathExplanationEngine()
    private val calculus = CalculusEngine()
    private val statisticsProbability = StatisticsProbabilityEngine()

    enum class AnswerType { CALCULATION, MATH_EXPLANATION, STORY_PROBLEM }
    data class Answer(val text: String, val type: AnswerType)

    fun solve(rawText: String): String? = solveDetailed(rawText)?.text

    fun solveDetailed(rawText: String): Answer? {
        val text = rawText.trim()
        if (text.isEmpty()) return null

        trigonometry.solve(text)?.let { return Answer(it, AnswerType.MATH_EXPLANATION) }
        quadratic.solve(text)?.let { return Answer(it, AnswerType.MATH_EXPLANATION) }
        spltv.solve(text)?.let { return Answer(it, AnswerType.MATH_EXPLANATION) }
        spldv.solve(text)?.let { return Answer(it, AnswerType.MATH_EXPLANATION) }
        inequalities.solve(text)?.let { return Answer(it, AnswerType.MATH_EXPLANATION) }
        linear.solve(text)?.let { return Answer(it, AnswerType.MATH_EXPLANATION) }
        pythagorean.solve(text)?.let { return Answer(it, AnswerType.MATH_EXPLANATION) }
        geometry.solve(text)?.let { return Answer(it, AnswerType.MATH_EXPLANATION) }
        fractions.solve(text)?.let { return Answer(it, AnswerType.MATH_EXPLANATION) }
        fractionConversion.solve(text)?.let { return Answer(it, AnswerType.MATH_EXPLANATION) }
        percentages.solve(text)?.let { return Answer(it, AnswerType.MATH_EXPLANATION) }
        ratios.solve(text)?.let { return Answer(it, AnswerType.MATH_EXPLANATION) }
        numberTheory.solve(text)?.let { return Answer(it, AnswerType.MATH_EXPLANATION) }
        basic.solve(text)?.let { return Answer(it, AnswerType.MATH_EXPLANATION) }
        statisticsProbability.solve(text)?.let { return Answer(it, AnswerType.MATH_EXPLANATION) }
        // Kalkulus simbolik harus diprioritaskan sebelum parser ekspresi umum.
        calculus.solve(text)?.let { return Answer(it, AnswerType.MATH_EXPLANATION) }

        multiStepStory.solve(text)?.let { return Answer(it, AnswerType.STORY_PROBLEM) }
        story.solve(text)?.let { return Answer(it, AnswerType.STORY_PROBLEM) }

        // Ekspresi aritmetika menggunakan parser eksak yang menyertakan langkah hitung.
        LocalMathEngine.calculateExpressionOnly(text)?.let { return Answer(it, AnswerType.CALCULATION) }
        // Fallback untuk konversi satuan dan hitungan bisnis yang bukan ekspresi biasa.
        calculator.calculate(text)?.let { return Answer(it, AnswerType.CALCULATION) }
        explanation.explain(text)?.let { return Answer(it, AnswerType.MATH_EXPLANATION) }
        MathFormulaResponder.answer(text)?.let { return Answer(it, AnswerType.MATH_EXPLANATION) }
        return null
    }
}
