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
            // Collapse horizontal spaces but retain line breaks as TTS pauses.
            .replace(Regex("[ \\t]{2,}"), " ")
            .replace(Regex(" *\\n *"), "\\n")
            .replace(Regex("\\n{3,}"), "\\n\\n")
            .trim()
    }

    /**
     * Menghapus penanda format Markdown tanpa menghapus tanda * yang berada
     * di antara operand (misalnya 2 * 3). Baris baru tetap dipertahankan.
     */
    private fun stripFormatting(input: String): String {
        return input
            // Preserve compact multiplication before removing emphasis markers.
            .replace(Regex("(?<=\\S)\\s*\\*\\s*(?=\\S)"), " × ")
            // Bold/italic markers at the start or end of a formatted span.
            .replace(Regex("(?<!\\S)\\*{1,2}(?=\\S)|(?<=\\S)\\*{1,2}(?!\\S)"), "")
            .replace(Regex("(?<!\\S)_{1,2}(?=\\S)|(?<=\\S)_{1,2}(?!\\S)"), "")
            // Underscores inside identifiers become natural word boundaries.
            .replace(Regex("(?<=\\w)_(?=\\w)"), " ")
            // Remove LaTeX escape slashes that leak into plain text (e.g. \\10).
            .replace(Regex("\\\\(?=[A-Za-z0-9])"), "")
            // Remove remaining formatting backslashes before punctuation.
            .replace(Regex("\\\\(?=[()\\[\\]{}])"), "")
    }
}
