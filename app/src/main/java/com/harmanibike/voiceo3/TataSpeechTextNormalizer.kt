package com.harmanibike.voiceo3

/**
 * Mengubah notasi matematika menjadi kalimat yang lebih alami untuk mesin
 * Text-to-Speech bahasa Indonesia. Teks chat asli tidak diubah.
 */
internal object TataSpeechTextNormalizer {
    fun normalize(input: String): String {
        if (input.isBlank()) return input
        return input
            .replace(Regex("(?i)\\b1\\s*/\\s*2\\b"), "setengah")
            .replace("½", "setengah")
            .replace("⅓", "sepertiga")
            .replace("⅔", "dua pertiga")
            .replace("¼", "seperempat")
            .replace("¾", "tiga perempat")
            .replace("×", " dikali ")
            .replace("*", " dikali ")
            .replace("÷", " dibagi ")
            .replace("/", " dibagi ")
            .replace("+", " ditambah ")
            .replace("−", " dikurangi ")
            .replace("–", " dikurangi ")
            .replace("=", " sama dengan ")
            .replace("²", " kuadrat")
            .replace("³", " pangkat tiga")
            .replace("√", " akar kuadrat ")
            .replace("π", " pi ")
            .replace(Regex("\\s+"), " ")
            .trim()
    }
}
