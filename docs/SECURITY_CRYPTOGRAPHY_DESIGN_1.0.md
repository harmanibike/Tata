# Tata AI — Rancangan Kriptografi Berbagi Data 1.0

Status: disetujui sebagai arah arsitektur; implementasi bertahap, belum aktif di aplikasi.

## Tujuan

Melindungi kerahasiaan, integritas, dan asal-usul file yang dibagikan antarperangkat Tata AI tanpa server wajib, akun cloud, atau API berbayar. Penerima tetap harus meninjau dan menyetujui isi sebelum impor.

## Standar format dan algoritma

### Enkripsi isi
- AES-256-GCM dengan nonce acak 96-bit dan tag autentikasi 128-bit.
- Setiap file menggunakan kunci data acak yang berbeda.
- Metadata format dan versi dimasukkan sebagai Additional Authenticated Data (AAD).
- Tolak file dengan ukuran, versi, algoritma, nonce, atau metadata di luar batas.

### Mode kata sandi
- Pertahankan kompatibilitas format backup `tata-knowledge-backup` versi 1.
- PBKDF2-HMAC-SHA256 210.000 iterasi, salt acak 16-byte, menghasilkan kunci AES-256.
- Kata sandi tidak disimpan oleh aplikasi. Pengguna harus menyimpannya sendiri.
- Versi format baru boleh memperkenalkan Argon2id setelah pustaka dan dampak ukuran/performa diuji pada perangkat Android kelas bawah.

### Mode kunci perangkat
- Gunakan ECDH pada kurva NIST P-256 untuk menyepakati kunci sesi antarperangkat.
- Turunkan kunci AES-256 dengan HKDF-HMAC-SHA256.
- Gunakan ECDSA P-256 dengan SHA-256 untuk tanda tangan digital.
- Kunci privat identitas tidak pernah diekspor dalam bentuk terbuka; simpan dalam penyimpanan privat aplikasi dengan perlindungan kunci pembungkus Android Keystore.
- Kunci publik dapat dibagikan melalui QR, file kontak, atau salin-tempel.
- P-256 dipilih untuk kompatibilitas Android minimum API 26 dan menghindari dependensi kriptografi native/berat. X25519/Ed25519 dapat dievaluasi kembali bila dukungan runtime teruji merata atau pustaka terpelihara layak ditambahkan.

## Kepercayaan identitas

Tanda tangan digital membuktikan bahwa file ditandatangani oleh pemegang kunci privat yang cocok dengan kunci publik tertentu. Tanda tangan saja tidak membuktikan nama atau identitas orang.

- Tampilkan fingerprint SHA-256 kunci publik pengirim.
- Untuk kontak baru, penerima harus memverifikasi fingerprint melalui kanal terpisah atau menandai kunci sebagai belum dipercaya.
- Simpan daftar kunci tepercaya hanya setelah persetujuan pengguna.
- Perubahan kunci harus menampilkan peringatan; jangan mengganti kunci tepercaya secara diam-diam.
- Jika tanda tangan gagal, batalkan impor.

## Alur berbagi

1. Pengirim memilih hanya catatan pengetahuan yang ingin dibagikan.
2. Tata menghapus metadata pribadi yang tidak diperlukan dan menampilkan pratinjau ekspor.
3. Pengirim memilih mode kata sandi atau mode kunci publik penerima.
4. Tata membuat file terenkripsi; file tidak dikirim otomatis.
5. Penerima membuka file, memverifikasi format, ukuran, integritas, tanda tangan, dan fingerprint pengirim.
6. Tata menampilkan ringkasan jumlah catatan, konflik, dan sumber data.
7. Semua catatan baru masuk ke Learning Lab dengan status **Perlu ditinjau**.
8. Hanya setelah persetujuan eksplisit, catatan dapat digabungkan. Pengetahuan aktif dan data lokal yang sudah ada tidak ditimpa otomatis.

## Batas data

Secara default, file berbagi hanya berisi catatan pengetahuan Learning Lab yang dipilih. Riwayat percakapan, identitas pengguna, kredensial, database, pengaturan privat, dan memori personal tidak disertakan. Ekspor data pribadi harus menjadi tindakan terpisah dengan peringatan yang jelas.

## Penanganan kesalahan

- Salah kata sandi, autentikasi GCM gagal, tanda tangan tidak valid, fingerprint tidak cocok, format tak dikenal, atau file rusak: batalkan impor dan jangan mengubah data lokal.
- Jangan pernah menurunkan keamanan secara diam-diam.
- Jangan menghapus backup lama saat migrasi format.
- Kunci privat yang hilang tidak dapat dipulihkan dari kunci publik; pengguna perlu membuat identitas perangkat baru dan membagikan kunci publik baru.
- Sediakan ekspor/backup identitas yang terenkripsi dan dapat dipulihkan hanya melalui tindakan eksplisit pengguna; jangan mengekspor kunci privat terbuka.

## Tahapan implementasi dan pengujian

1. Pertahankan backup kata sandi AES-GCM v1 dan uji kompatibilitas file lama.
2. Buat penyimpanan identitas perangkat dan ekspor kunci publik/fingerprint.
3. Implementasikan ECDH + HKDF + AES-GCM untuk mode kunci publik.
4. Implementasikan tanda tangan ECDSA dan daftar kunci pengirim tepercaya.
5. Hubungkan dengan UI ekspor/impor Learning Lab dan persetujuan penerima.
6. Uji dua perangkat, kunci salah, file dimodifikasi, tanda tangan salah, fingerprint berubah, duplikasi, konflik, pembatalan, dan pemulihan setelah pembaruan aplikasi.

Tidak ada tahap yang boleh mengirim data ke server secara otomatis. Tidak ada perubahan pada database/pengetahuan aktif saat proses impor dibatalkan.
