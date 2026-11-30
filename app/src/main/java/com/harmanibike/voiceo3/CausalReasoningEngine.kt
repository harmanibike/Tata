package com.harmanibike.voiceo3

import java.util.Locale

/** Menilai struktur klaim sebab-akibat dan kesimpulan, bukan memverifikasi fakta. */
internal class CausalReasoningEngine {
    enum class RelationType { CAUSAL_CLAIM, CORRELATION_ONLY, CONDITIONAL_VALID, CONDITIONAL_INVALID, INSUFFICIENT_INFORMATION }
    data class Analysis(
        val type: RelationType,
        val cause: String? = null,
        val effect: String? = null,
        val conclusion: String,
        val caveat: String
    )

    fun analyze(rawText: String): Analysis? {
        val text = normalize(rawText)
        if (text.isBlank()) return null
        analyzeConditional(text)?.let { return it }

        val correlation = Regex("^(.+?) (?:berhubungan dengan|berkaitan dengan|beriringan dengan|terjadi bersamaan dengan) (.+)$").matchEntire(text)
        if (correlation != null) {
            val a = correlation.groupValues[1].trim()
            val b = correlation.groupValues[2].trim()
            return Analysis(RelationType.CORRELATION_ONLY, a, b,
                "Kalimat ini menyatakan hubungan antara '$a' dan '$b', tetapi belum menyatakan bahwa salah satunya menyebabkan yang lain.",
                "Korelasi tidak otomatis membuktikan sebab-akibat. Perlu urutan waktu, mekanisme yang masuk akal, bukti, dan pemeriksaan kemungkinan faktor ketiga.")
        }

        val patterns = listOf(
            Regex("^(.+?) menyebabkan (.+)$"),
            Regex("^(.+?) mengakibatkan (.+)$"),
            Regex("^(.+?) memicu (.+)$")
        )
        for (pattern in patterns) {
            val m = pattern.matchEntire(text) ?: continue
            val cause = m.groupValues[1].trim()
            val effect = m.groupValues[2].trim()
            return Analysis(RelationType.CAUSAL_CLAIM, cause, effect,
                "Kalimat mengajukan klaim bahwa '$cause' menyebabkan '$effect'.",
                "Ini baru identifikasi klaim, bukan verifikasi. Periksa bukti, urutan waktu, mekanisme, dan kemungkinan penyebab lain.")
        }
        val because = Regex("^(.+?) karena (.+)$").matchEntire(text)
        if (because != null) {
            val effect = because.groupValues[1].trim()
            val cause = because.groupValues[2].trim()
            return Analysis(RelationType.CAUSAL_CLAIM, cause, effect,
                "Kalimat menyebut '$cause' sebagai alasan atau penyebab '$effect'.",
                "Pola bahasa 'karena' belum membuktikan bahwa alasan tersebut benar atau satu-satunya penyebab. Perlu bukti dan konteks.")
        }

        val asks = Regex("\\b(mengapa|kenapa|apa penyebab|apa alasan|apa yang menyebabkan|apa akibat|apa dampak|apa pengaruh)\\b").containsMatchIn(text)
        if (asks) return Analysis(RelationType.INSUFFICIENT_INFORMATION,
            conclusion = "Pertanyaan meminta penjelasan sebab atau akibat, tetapi hubungan spesifiknya belum cukup jelas untuk disimpulkan.",
            caveat = "Sebutkan kejadian atau kondisi yang dimaksud. Tata tidak akan mengarang penyebab tanpa konteks.")
        return null
    }

    private fun analyzeConditional(text: String): Analysis? {
        val m = Regex("^(?:jika|kalau) (.+?), maka (.+?), (.+?), maka (.+)$").matchEntire(text) ?: return null
        val condition = m.groupValues[1].trim()
        val result = m.groupValues[2].trim()
        val second = m.groupValues[3].trim()
        val conclusion = m.groupValues[4].trim()
        return when {
            second == condition && conclusion == result -> Analysis(RelationType.CONDITIONAL_VALID, condition, result,
                "Kesimpulan mengikuti premis (modus ponens): aturan menyatakan '$result' jika '$condition', dan premis menyatakan '$condition'.",
                "Ini hanya memeriksa validitas bentuk logika. Kebenaran aturan dan premis tetap perlu diperiksa.")
            second == result && conclusion == condition -> Analysis(RelationType.CONDITIONAL_INVALID, condition, result,
                "Kesimpulan tidak otomatis mengikuti. Dari 'jika $condition maka $result' dan '$result', tidak sah langsung menyimpulkan '$condition'.",
                "Ini adalah kekeliruan membenarkan akibat (affirming the consequent); hasil yang sama mungkin memiliki penyebab lain.")
            second == "tidak $condition" && conclusion == "tidak $result" -> Analysis(RelationType.CONDITIONAL_INVALID, condition, result,
                "Kesimpulan tidak otomatis mengikuti. Tidak terpenuhinya '$condition' belum membuktikan '$result' tidak terjadi.",
                "Ini adalah kekeliruan menyangkal syarat (denying the antecedent); akibat dapat terjadi melalui kondisi lain.")
            second == "tidak $result" && conclusion == "tidak $condition" -> Analysis(RelationType.CONDITIONAL_VALID, condition, result,
                "Kesimpulan mengikuti premis (modus tollens): jika '$condition' maka '$result'; '$result' tidak terjadi; jadi '$condition' tidak terpenuhi.",
                "Validitas bentuk logika bergantung pada aturan dan premis yang benar serta makna istilah yang konsisten.")
            else -> Analysis(RelationType.INSUFFICIENT_INFORMATION, condition, result,
                "Aturan bersyarat terdeteksi, tetapi premis kedua dan kesimpulannya belum cocok dengan pola yang dapat dipastikan.",
                "Tata perlu kalimat premis dan kesimpulan yang lebih jelas agar tidak menebak.")
        }
    }

    private fun normalize(value: String): String =
        value.lowercase(Locale("id", "ID")).replace('’', '\'')
            .replace(Regex("[?!.:;]"), " ").replace(Regex("\\s+"), " ").trim()
}
