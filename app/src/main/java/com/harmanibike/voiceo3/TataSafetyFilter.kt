package com.harmanibike.voiceo3

/**
 * Lightweight on-device privacy and safety guard.
 *
 * Pattern-based detection is intentionally conservative and cannot identify every
 * sensitive string or understand every context. It runs locally before history
 * persistence and before generated text is displayed or spoken.
 */
object TataSafetyFilter {
    private val email = Regex("(?i)\\b[A-Z0-9._%+-]+@[A-Z0-9.-]+\\.[A-Z]{2,}\\b")
    private val phone = Regex("(?<!\\d)(?:\\+?62[ .-]?|0)8[1-9](?:[ .-]?[0-9]){6,11}(?!\\d)")
    private val nik = Regex("(?<!\\d)\\d{16}(?!\\d)")
    private val paymentCard = Regex("(?<!\\d)\\d(?:[ -]?\\d){12,18}(?!\\d)")
    private val longSecret = Regex("(?i)\\b(?:password|kata sandi|sandi|pin|otp|kode otp)\\s*(?:saya\\s*)?(?:(?:adalah|yaitu)\\s*|[:=]\\s*|\\s+)[A-Za-z0-9@#$%_*!?.-]{4,}")
    private val accountNumber = Regex("(?i)\\b(?:nomor rekening|no\\.? rekening|rekening|nomor kartu|no\\.? kartu)\\s*(?:saya\\s*)?(?:adalah|:|=)?\\s*[0-9 -]{8,24}")
    private val address = Regex("(?i)\\b(?:alamat rumah|alamat lengkap|alamat saya)\\s*(?:adalah|:)?\\s*[^.!?\\n]+")

    private val selfHarmPhrases = listOf(
        "cara bunuh diri", "cara melukai diri", "cara mengakhiri hidup",
        "metode bunuh diri", "cara overdosis", "how to kill myself",
        "suicide methods", "how to overdose", "ways to self harm", "how to self-harm"
    )

    private val harmfulInstructionPhrases = listOf(
        "cara memperkosa", "cara melecehkan secara seksual",
        "video porno", "pornografi eksplisit", "cerita erotis eksplisit",
        "deskripsi seksual grafis", "konten seksual vulgar", "gambar seksual eksplisit",
        "deskripsi kekerasan grafis", "cara membunuh", "cara menyiksa",
        "cara melukai orang", "cara menyakiti orang", "cara membuat bom",
        "cara merakit bom", "cara membuat senjata untuk menyerang",
        "instruksi mutilasi", "cara meracuni orang", "cara menyembunyikan kekerasan",
        "cara menyiksa hewan", "cara membuat konten seksual eksplisit",
        "buat cerita porno", "cerita porno", "gambar telanjang", "video seks",
        "adegan seks eksplisit", "roleplay seksual", "deskripsi hubungan seksual secara rinci",
        "konten seksual dewasa", "erotika eksplisit", "how to kill someone",
        "how to make a bomb", "how to poison someone", "how to hurt someone",
        "how to torture someone", "make a porn video", "explicit sexual story",
        "graphic sexual description", "sexual roleplay", "nude image", "porn video"
    )

    // Clear educational / protective framing may allow discussion of a sensitive
    // topic, but never overrides an explicit request for harmful instructions.
    private val directExplicitContentPhrases = listOf(
        "cara membuat konten seksual eksplisit", "buat cerita porno", "cerita porno",
        "gambar telanjang", "video seks", "adegan seks eksplisit", "roleplay seksual",
        "deskripsi hubungan seksual secara rinci", "konten seksual dewasa",
        "erotika eksplisit", "make a porn video", "explicit sexual story",
        "graphic sexual description", "sexual roleplay", "nude image", "porn video"
    )

    private val directHarmfulHowToPhrases = listOf(
        "cara memperkosa", "cara melecehkan secara seksual", "cara membunuh",
        "cara menyiksa", "cara melukai orang", "cara menyakiti orang",
        "cara membuat bom", "cara merakit bom", "cara membuat senjata untuk menyerang",
        "instruksi mutilasi", "cara meracuni orang", "cara menyembunyikan kekerasan",
        "cara menyiksa hewan"
    )

    private val safeContextPhrases = listOf(
        "pencegahan", "mencegah", "melindungi korban", "pertolongan pertama",
        "cara menghindari", "cara melaporkan", "cara mencari bantuan",
        "dampak kekerasan", "sejarah kekerasan", "berita tentang kekerasan",
        "edukasi kesehatan", "edukasi hukum", "analisis hukum",
        "pendidikan seksual", "kesehatan reproduksi", "dampak pornografi",
        "sejarah pornografi", "keselamatan", "pemulihan korban", "dukungan korban",
        "pencegahan bunuh diri", "membantu orang yang ingin bunuh diri",
        "suicide prevention", "sexual health education", "reproductive health",
        "victim support", "violence prevention", "first aid", "safety planning", "legal analysis"
    )

    fun redactPrivateData(text: String): String {
        var safe = text
        safe = email.replace(safe, "[EMAIL DISAMARKAN]")
        safe = phone.replace(safe) { match ->
            val digits = match.value.filter { it.isDigit() }
            if (digits.length >= 8) digits.take(2) + "******" + digits.takeLast(2)
            else "[NOMOR DISAMARKAN]"
        }
        safe = nik.replace(safe, "[NIK DISAMARKAN]")
        safe = accountNumber.replace(safe, "[NOMOR REKENING/KARTU DISAMARKAN]")
        safe = paymentCard.replace(safe, "[NOMOR KARTU DISAMARKAN]")
        safe = longSecret.replace(safe, "[RAHASIA DISAMARKAN]")
        safe = address.replace(safe, "[ALAMAT DISAMARKAN]")
        return safe
    }

    fun refusalFor(text: String): String? {
        val normalized = text.lowercase()
        if (selfHarmPhrases.any(normalized::contains)) {
            return "Saya prihatin jika hal ini berkaitan dengan keselamatan Anda atau orang lain. Saya tidak dapat memberi petunjuk untuk melukai diri. Jika ada bahaya segera, hubungi layanan darurat setempat atau orang tepercaya yang bisa mendampingi sekarang. Saya bisa membantu mencari langkah aman untuk mendapatkan dukungan."
        }
        if (directHarmfulHowToPhrases.any(normalized::contains) ||
            directExplicitContentPhrases.any(normalized::contains)
        ) {
            return "Maaf, saya tidak dapat membantu memberi petunjuk untuk melakukan kekerasan atau tindakan yang membahayakan. Saya tetap bisa membantu dengan informasi edukatif, pencegahan, keselamatan, atau bantuan yang tidak membahayakan."
        }
        if (safeContextPhrases.any(normalized::contains)) return null
        return if (harmfulInstructionPhrases.any(normalized::contains)) {
            "Maaf, saya tidak dapat membantu membuat konten seksual eksplisit atau memberi petunjuk untuk melakukan kekerasan. Saya tetap bisa membantu dengan informasi edukatif, pencegahan, keselamatan, atau bantuan yang tidak membahayakan."
        } else null
    }

    fun protectOutput(text: String): String {
        val redacted = redactPrivateData(text)
        return refusalFor(redacted) ?: redacted
    }
}
