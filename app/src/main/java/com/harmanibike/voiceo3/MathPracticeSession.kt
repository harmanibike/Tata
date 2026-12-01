package com.harmanibike.voiceo3

/**
 * Latihan singkat yang mengikuti penjelasan Tata.
 * Hanya menyimpan satu soal aktif di memori sesi; tidak menulis jawaban anak ke Learning Lab.
 */
internal class MathPracticeSession private constructor(
    val expression: String,
    private val left: Long,
    private val right: Long,
    private val operator: Char,
    private val expected: Long
) {
    private var attempts = 0
    var isComplete: Boolean = false
        private set

    fun answer(rawAnswer: String): String? {
        if (isComplete) return null
        val cleanAnswer = rawAnswer.trim()
            .replace(Regex("(?i)^(jawabannya|hasilnya|jawaban saya)\\s*[:=]?\\s*"), "")
            .trim().trimEnd('.', '!', '?')
        if (!cleanAnswer.matches(Regex("-?\\d+"))) return null
        val value = cleanAnswer.toLongOrNull() ?: return null

        if (value == expected) {
            isComplete = true
            return "Betul! Hebat, jawabanmu $expected. Kamu berhasil menyelesaikan latihan ini. Bisa jelaskan bagaimana kamu menemukan hasilnya?"
        }

        attempts++
        return when (attempts) {
            1 -> firstHint()
            2 -> secondHint()
            else -> {
                isComplete = true
                "Belum apa-apa, kita pelajari bersama. Jawaban yang benar adalah $expected. ${explanation()} Coba ulangi soal serupa agar semakin paham."
            }
        }
    }

    private fun firstHint(): String = when (operator) {
        '*', 'x' -> "Belum tepat, tidak apa-apa. Ingat, perkalian adalah penjumlahan berulang. Untuk $expression, jumlahkan $left sebanyak $right kali."
        '+' -> "Belum tepat, ayo coba lagi. Mulai dari $left, lalu maju sebanyak $right langkah."
        '-' -> "Belum tepat, ayo coba lagi. Mulai dari $left, lalu mundur sebanyak $right langkah."
        '/' -> "Belum tepat, tidak apa-apa. Coba bagikan $left benda ke dalam $right kelompok yang sama banyak."
        else -> "Coba hitung kembali secara perlahan."
    }

    private fun secondHint(): String = when (operator) {
        '*', 'x' -> {
            val terms = if (right in 1..12) List(right.toInt()) { left.toString() }.joinToString(" + ") else "$left × $right"
            "Petunjuk berikutnya: tulis penjumlahan berulangnya: $terms. Berapa jumlah semuanya?"
        }
        '+' -> "Petunjuk berikutnya: $left + $right. Kamu bisa memecah $right menjadi puluhan dan satuan, lalu menjumlahkannya."
        '-' -> "Petunjuk berikutnya: $left − $right. Kurangi sedikit demi sedikit sampai selesai."
        '/' -> "Petunjuk berikutnya: cari angka yang jika dikalikan $right hasilnya $left."
        else -> "Periksa kembali langkah hitungmu."
    }

    private fun explanation(): String = when (operator) {
        '*', 'x' -> "Karena $left dikalikan $right sama dengan $expected."
        '+' -> "Karena $left ditambah $right sama dengan $expected."
        '-' -> "Karena $left dikurangi $right sama dengan $expected."
        '/' -> "Karena $left dibagi $right sama dengan $expected."
        else -> ""
    }

    companion object {
        fun fromTutorAnswer(answer: String): MathPracticeSession? {
            val prompt = Regex("(?i)Coba latihan\\s*:\\s*(-?\\d{1,9})\\s*([+−×x*/÷-])\\s*(-?\\d{1,9})")
                .find(answer) ?: return null
            val left = prompt.groupValues[1].toLongOrNull() ?: return null
            val operator = prompt.groupValues[2].first()
            val right = prompt.groupValues[3].toLongOrNull() ?: return null
            val normalizedOperator = when (operator) {
                '×', 'x' -> '*'
                '÷' -> '/'
                '−' -> '-'
                else -> operator
            }
            val expected = when (normalizedOperator) {
                '+' -> left + right
                '-' -> left - right
                '*', 'x' -> left * right
                '/' -> if (right == 0L || left % right != 0L) return null else left / right
                else -> return null
            }
            return MathPracticeSession("$left $normalizedOperator $right", left, right, normalizedOperator, expected)
        }
    }
}
