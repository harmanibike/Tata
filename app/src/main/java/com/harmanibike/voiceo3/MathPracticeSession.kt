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
            .trim().trimEnd('.', '!', '?', ',')
        val value = cleanAnswer.toLongOrNull() ?: parseIndonesianNumber(cleanAnswer) ?: return null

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
        private val numberWords = mapOf(
            "nol" to 0L, "kosong" to 0L, "satu" to 1L, "dua" to 2L,
            "tiga" to 3L, "empat" to 4L, "lima" to 5L, "enam" to 6L,
            "tujuh" to 7L, "delapan" to 8L, "sembilan" to 9L
        )

        /** Accepts common Indonesian speech-recognition forms such as "dua puluh lima". */
        private fun parseIndonesianNumber(raw: String): Long? {
            var text = raw.lowercase(java.util.Locale.ROOT)
                .replace(Regex("[^a-z\\s]"), " ")
                .trim()
            if (text.isBlank()) return null
            val negative = text.startsWith("minus ")
            if (negative) text = text.removePrefix("minus ").trim()
            text = text.replace(Regex("\\bsepuluh\\b"), "sepuluh")
                .replace(Regex("\\bsebelas\\b"), "sebelas")
                .replace(Regex("\\bseratus\\b"), "satu ratus")
                .replace(Regex("\\bseribu\\b"), "satu ribu")
                .replace(Regex("\\bsejuta\\b"), "satu juta")
            val tokens = text.split(Regex("\\s+"))
            var total = 0L
            var current = 0L
            for (token in tokens) {
                val unit = numberWords[token]
                when {
                    unit != null -> current += unit
                    token == "sepuluh" -> current += 10
                    token == "sebelas" -> current += 11
                    token == "belas" -> current = (if (current == 0L) 1L else current) + 10L
                    token == "puluh" -> current = if (current >= 100L) (current / 100L) * 100L + (current % 100L) * 10L else (if (current == 0L) 1L else current) * 10L
                    token == "ratus" -> current = (if (current == 0L) 1L else current) * 100L
                    token == "ribu" -> {
                        total += (if (current == 0L) 1L else current) * 1_000L
                        current = 0L
                    }
                    token == "juta" -> {
                        total += (if (current == 0L) 1L else current) * 1_000_000L
                        current = 0L
                    }
                    else -> return null
                }
            }
            val result = total + current
            return if (negative) -result else result
        }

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
