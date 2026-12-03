package com.harmanibike.voiceo3

/**
 * Orkestrator Tata Math Intelligence.
 *
 * Mengarahkan soal ke mesin khusus berdasarkan pola dan kebutuhan soal.
 * Mesin khusus yang menghitung didahulukan daripada katalog rumus umum,
 * agar pertanyaan dengan data numerik tidak berhenti pada jawaban formula.
 *
 * Semua pemrosesan berjalan lokal, deterministik, dan tanpa API/GGUF.
 */
internal class TataMathIntelligence {
    private val trigonometry = TrigonometryEngine()
    private val quadratic = QuadraticEquationEngine()
    private val spltv = SpltvEngine()
    private val spldv = SpldvEngine()
    private val inequalities = LinearInequalityEngine()
    private val linear = LinearEquationEngine()
    private val geometry = GeometryMeasurementEngine()
    private val pythagorean = PythagoreanEngine()
    private val fractions = FractionArithmeticEngine()
    private val percentages = PercentDecimalEngine()
    private val ratios = RatioProportionEngine()
    private val numberTheory = NumberTheoryEngine()
    private val basic = BasicMathUnderstandingEngine()
    private val multiStepStory = MultiStepStoryProblemSolver()
    private val story = StoryProblemSolver()
    private val explanation = MathExplanationEngine()

    fun solve(rawText: String): String? {
        val text = rawText.trim()
        if (text.isEmpty()) return null

        trigonometry.solve(text)?.let { return it }
        // Persamaan kuadrat dan SPLDV harus diperiksa sebelum parser linear.
        quadratic.solve(text)?.let { return it }
        spltv.solve(text)?.let { return it }
        spldv.solve(text)?.let { return it }
        inequalities.solve(text)?.let { return it }
        // Persamaan dan soal numerik terstruktur harus diselesaikan dahulu.
        linear.solve(text)?.let { return it }
        pythagorean.solve(text)?.let { return it }
        geometry.solve(text)?.let { return it }
        fractions.solve(text)?.let { return it }
        percentages.solve(text)?.let { return it }
        ratios.solve(text)?.let { return it }
        numberTheory.solve(text)?.let { return it }
        basic.solve(text)?.let { return it }

        // Soal cerita hanya dijalankan setelah pola matematika khusus diperiksa.
        multiStepStory.solve(text)?.let { return it }
        story.solve(text)?.let { return it }

        // Permintaan penjelasan ekspresi, lalu fallback ke katalog rumus.
        explanation.explain(text)?.let { return it }
        return MathFormulaResponder.answer(text)
    }
}
