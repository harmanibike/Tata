# Tata AI — Distribusi Model Bersama

**Status: rancangan arsitektur; belum ada model neural produksi atau layanan distribusi aktif.**

Dokumen ini menetapkan cara model resmi Tata AI kelak dibagikan ke seluruh pengguna tanpa membundel bobot besar ke APK dan tanpa mencampur data pribadi pengguna.

## Tujuan

- Satu rilis model resmi dapat digunakan banyak instalasi Tata AI.
- Model disimpan sebagai artefak terpisah dari APK dan dapat diperbarui tanpa instal ulang aplikasi.
- Model yang sudah diunduh tetap dapat dipakai offline.
- Pengguna dapat memilih kapan mengunduh, mempertahankan versi lama, atau menghapus file model.
- Rilis baru tidak boleh mengganti model aktif sebelum verifikasi integritas dan kompatibilitas berhasil.

## Apa yang dibagikan

1. **Paket model neural resmi**: bobot hasil pelatihan Tata sendiri, tokenizer yang cocok, konfigurasi arsitektur, dan manifest rilis.
2. **Pengetahuan umum bersama (opsional, paket terpisah)**: hanya materi yang hak penggunaannya jelas, telah diperiksa, dan memang disetujui untuk dibagikan.
3. **Metadata rilis**: versi, checksum, ukuran, kompatibilitas runtime, catatan perubahan, dan hasil evaluasi ringkas.

Yang tidak dibagikan: percakapan pribadi, memori lokal, kontak, identitas, alamat, file pengguna, maupun catatan Learning Lab yang belum mendapat izin khusus. Mengaktifkan pengetahuan lokal bukan persetujuan untuk pelatihan bersama. Persetujuan pelatihan juga bukan otomatis izin untuk menerbitkan teks mentah; kontribusi harus diseleksi dan dibersihkan sebelum masuk korpus bersama.

## Alur kontribusi dan pelatihan

1. Pengguna membuat atau mengoreksi catatan di Learning Lab.
2. Pengguna memilih secara terpisah apakah catatan hanya disimpan lokal, diaktifkan sebagai pengetahuan lokal, atau diizinkan sebagai kandidat pelatihan bersama.
3. Jika izin pelatihan diberikan, aplikasi mengekspor kandidat melalui alur tinjauan yang jelas. Tidak ada unggahan otomatis atau latar belakang.
4. Pipeline memeriksa izin/sumber, privasi, data sensitif, kualitas, duplikasi, konflik jawaban, dan konten berbahaya.
5. Peninjau menyetujui atau menolak kandidat. Kandidat yang gagal tidak masuk dataset.
6. Dataset versi tertentu diaudit; train/validation/test dipisahkan berdasarkan sumber. Persetujuan training harus tersedia untuk setiap contoh pada seluruh split.
7. Model dilatih dan dibandingkan dengan model resmi sebelumnya menggunakan evaluasi tetap dan uji keselamatan.
8. Hanya kandidat yang memenuhi gerbang kualitas diterbitkan. Jika hasil menurun, versi lama tetap menjadi rilis resmi.

Izin dapat dicabut untuk penggunaan mendatang. Jika kontribusi sudah memengaruhi model yang diterbitkan, pencabutan harus memicu penilaian penghapusan sumber dan kemungkinan pelatihan ulang; menghapus file dari perangkat pengirim tidak otomatis menghapus pengaruh yang sudah ada di bobot model.

## Paket rilis

Implementasi aplikasi saat ini memiliki parser descriptor `parseUntrusted`, verifikasi tanda tangan ECDSA (`SharedModelManifestVerifier`), dan penyimpanan paket ONNX/tokenizer berversi (`SharedModelArtifactStore`). Pemasangan menerima stream dari pemanggil, memverifikasi tanda tangan terhadap public key yang diberikan pemanggil, membatasi ukuran, memeriksa hash SHA-256 kedua artefak, memeriksa versi minimum aplikasi dan ruang kosong, lalu mempublikasikan paket dan pointer versi aktif. Kegagalan sebelum aktivasi tidak mengganti pointer model sebelumnya. **Komponen ini belum menjadi alur unduh siap produksi**: belum ada endpoint rilis yang dikonfigurasi, public key produksi yang dipatok di APK, pemeriksaan format/pemuatan model melalui runtime ONNX, maupun integrasi ke percakapan. Karena itu pemanggil tidak boleh mengambil public key dari manifest/server, dan belum boleh mengaktifkan model untuk inferensi hanya karena pemasangan berkas berhasil.

Format paket awal yang disarankan:

- `model.onnx`: bobot model yang diekspor untuk runtime Android yang telah divalidasi.
- `tokenizer.json`: tokenizer persis yang digunakan model.
- `manifest.json`: metadata, checksum SHA-256, versi format, arsitektur, context length, ukuran vocabulary, versi runtime minimum, versi aplikasi minimum, versi dataset dan hash provenance agregat, serta status evaluasi.
- `manifest.sig`: tanda tangan digital atas manifest menggunakan kunci rilis Tata yang disimpan terpisah dari repositori dan perangkat pengguna.

Manifest tidak boleh memuat teks percakapan, data pribadi, atau daftar identitas kontributor. Jangan menganggap checksum saja membuktikan keaslian; aplikasi harus memverifikasi tanda tangan manifest dengan public key yang dipatok di aplikasi, lalu memverifikasi checksum setiap artefak.

Paket harus kompatibel dengan arsitektur model dan tokenizer. Versi yang tidak dikenal, tanda tangan tidak sah, checksum gagal, file terlalu besar, atau kebutuhan runtime tidak cocok harus ditolak.

## Distribusi dan pembaruan

### Tahap awal
Gunakan GitHub Releases sebagai tempat mengunduh artefak publik setelah proses rilis manual disetujui. Jangan mengunggah korpus mentah, dataset pengguna, checkpoint pelatihan yang mengandung data sensitif, atau rahasia penandatanganan ke repository maupun release.

### Tahap skala
Jika ukuran dan jumlah unduhan meningkat, pindahkan artefak ke object storage/CDN. URL unduhan dapat berubah tanpa mengubah format paket atau identitas versi model.

### Perilaku aplikasi
1. Aplikasi membaca metadata versi yang tersedia saat pengguna meminta pemeriksaan pembaruan atau saat pengaturan pembaruan otomatis diaktifkan.
2. Pengunduhan model dilakukan hanya pada kondisi yang diizinkan pengguna (misalnya Wi-Fi saja jika dipilih).
3. Unduh ke nama file sementara, batasi ukuran, periksa ruang kosong, dan dukung pembatalan.
4. Verifikasi tanda tangan manifest, checksum, format, versi tokenizer, dan kompatibilitas runtime.
5. Jalankan pemeriksaan pemuatan singkat sebelum menjadikan paket sebagai kandidat aktif.
6. Simpan versi aktif sebelumnya sampai model baru berhasil dimuat; lakukan pergantian atomik dan sediakan rollback.
7. Jika internet tidak tersedia, gunakan model terakhir yang terverifikasi atau fallback offline yang sudah ada.

Pembaruan model tidak memerlukan uninstall APK, tidak mengubah package ID atau signing key aplikasi, dan tidak boleh menghapus database/pengetahuan lokal pengguna.

## Kanal rilis dan evaluasi

- `experimental`: hanya untuk pengujian terbatas, bukan default pengguna umum.
- `stable`: rilis untuk semua pengguna setelah lolos gerbang evaluasi.
- Setiap rilis memiliki nomor versi yang tidak dapat ditimpa; perbaikan menerbitkan versi baru.
- Catat ukuran model, RAM puncak, waktu muat, kecepatan token, crash, kualitas Bahasa Indonesia, kepatuhan instruksi, halusinasi, privasi, dan keamanan.
- Rilis baru tidak otomatis dipromosikan hanya karena validation loss lebih rendah. Evaluasi manual dan pengujian pada perangkat target tetap wajib.

## Batas perangkat dan kompatibilitas

Perangkat RAM 4 GB harus menjadi target uji utama. Ukuran parameter, quantization, panjang konteks, dan runtime harus dipilih dari hasil benchmark nyata. Jangan mengasumsikan model hasil training desktop otomatis dapat berjalan baik di Android. Paket ONNX yang ada saat ini masih berstatus eksperimental dan belum boleh dianggap siap distribusi ke pengguna.

## Keputusan arsitektur yang dikunci

- APK dan model neural dipisahkan.
- Model resmi bersama bersifat read-only bagi pengguna; pembelajaran pribadi tetap berada di penyimpanan lokal.
- Pengguna tidak pernah otomatis menyumbangkan data.
- Persetujuan simpan, aktivasi pengetahuan, dan pelatihan bersama adalah tiga izin berbeda.
- Tidak ada pelatihan otomatis pada HP pengguna dan tidak ada inferensi AI cloud/API.
- Rilis baru wajib diverifikasi, kompatibel, dievaluasi, dan dapat di-rollback.
- Model bersama dibagikan sebagai hasil kurasi/pelatihan, bukan kumpulan percakapan mentah para pengguna.
