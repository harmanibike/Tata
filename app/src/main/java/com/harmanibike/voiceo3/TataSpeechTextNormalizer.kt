package com.harmanibike.voiceo3

/**
 * Mengubah notasi matematika menjadi kalimat yang lebih alami untuk mesin
 * Text-to-Speech bahasa Indonesia. Teks chat asli tidak diubah.
 */
internal object TataSpeechTextNormalizer {
    fun normalize(input: String): String {
        if (input.isBlank()) return input
        return input
            .replace(
                Regex("(?i)\\bL\\s*=\\s*(?:1\\s*/\\s*2|½)\\s*[×*]\\s*a\\s*[×*]\\s*t\\b"),
                "luas sama dengan setengah dikali alas dikali tinggi"
            )
            .replace(Regex("(?i)\\b1\\s*/\\s*2\\b"), "setengah")
            .replace("½", "setengah")
            .replace("⅓", "sepertiga")
            .replace("⅔", "dua pertiga")
            .replace("¼", "seperempat")
            .replace("¾", "tiga perempat")
            // Handle compound comparison operators before replacing the equals sign.
            .replace(">=", " lebih besar atau sama dengan ")
            .replace("≥", " lebih besar atau sama dengan ")
            .replace("<=", " lebih kecil atau sama dengan ")
            .replace("≤", " lebih kecil atau sama dengan ")
            .replace("!=", " tidak sama dengan ")
            .replace("≈", " kira-kira sama dengan ")
            .replace(">", " lebih besar dari ")
            .replace("<", " lebih kecil dari ")
            .replace("×", " dikali ")
            .replace("*", " dikali ")
            .replace("÷", " dibagi ")
            .replace("/", " dibagi ")
            .replace("+", " ditambah ")
            .replace("−", " dikurangi ")
            .replace("–", " dikurangi ")
            .replace("=", " sama dengan ")
            .replace(Regex("\\^\\s*([0-9]+)"), " pangkat $1 ")
            .replace("%", " persen ")
            .replace("²", " kuadrat")
            .replace("³", " pangkat tiga")
            .replace("√", " akar kuadrat ")
            .replace("π", " pi ")
            .replace(Regex("\\s+"), " ")
            .trim()
    }
}
