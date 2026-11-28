# Tata AI Release Signing

Panduan ini menjaga agar setiap APK Release memakai **keystore yang sama**. Kehilangan keystore atau menggantinya akan membuat APK tidak dapat memperbarui instalasi Release yang ditandatangani dengan kunci lama.

## Siapkan keystore satu kali

1. Pastikan akun GitHub yang akan menjalankan workflow memiliki akses ke repositori.
2. Di GitHub, buka **Settings → Secrets and variables → Actions → New repository secret**.
3. Buat dua secret dengan kata sandi kuat yang disimpan di pengelola kata sandi:
   - `TATA_STORE_PASSWORD`
   - `TATA_KEY_PASSWORD`
4. Buka **Actions → Generate Tata AI Release Keystore** (workflow `.github/workflows/generate-keystore.yml`) dan jalankan **Run workflow** satu kali.
5. Unduh artifact `tata-release-keystore` segera setelah workflow selesai. Artifact hanya disimpan selama satu hari.
6. Di dalam artifact, ambil isi file `tata-release.jks.base64` dan simpan seluruh teks satu baris itu sebagai repository secret `TATA_KEYSTORE_BASE64`.
7. Buat secret `TATA_KEY_ALIAS` dengan nilai alias yang dipakai saat pembuatan. Jika tidak mengatur `TATA_KEY_ALIAS` ketika membuat keystore, alias default adalah `tata-release`.
8. Pastikan keempat secret berikut tersedia:
   - `TATA_KEYSTORE_BASE64`
   - `TATA_STORE_PASSWORD`
   - `TATA_KEY_ALIAS`
   - `TATA_KEY_PASSWORD`

## Buat APK Release

Setelah empat secret tersedia, buka **Actions → Build Tata AI APK (Manual Release) → Run workflow**. Workflow memeriksa bahwa secret tersedia, mendekode keystore, memvalidasi alias dan kata sandi, lalu membangun APK Release bertanda tangan. Jika secret hilang atau tidak cocok, workflow akan gagal dengan jelas dan tidak melaporkan build Release palsu sebagai sukses.

## Aturan keamanan penting

- Jalankan generator keystore hanya untuk pembuatan kunci pertama. Jangan jalankan lagi untuk pembaruan aplikasi.
- Workflow `generate_release_keystore.yml` adalah jalur generator alternatif yang mengemas kredensial acak ke artifact. Jangan gunakan kedua generator untuk aplikasi yang sama; gunakan jalur `generate-keystore.yml` di atas agar kata sandi dikelola melalui GitHub Secrets.
- Simpan salinan file `.jks` dan kata sandinya di tempat aman yang terenkripsi dan terpisah dari repositori.
- Jangan pernah menaruh file keystore, kata sandi, atau isi base64 di commit, issue, komentar, log, atau pesan publik.
- Batasi akses repositori dan artifact hanya kepada orang yang dipercaya. Hapus artifact keystore setelah salinan aman dan empat secrets sudah diverifikasi.
- Jangan mengganti keystore untuk rilis berikutnya. Pertahankan `applicationId` dan naikkan `versionCode` pada setiap rilis.
- Jika keystore hilang, jangan membuat kunci baru lalu menganggapnya sebagai pembaruan yang kompatibel. Pemulihan update membutuhkan kunci penandatanganan lama.
