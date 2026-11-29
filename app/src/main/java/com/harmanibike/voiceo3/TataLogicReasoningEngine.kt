package com.harmanibike.voiceo3

import java.util.Locale

/**
 * Penalaran logika deterministik untuk premis berbahasa Indonesia.
 * Tidak mengakses jaringan, model eksternal, atau menyimpan premis sebagai fakta.
 */
internal class TataLogicReasoningEngine {
    fun analyze(raw: String): String? {
        val input = normalize(raw)
        if (input.isBlank()) return null

        val explicit = Regex("\\b(analisis logika|uji logika|tes logika|bedakan fakta dan fiksi|bedakan fiksi dan fakta|ini fakta atau fiksi|ini fiksi atau fakta|periksa penalaran)\\b")
            .containsMatchIn(input)
        val premise = input.replace(
            Regex("^(?:tolong )?(?:analisis logika|uji logika|tes logika|bedakan fakta dan fiksi|bedakan fiksi dan fakta|ini fakta atau fiksi|ini fiksi atau fakta|periksa penalaran)\\s*[:,-]?\\s*"),
            ""
        ).trim()
        if (premise.isBlank() && explicit) {
            return "Kirimkan pernyataan atau cerita yang ingin diuji. Saya akan memisahkan premis, asumsi, kesimpulan, dan konteks kenyataannya."
        }

        val hypothetical = Regex("\\b(jika|kalau|andaikan|misalkan|seandainya|anggap saja|bagaimana jika)\\b").containsMatchIn(premise)
        val fiction = Regex("\\b(dalam cerita|di dunia cerita|cerita fiksi|fiksi|fantasi|dongeng|khayalan|sihir|tokoh rekaan)\\b").containsMatchIn(premise)
        val asksClassification = explicit || Regex("\\b(fakta atau fiksi|hipotesis atau fakta|termasuk fakta|termasuk fiksi)\\b").containsMatchIn(input)

        // Contradictions that can be established from ordinary meanings, not world knowledge guesses.
        val dead = Regex("\\b(mati|meninggal|tewas)\\b").containsMatchIn(premise)
        val speaking = Regex("\\b(bicara|berbicara|ngomong|berkata|bersuara)\\b").containsMatchIn(premise)
        if (dead && speaking) {
            val prefix = if (hypothetical) "Status premis: HIPOTESIS/PENGANDAIAN. " else ""
            return prefix + "Pemeriksaan: ada pertentangan jika kalimat dimaksudkan secara harfiah di dunia nyata. Orang yang telah meninggal tidak dapat berbicara secara biologis. Namun, dalam fiksi—misalnya hantu atau rekaman suara—hal itu dapat terjadi menurut aturan cerita. Kesimpulan: kontradiktif untuk kondisi biologis biasa, tetapi belum tentu kontradiktif di dalam cerita fiksi."
        }

        val animal = Regex("\\b(ayam|kucing|anjing|hewan)\\b").containsMatchIn(premise)
        val transformation = Regex("\\b(berubah|bertransformasi|menjadi|disulap)\\b").containsMatchIn(premise)
        val stone = Regex("\\b(batu|batuan|patung batu)\\b").containsMatchIn(premise)
        if (animal && transformation && stone) {
            val prefix = if (hypothetical) "Status premis: HIPOTESIS/PENGANDAIAN. " else ""
            return prefix + "Pemeriksaan: perubahan hewan menjadi batu bukan proses biologis yang dikenal di dunia nyata. Jika premis ini bagian dari fantasi atau dongeng, perubahan itu dapat diterima sebagai aturan cerita. Jadi, jangan menyamakan kemungkinan dalam cerita dengan fakta nyata."
        }

        // Simple implication checks: if all A are B, and X is A, then X is B.
        val syllogism = Regex("^(?:jika )?semua ([\\p{L} ]+?) adalah ([\\p{L} ]+?),? maka ([\\p{L} ]+?) adalah ([\\p{L} ]+)$").matchEntire(premise)
        if (syllogism != null) {
            val a = syllogism.groupValues[1].trim()
            val b = syllogism.groupValues[2].trim()
            val x = syllogism.groupValues[3].trim()
            val y = syllogism.groupValues[4].trim()
            return if (a == x && b == y) {
                "Penalaran valid secara bentuk: premis menyatakan semua $a termasuk $b, dan kesimpulannya menyatakan $x termasuk $y. Kesimpulan mengikuti premis. Catatan: valid secara logika tidak otomatis membuktikan bahwa premis awal benar di dunia nyata."
            } else {
                "Saya belum dapat memastikan kesimpulan dari bentuk kalimat ini. Periksa apakah subjek dan kategori pada kesimpulan benar-benar cocok dengan premis."
            }
        }

        if (fiction) {
            return "Klasifikasi: FIKSI/FANTASI. Pernyataan ditempatkan dalam dunia rekaan. Saya akan menilainya berdasarkan aturan cerita, bukan menganggapnya sebagai fakta dunia nyata."
        }
        if (hypothetical && (asksClassification || !Regex("\\b(mengapa|kenapa|akibat|kesimpulan)\\b").containsMatchIn(input))) {
            return "Klasifikasi: HIPOTESIS/PENGANDAIAN. Kondisi ini sedang diminta untuk dibayangkan atau diuji, bukan dinyatakan sebagai kejadian nyata. Premis diterima sementara untuk penalaran; kebenaran faktualnya tetap perlu bukti terpisah."
        }
        if (asksClassification) {
            return "Saya belum bisa menetapkan fakta atau fiksi hanya dari label pertanyaan. Berikan klaim yang spesifik. Fakta perlu bukti yang dapat diperiksa; fiksi mengikuti aturan dunia rekaan; hipotesis adalah asumsi sementara yang diuji."
        }
        return null
    }

    private fun normalize(value: String): String =
        value.lowercase(Locale("id", "ID"))
            .replace(Regex("[^\\p{L}\\p{N} ]"), " ")
            .replace(Regex("\\s+"), " ")
            .trim()
}
