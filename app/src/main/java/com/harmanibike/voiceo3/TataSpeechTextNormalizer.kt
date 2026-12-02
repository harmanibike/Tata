package com.harmanibike.voiceo3

/**
 * Mengubah notasi matematika dan Markdown menjadi kalimat alami untuk TTS
 * bahasa Indonesia. Teks chat asli tidak diubah.
 */
internal object TataSpeechTextNormalizer {
    fun normalize(input: String): String {
        if (input.isBlank()) return input
        val plainText = stripFormatting(input)
        return plainText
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
            .replace(Regex("[ \\t]{2,}"), " ")
            // Newlines are real pauses, not the two literal characters backslash+n.
            .replace(Regex(" *\\n *"), "\n")
            .replace(Regex("\\n{3,}"), "\n\n")
            .trim()
    }

    /**
     * Hapus delimiter Markdown secara berpasangan terlebih dahulu. Asterisk
     * yang tersisa di antara angka tetap diperlakukan sebagai perkalian.
     */
    private fun stripFormatting(input: String): String {
        return input
            .replace(Regex("\\*\\*(.+?)\\*\\*", setOf(RegexOption.DOT_MATCHES_ALL)), "$1")
            .replace(Regex("(?<!\\*)\\*(?!\\*)(.+?)(?<!\\*)\\*(?!\\*)", setOf(RegexOption.DOT_MATCHES_ALL)), "$1")
            .replace(Regex("__(.+?)__", setOf(RegexOption.DOT_MATCHES_ALL)), "$1")
            .replace(Regex("(?<!_)_(?!_)(.+?)(?<!_)_(?!_)"), "$1")
            // Asteris left as a mathematical operator: 2 * 3 or 2*3.
            .replace(Regex("(?<=\\d)\\*(?=\\d)"), " × ")
            .replace(Regex("(?<=\\s)\\*(?=\\s)"), " × ")
            // Underscores used as separators in identifiers are silent word breaks.
            .replace(Regex("(?<=\\w)_(?=\\w)"), " ")
            // Remove leaked LaTeX escape slashes before numbers or delimiters.
            .replace(Regex("\\\\(?=[A-Za-z0-9()\\[\\]{}])"), "")
    }
}
