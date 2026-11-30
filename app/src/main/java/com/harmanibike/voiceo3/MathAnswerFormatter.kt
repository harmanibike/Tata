package com.harmanibike.voiceo3

import java.util.Locale

/**
 * Menyeragamkan jawaban matematika tanpa menghitung ulang hasil mesin spesialis.
 * Tingkat bahasa dapat dipilih atau dideteksi secara konservatif dari bentuk soal.
 */
internal class MathAnswerFormatter {
    enum class Level { AUTO, SD, SMP, SMA }

    fun format(question: String, rawAnswer: String, requestedLevel: Level = Level.AUTO): String {
        val cleanAnswer = rawAnswer.trim()
        val lines = cleanAnswer.lines().filter { it.isNotBlank() }
        val answerIndex = lines.indexOfLast { line ->
            Regex("(?i)^(jawaban akhir|jawaban|hasil paling sederhana|hasil perhitungannya adalah)\\s*:?\\s*")
                .containsMatchIn(line.trim())
        }
        val finalAnswer = if (answerIndex >= 0) {
            lines[answerIndex].trim().replace(
                Regex("(?i)^(jawaban akhir|jawaban|hasil paling sederhana|hasil perhitungannya adalah)\\s*:?\\s*"),
                ""
            ).trim()
        } else lines.lastOrNull()?.trim().orEmpty()
        val steps = if (answerIndex >= 0) lines.take(answerIndex).joinToString("\n") else cleanAnswer
        val level = if (requestedLevel == Level.AUTO) detectLevel(question, cleanAnswer) else requestedLevel
        val explanation = explainMethod(question, cleanAnswer, level)
        return buildString {
            append("1. DIKETAHUI\n")
            append(question.trim())
            append("\n\n2. DITANYA\n")
            append(findAskedPart(question))
            append("\n\n3. LANGKAH-LANGKAH\n")
            append(steps.ifBlank { cleanAnswer })
            append("\n\n4. PENJELASAN\n")
            append(explanation)
            append("\n\n5. JAWABAN AKHIR\n")
            append(finalAnswer.ifBlank { cleanAnswer })
        }
    }

    private fun detectLevel(question: String, answer: String): Level {
        val text = "$question $answer".lowercase(Locale("id", "ID"))
        return when {
            Regex("\\bx\\s*[=+*/-]|\\([^)]*x[^)]*\\)").containsMatchIn(text) ||
                text.contains("akar kuadrat") || text.contains("persamaan") ||
                text.contains("variabel") -> Level.SMA
            text.contains("persentase") || text.contains("persen") || text.contains("%") ||
                text.contains("perbandingan") || text.contains("proporsi") ||
                text.contains("pecahan") || text.contains("desimal") ||
                text.contains("fpb") || text.contains("kpk") -> Level.SMP
            else -> Level.SD
        }
    }

    private fun findAskedPart(question: String): String {
        val text = question.trim().removeSuffix("?").trim()
        val match = Regex(
            "(?i)(berapa\\b.*|tentukan\\b.*|carilah\\b.*|hitunglah\\b.*|hitung\\b.*|sederhanakan\\b.*|ubah\\b.*|konversi\\b.*)$"
        ).find(text)
        return match?.value?.replaceFirstChar { it.lowercase(Locale("id", "ID")) }
            ?.ifBlank { null } ?: "Hasil yang diminta dari soal tersebut."
    }

    private fun explainMethod(question: String, answer: String, level: Level): String {
        val text = "$question $answer".lowercase(Locale("id", "ID"))
        val topic = when {
            text.contains("fpb") || text.contains("algoritma euclid") -> "fpb"
            text.contains("kpk") -> "kpk"
            text.contains("persentase") || text.contains("persen") || text.contains("%") -> "percent"
            text.contains("perbandingan") || text.contains("proporsi") || text.contains("perkalian silang") -> "ratio"
            text.contains("pecahan") || Regex("\\d+\\s*/\\s*\\d+").containsMatchIn(text) -> "fraction"
            text.contains("persamaan") || Regex("\\bx\\s*=").containsMatchIn(text) -> "equation"
            text.contains("akar kuadrat") || text.contains("√") -> "root"
            text.contains("luas") || text.contains("keliling") || text.contains("volume") -> "geometry"
            text.contains("pemeriksaan") -> "check"
            else -> "general"
        }
        return when (level) {
            Level.SD -> when (topic) {
                "fpb" -> "Kita mencari angka terbesar yang bisa membagi semua bilangan tanpa sisa."
                "kpk" -> "Kita mencari kelipatan yang sama dan paling kecil."
                "percent" -> "Persen berarti bagian dari 100. Kita ubah persen menjadi bagian yang bisa dihitung."
                "ratio" -> "Perbandingan menunjukkan hubungan antara dua jumlah. Kedua angka harus dibagi dengan angka yang sama agar bentuknya tetap setara."
                "fraction" -> "Pecahan menunjukkan beberapa bagian dari satu benda utuh. Perhatikan pembilang di atas dan penyebut di bawah."
                "equation" -> "Bayangkan tanda sama dengan seperti timbangan. Agar tetap seimbang, lakukan hal yang sama pada kedua sisi."
                "root" -> "Akar kuadrat adalah angka yang jika dikalikan dengan dirinya sendiri menghasilkan angka yang ditanyakan."
                "geometry" -> "Bangun datar dan bangun ruang punya rumus berbeda. Pastikan ukuran sisi, panjang, lebar, tinggi, atau jari-jari sudah diketahui."
                "check" -> "Kita cek dengan cara kebalikan untuk memastikan hasilnya benar."
                else -> "Kita kerjakan satu langkah demi satu langkah, lalu cek kembali hasilnya."
            }
            Level.SMP -> when (topic) {
                "fpb" -> "FPB adalah faktor persekutuan terbesar. Pembagian berulang digunakan sampai sisa pembagian menjadi nol."
                "kpk" -> "KPK adalah kelipatan persekutuan positif terkecil dari bilangan-bilangan yang diberikan."
                "percent" -> "Persentase menyatakan per seratus. Gunakan persen ÷ 100 untuk memperoleh bentuk desimal, lalu kalikan dengan nilai keseluruhan jika mencari bagian."
                "ratio" -> "Sederhanakan rasio dengan membagi setiap suku menggunakan FPB. Pada proporsi, perkalian silang digunakan untuk mempertahankan kesetaraan kedua rasio."
                "fraction" -> "Untuk tambah atau kurang, samakan penyebut terlebih dahulu. Untuk kali, kalikan pembilang dan penyebut; untuk bagi, kalikan dengan kebalikan pecahan kedua."
                "equation" -> "Kumpulkan suku yang memuat variabel pada satu ruas dan konstanta pada ruas lain. Operasi pada kedua ruas harus tetap seimbang."
                "root" -> "√n adalah bilangan tidak negatif yang kuadratnya sama dengan n. Periksa hasil dengan menguadratkannya kembali."
                "geometry" -> "Rumus geometri dipilih berdasarkan bentuk dan besaran yang dicari: luas untuk daerah 2D, keliling untuk panjang batas, dan volume untuk ruang 3D."
                "check" -> "Gunakan operasi kebalikan atau substitusi untuk memeriksa apakah hasil memenuhi soal."
                else -> "Pilih operasi berdasarkan hubungan antar informasi, hitung berurutan, dan periksa hasilnya."
            }
            Level.SMA, Level.AUTO -> when (topic) {
                "fpb" -> "FPB diperoleh dari faktor prima bersama dengan pangkat terkecil, atau melalui algoritma Euclid hingga sisa nol."
                "kpk" -> "KPK diperoleh dari seluruh faktor prima dengan pangkat terbesar yang muncul pada faktorisasi bilangan."
                "percent" -> "Persentase adalah rasio terhadap 100. Secara matematis, p% = p/100; bagian diperoleh dengan mengalikan rasio tersebut dengan keseluruhan."
                "ratio" -> "Rasio a:b menyatakan perbandingan dua besaran. Kesetaraan rasio dapat diuji dengan a×d = b×c; penyederhanaan membagi kedua suku dengan FPB."
                "fraction" -> "Operasi pecahan mengikuti sifat bilangan rasional: samakan penyebut untuk penjumlahan/pengurangan, kalikan langsung untuk perkalian, dan gunakan invers perkalian untuk pembagian."
                "equation" -> "Persamaan ekuivalen dipertahankan dengan menerapkan operasi yang sama pada kedua ruas. Isolasi variabel dilakukan dengan operasi invers."
                "root" -> "Akar kuadrat utama √n merupakan solusi tidak negatif dari x² = n untuk n ≥ 0. Nilai pendekatan perlu dibedakan dari akar eksak."
                "geometry" -> "Dimensi besaran harus konsisten: keliling berdimensi panjang, luas panjang kuadrat, dan volume panjang kubik. Rumus diturunkan dari dimensi bangun yang sesuai."
                "check" -> "Substitusi hasil ke persamaan awal atau gunakan operasi invers untuk menguji konsistensi solusi."
                else -> "Modelkan informasi sebagai hubungan matematis, terapkan operasi yang ekuivalen, lalu validasi hasil terhadap kondisi awal."
            }
        }
    }
}
