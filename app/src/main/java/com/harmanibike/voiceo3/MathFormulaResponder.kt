package com.harmanibike.voiceo3

/** Jawaban rumus geometri dasar yang deterministik dan dapat dirender offline. */
internal object MathFormulaResponder {
    fun answer(raw: String): String? {
        val q = raw.lowercase()
        if (!listOf("rumus", "formula", "luas", "keliling", "volume").any { q.contains(it) }) return null

        return when {
            listOf("lingkaran", "circle").any { q.contains(it) } ->
                """**Rumus lingkaran**

Luas:
\[L = \pi r^2\]

Keliling:
\[K = 2\pi r = \pi d\]

Keterangan:
- \(r\) = jari-jari
- \(d\) = diameter (\(d = 2r\))
- \(\pi\) ≈ 3,14 atau \(\frac{22}{7}\)

Contoh: jika jari-jari 7 cm, luasnya \(\frac{22}{7}\times 7^2 = 154\text{ cm}^2\) dan kelilingnya \(2\times\frac{22}{7}\times 7 = 44\text{ cm}\)."""
            listOf("persegi panjang", "rectangle").any { q.contains(it) } ->
                """**Rumus persegi panjang**

Luas: \(L = p \times l\)

Keliling: \(K = 2(p + l)\)

Keterangan: \(p\) = panjang, \(l\) = lebar."""
            listOf("persegi", "bujur sangkar", "square").any { q.contains(it) } ->
                """**Rumus persegi**

Luas: \(L = s^2\)

Keliling: \(K = 4s\)

Keterangan: \(s\) = panjang sisi."""
            listOf("segitiga", "triangle").any { q.contains(it) } ->
                """**Rumus segitiga**

Luas: \(L = \frac{1}{2} \times a \times t\)

Keliling: \(K = a + b + c\)

Keterangan: \(a,b,c\) = sisi-sisi segitiga, \(t\) = tinggi."""
            listOf("jajar genjang", "jajargenjang", "parallelogram").any { q.contains(it) } ->
                """**Rumus jajar genjang**

Luas: \(L = a \times t\)

Keliling: \(K = 2(a + b)\)

Keterangan: \(a,b\) = panjang sisi, \(t\) = tinggi."""
            listOf("trapesium", "trapezoid").any { q.contains(it) } ->
                """**Rumus trapesium**

Luas: \(L = \frac{1}{2}(a+b)\times t\)

Keliling: \(K = a+b+c+d\)

Keterangan: \(a,b,c,d\) = sisi-sisi, \(t\) = tinggi."""
            listOf("belah ketupat", "rhombus").any { q.contains(it) } ->
                """**Rumus belah ketupat**

Luas: \(L = \frac{1}{2} d_1 d_2\)

Keliling: \(K = 4s\)

Keterangan: \(d_1,d_2\) = diagonal, \(s\) = sisi."""
            listOf("kubus", "cube").any { q.contains(it) } ->
                """**Rumus kubus**

Volume: \(V = s^3\)

Luas permukaan: \(L = 6s^2\)

Keterangan: \(s\) = panjang rusuk."""
            listOf("balok", "cuboid").any { q.contains(it) } ->
                """**Rumus balok**

Volume: \(V = p \times l \times t\)

Luas permukaan: \(L = 2(pl + pt + lt)\)

Keterangan: \(p\) = panjang, \(l\) = lebar, \(t\) = tinggi."""
            listOf("tabung", "silinder", "cylinder").any { q.contains(it) } ->
                """**Rumus tabung**

Volume: \(V = \pi r^2 t\)

Luas permukaan: \(L = 2\pi r(r+t)\)

Keterangan: \(r\) = jari-jari, \(t\) = tinggi."""
            listOf("bola", "sphere").any { q.contains(it) } ->
                """**Rumus bola**

Volume: \(V = \frac{4}{3}\pi r^3\)

Luas permukaan: \(L = 4\pi r^2\)

Keterangan: \(r\) = jari-jari."""
            listOf("kerucut", "cone").any { q.contains(it) } ->
                """**Rumus kerucut**

Volume: \(V = \frac{1}{3}\pi r^2 t\)

Luas permukaan: \(L = \pi r(r+s)\)

Keterangan: \(r\) = jari-jari, \(t\) = tinggi, \(s\) = garis pelukis."""
            else -> null
        }
    }
}
