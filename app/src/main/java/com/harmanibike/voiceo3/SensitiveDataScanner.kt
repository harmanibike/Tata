package com.harmanibike.voiceo3

/**
 * Detektor lokal untuk membantu mencegah data sensitif ikut diekspor.
 *
 * Scanner hanya mengembalikan kategori dan lokasi field; tidak menyalin nilai rahasia
 * ke log atau pesan diagnostik. Pemanggil wajib menampilkan temuan kepada pengguna
 * dan meminta keputusan sebelum ekspor. Ini bukan pengganti enkripsi.
 */
object SensitiveDataScanner {
    enum class Kind {
        EMAIL,
        INDONESIAN_PHONE,
        INDONESIAN_NIK,
        PAYMENT_CARD,
        CREDENTIAL
    }

    data class Field(val name: String, val value: String)

    data class Finding(
        val fieldName: String,
        val kind: Kind,
        val start: Int,
        val endExclusive: Int
    )

    private val email = Regex(
        "(?i)(?<![A-Z0-9._%+-])[A-Z0-9._%+-]{1,64}@[A-Z0-9.-]+\\\\.[A-Z]{2,}(?![A-Z0-9.-])"
    )
    private val phone = Regex(
        "(?<!\\\\d)(?:\\\\+62|62|0)8[1-9][0-9 .-]{6,13}[0-9](?!\\\\d)"
    )
    private val nik = Regex("(?<!\\\\d)\\\\d{16}(?!\\\\d)")
    private val cardCandidate = Regex("(?<!\\\\d)(?:\\\\d[ -]?){12,18}\\\\d(?!\\\\d)")
    private val credential = Regex(
        "(?i)\\\\b(?:api[_-]?key|access[_-]?token|refresh[_-]?token|password|passwd|secret)\\\\b\\\\s*[:=]\\\\s*['\\\"]?[^\\\\s,'\\\"]{6,}"
    )

    fun scan(fields: List<Field>): List<Finding> {
        val findings = mutableListOf<Finding>()
        fields.forEach { field ->
            if (field.value.isBlank()) return@forEach
            addMatches(findings, field, Kind.EMAIL, email)
            addMatches(findings, field, Kind.INDONESIAN_PHONE, phone)
            addMatches(findings, field, Kind.INDONESIAN_NIK, nik)
            addMatches(findings, field, Kind.CREDENTIAL, credential)
            cardCandidate.findAll(field.value).forEach { match ->
                val digits = match.value.filter(Char::isDigit)
                if (digits.length in 13..19 && passesLuhn(digits)) {
                    findings += Finding(field.name, Kind.PAYMENT_CARD, match.range.first, match.range.last + 1)
                }
            }
        }
        return findings.distinct().sortedWith(compareBy(Finding::fieldName, Finding::start, { it.kind.ordinal }))
    }

    private fun addMatches(
        target: MutableList<Finding>,
        field: Field,
        kind: Kind,
        pattern: Regex
    ) {
        pattern.findAll(field.value).forEach { match ->
            target += Finding(field.name, kind, match.range.first, match.range.last + 1)
        }
    }

    private fun passesLuhn(number: String): Boolean {
        var sum = 0
        var doubleDigit = false
        for (index in number.indices.reversed()) {
            var digit = number[index].digitToInt()
            if (doubleDigit) {
                digit *= 2
                if (digit > 9) digit -= 9
            }
            sum += digit
            doubleDigit = !doubleDigit
        }
        return sum % 10 == 0
    }
}
