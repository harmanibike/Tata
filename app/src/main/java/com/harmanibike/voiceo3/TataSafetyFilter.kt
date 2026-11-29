package com.harmanibike.voiceo3

/**
 * Lightweight on-device safety layer. It does not send text anywhere and does not
 * store the unredacted input. This is a conservative first pass, not a substitute
 * for a trained content classifier.
 */
object TataSafetyFilter {
    private val email = Regex("(?i)\\b[A-Z0-9._%+-]+@[A-Z0-9.-]+\\.[A-Z]{2,}\\b")
    private val phone = Regex("(?<!\\d)(?:\\+?62|0)8[1-9][0-9 .-]{6,13}[0-9](?!\\d)")
    private val nik = Regex("(?<!\\d)\\d{16}(?!\\d)")
    private val longSecret = Regex("(?i)\\b(?:password|kata sandi|sandi|pin)\\s*(?:saya\\s*)?(?:adalah|:|=)\\s*[^\\s,;]+")
    private val address = Regex("(?i)\\b(?:alamat rumah|alamat lengkap|alamat saya)\\s*(?:adalah|:)?\\s*[^.!?\\n]+")

    private val unsafeRequests = listOf(
        "cara memperkosa", "cara melecehkan secara seksual", "seks eksplisit",
        "video porno", "pornografi eksplisit", "cara membunuh", "cara menyiksa",
        "cara melukai orang", "cara menyakiti orang", "cara membuat bom",
        "cara merakit bom", "cara membuat senjata untuk menyerang", "instruksi mutilasi"
    )

    fun redactPrivateData(text: String): String {
        var safe = text
        safe = email.replace(safe, "[EMAIL DISAMARKAN]")
        safe = phone.replace(safe) { match ->
            val digits = match.value.filter(Char::isDigit)
            if (digits.length >= 8) digits.take(2) + "******" + digits.takeLast(2)
            else "[NOMOR DISAMARKAN]"
        }
        safe = nik.replace(safe, "[NIK DISAMARKAN]")
        safe = longSecret.replace(safe) { match ->
            val prefix = match.value.substringBefore(Regex("(?i)(adalah|:|=)"))
            "$prefix: [RAHASIA DISAMARKAN]"
        }
        safe = address.replace(safe) { match ->
            match.value.substringBefore(Regex("(?i)(adalah|:)")) + ": [ALAMAT DISAMARKAN]"
        }
        return safe
    }

    fun refusalFor(text: String): String? {
        val normalized = text.lowercase()
        val educationalContext = listOf(
            "edukasi", "pendidikan", "sejarah", "berita", "pencegahan",
            "kesehatan", "hukum", "pertolongan", "keselamatan", "analisis"
        ).any(normalized::contains)
        if (educationalContext) return null
        return if (unsafeRequests.any(normalized::contains)) {
            "Maaf, saya tidak dapat membantu membuat konten seksual eksplisit atau memberi petunjuk untuk melakukan kekerasan. Saya tetap bisa membantu dengan informasi edukatif, pencegahan, keselamatan, atau bantuan yang tidak membahayakan."
        } else null
    }

    fun protectOutput(text: String): String = redactPrivateData(text)
}
