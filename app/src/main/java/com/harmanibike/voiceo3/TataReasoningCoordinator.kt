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
    private val logic: LogicContextEngine = LogicContextEngine(),
    private val calculator: LocalReasoningEngine = LocalReasoningEngine(),
    private val storySolver: StoryProblemSolver = StoryProblemSolver(),
    private val composer: TataGenerativeEngine = TataGenerativeEngine()
) {
    enum class Kind {
        LOGIC,
        CALCULATION,
        STORY_PROBLEM,
        COMPOSITION
    }

    data class Result(
        val kind: Kind,
        val answer: String
    )

    fun solveDeterministic(rawText: String): Result? {
        logic.analyze(rawText)?.takeIf { it.isNotBlank() }?.let {
            return Result(Kind.LOGIC, it)
        }
        calculator.calculate(rawText)?.takeIf { it.isNotBlank() }?.let {
            return Result(Kind.CALCULATION, it)
        }
        storySolver.solve(rawText)?.takeIf { it.isNotBlank() }?.let {
            return Result(Kind.STORY_PROBLEM, it)
        }
        return null
    }

    fun compose(rawText: String): Result? =
        composer.respond(rawText)
            ?.takeIf { it.isNotBlank() }
            ?.let { Result(Kind.COMPOSITION, it) }
}
