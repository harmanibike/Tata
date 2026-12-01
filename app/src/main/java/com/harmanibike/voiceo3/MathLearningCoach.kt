package com.harmanibike.voiceo3

import java.util.Locale

/**
 * Mengubah hitungan dasar menjadi penjelasan belajar yang sederhana.
 * Mesin ini tidak menebak hasil: hasil harus cocok dengan jawaban kalkulator.
 */
internal class MathLearningCoach {
    fun teach(question: String, rawAnswer: String): String? {
        val expression = question.lowercase(Locale("id", "ID"))
            .replace("×", "*").replace("÷", "/")
            .replace(Regex("^(?:tolong\\s+)?(?:berapa\\s+(?:hasil\\s+dari|hasilnya)|hitunglah|hitung|berapa)\\s+"), "")
            .removeSuffix("?").removeSuffix("=").trim()
        val match = Regex("^(\\d{1,6})\\s*([+*/x-])\\s*(\\d{1,6})$").matchEntire(expression)
            ?: return null
        val a = match.groupValues[1].toLongOrNull() ?: return null
        val b = match.groupValues[3].toLongOrNull() ?: return null
        val operator = match.groupValues[2]
        val result = when (operator) {
            "+" -> a + b
            "-" -> a - b
            "*", "x" -> a * b
            "/" -> if (b == 0L || a % b != 0L) return null else a / b
            else -> return null
        }
        if (operator == "-" && result < 0) return null
        if (Regex("-?\\d+").findAll(rawAnswer).lastOrNull()?.value?.toLongOrNull()?.let { it != result } == true) {
            return null
        }

        return when (operator) {
            "*", "x" -> teachMultiplication(a, b, result)
            "+" -> teachAddition(a, b, result)
            "-" -> teachSubtraction(a, b, result)
            "/" -> teachDivision(a, b, result)
            else -> null
        }
    }

    private fun teachMultiplication(a: Long, b: Long, result: Long): String {
        val repeated = when {
            b in 1..10 -> List(b.toInt()) { a.toString() }
            a in 1..10 -> List(a.toInt()) { b.toString() }
            else -> null
        }
        return buildString {
            append("Mari kita pahami perkalian. Perkalian adalah penjumlahan berulang: ada beberapa kelompok dengan isi yang sama.\\n")
            when {
                b in 1..10 -> append("Artinya, ada $b kelompok dan setiap kelompok berisi $a.\\n")
                a in 1..10 -> append("Artinya, ada $a kelompok dan setiap kelompok berisi $b.\\n")
                else -> append("Kita bisa membayangkan $a kelompok, masing-masing berisi $b benda.\\n")
            }
            append("Bentuk perkaliannya: $a × $b = $result.\\n")
            if (repeated != null) {
                append("Jumlahkan isi setiap kelompok: ")
                append(repeated.joinToString(" + "))
                append(" = $result.\\n")
            } else {
                append("Hitung banyak kelompok dikalikan isi setiap kelompok: $a × $b = $result.\\n")
            }
            append("Jadi, hasilnya $result.\\n")
            append("Coba latihan: $a × ${b + 1}. Gunakan penjumlahan berulang untuk menemukan hasilnya.")
        }
    }

    private fun teachAddition(a: Long, b: Long, result: Long): String = buildString {
        append("Mari kita pahami penjumlahan. Penjumlahan berarti menggabungkan dua kelompok menjadi satu jumlah.\\n")
        append("Mulai dari $a, lalu tambahkan $b: $a + $b = $result.\\n")
        append("Kita bisa memeriksa dengan pengurangan: $result − $b = $a.\\n")
        append("Jadi, hasilnya $result.\\n")
        append("Coba latihan: $a + ${b + 1}. Berapa jumlahnya?")
    }

    private fun teachSubtraction(a: Long, b: Long, result: Long): String = buildString {
        append("Mari kita pahami pengurangan. Pengurangan berarti mengambil sebagian dari jumlah awal.\\n")
        append("Kita mulai dengan $a benda, lalu mengambil $b benda. Sisanya: $a − $b = $result.\\n")
        append("Pemeriksaan: tambahkan kembali benda yang diambil, $result + $b = $a.\\n")
        append("Jadi, sisanya $result.\\n")
        append("Coba latihan: $a − ${(b - 1).coerceAtLeast(0)}. Berapa sisanya?")
    }

    private fun teachDivision(a: Long, b: Long, result: Long): String = buildString {
        append("Mari kita pahami pembagian. Pembagian berarti membagi benda sama banyak ke beberapa kelompok.\\n")
        append("$a benda dibagikan sama rata kepada $b kelompok. Setiap kelompok mendapat $result benda.\\n")
        append("Pemeriksaan dengan perkalian: $b × $result = $a.\\n")
        append("Jadi, setiap kelompok mendapat $result benda.\\n")
        append("Coba latihan: $a benda dibagikan kepada ${b + 1} kelompok. Apakah setiap kelompok mendapat jumlah yang sama?")
    }
}