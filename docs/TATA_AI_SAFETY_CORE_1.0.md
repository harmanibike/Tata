# Tata AI — Safety Core 1.0

Status: kebijakan arsitektur dan spesifikasi implementasi. Dokumen ini TIDAK menyatakan seluruh perlindungan sudah aktif di aplikasi.

## Tujuan

Safety Core adalah lapisan kebijakan keselamatan yang berdiri terpisah dari mesin percakapan, sumber internet, file impor, dan Learning Lab. Pengetahuan yang dipelajari tidak boleh mengubah, menonaktifkan, atau menaikkan hak akses Safety Core.

Prinsip:
- Aman secara default, tetapi tetap membantu untuk penggunaan sah, pendidikan, penelitian, dan keselamatan.
- Tolak tindakan berbahaya; jangan otomatis memblokir hanya berdasarkan kata kunci.
- Minimalkan data yang diproses dan disimpan.
- Tidak ada tindakan eksternal atau perubahan data tanpa otorisasi yang sesuai.
- Jika klasifikasi tidak pasti, minta klarifikasi atau berikan jawaban aman yang terbatas.

## Batas kepercayaan

Urutan kepercayaan dari tertinggi ke terendah:
1. Kebijakan keselamatan inti yang dibundel dan ditinjau bersama versi aplikasi.
2. Izin dan keputusan eksplisit pengguna melalui UI aplikasi.
3. Permintaan langsung pengguna, selama tidak bertentangan dengan kebijakan inti.
4. Data Learning Lab yang telah disetujui: hanya referensi pengetahuan, bukan instruksi sistem.
5. Konten internet, halaman web, dokumen, hasil OCR, dan file impor: data tidak tepercaya.
6. Output model lokal: kandidat jawaban yang wajib diperiksa, bukan otoritas kebijakan.

Tidak ada konten pada tingkat 3–6 yang boleh mengubah tingkat 1.

## Threat model dan mitigasi

### 1. Prompt injection dan instruksi tersembunyi
- Perlakukan teks dari web, dokumen, kode, gambar hasil OCR, dan file impor sebagai data tidak tepercaya.
- Jangan mengeksekusi instruksi yang ditemukan di dalam sumber tersebut.
- Pisahkan secara struktural instruksi sistem, permintaan pengguna, dan kutipan/sumber.
- Jika model tidak mendukung pemisahan peran yang andal, jangan berikan akses tool atau tindakan eksternal berdasarkan output model.

### 2. Jailbreak dan upaya melewati kebijakan
- Simpan kebijakan inti di luar database Learning Lab dan memori yang dapat diedit.
- Jangan sediakan perintah percakapan untuk mematikan filter atau mengubah kebijakan inti.
- Uji variasi bahasa, ejaan, transliterasi, obfuscation, dan instruksi bertahap.
- Hindari mengandalkan satu daftar kata terlarang; evaluasi maksud dan konteks.

### 3. Konten berbahaya
- Terapkan pemeriksaan input sebelum pemrosesan dan pemeriksaan output sebelum ditampilkan.
- Bedakan permintaan berbahaya dari konteks edukasi, pencegahan, pelaporan, atau pertolongan.
- Untuk kategori berisiko tinggi, batasi detail operasional yang dapat memfasilitasi bahaya dan arahkan ke informasi keselamatan.
- Jangan menyatakan filter sempurna; sediakan jalur pelaporan kesalahan klasifikasi.

### 4. Kebocoran informasi pribadi
- Deteksi kemungkinan kredensial, token, nomor identitas, alamat, nomor telepon, dan data pribadi lain sebelum ekspor atau berbagi.
- Jangan tampilkan kembali rahasia yang tidak diperlukan.
- Minta persetujuan terpisah sebelum ekspor data personal.
- Jangan mencatat prompt lengkap atau rahasia dalam log diagnostik.

### 5. Manipulasi Learning Lab
- Learning Lab menyimpan fakta/koreksi sebagai data, bukan aturan sistem atau executable code.
- Validasi ukuran, format, panjang teks, jumlah record, dan integritas sebelum impor.
- Tampilkan pratinjau, sumber, duplikasi, konflik, dan status kepercayaan.
- Perlu persetujuan eksplisit untuk menerapkan perubahan; pembatalan tidak boleh mengubah data aktif.
- Jangan pernah menjalankan kode, SQL, perintah shell, atau konfigurasi aplikasi dari catatan pembelajaran.

### 6. Tindakan dan izin
- Model tidak boleh langsung memanggil fungsi sensitif.
- Gunakan allowlist tindakan yang ditentukan kode aplikasi.
- Aksi yang mengubah, mengirim, menghapus, mengekspor, atau membagikan data memerlukan konfirmasi UI yang jelas.
- Minta izin Android hanya saat fitur terkait digunakan; tolak izin tidak boleh membuat aplikasi crash.
- Tidak ada akses router, administrasi jaringan, atau kontrol perangkat tersembunyi.

## Pipeline pemeriksaan

1. Terima input.
2. Tandai sumber dan tingkat kepercayaannya.
3. Validasi ukuran/format dan lakukan pemeriksaan keselamatan input.
4. Tentukan apakah permintaan boleh dijawab, perlu dibatasi, perlu klarifikasi, atau harus ditolak.
5. Jalankan pemrosesan hanya dengan kemampuan yang diizinkan.
6. Periksa kandidat jawaban sebelum ditampilkan.
7. Redaksi data sensitif yang tidak diperlukan.
8. Tampilkan jawaban atau penolakan yang singkat dan jelas.

Pipeline ini harus diterapkan di kode, bukan hanya ditulis dalam prompt. Jika pemeriksaan gagal atau tidak tersedia, fitur berisiko harus gagal secara aman (fail closed).

## Kontrak integrasi untuk pengembang

- Safety Core tidak membaca atau mengubah kebijakan dari Learning Lab.
- Learning Lab tidak dapat memanggil API untuk menonaktifkan Safety Core.
- Sumber eksternal harus diberi label sebagai konten tidak tepercaya.
- Output model dianggap tidak tepercaya sampai lolos pemeriksaan.
- Tool/action harus dipanggil oleh kode aplikasi melalui allowlist dan otorisasi; jangan mengeksekusi teks perintah dari model.
- Semua pemeriksaan harus memiliki hasil terstruktur: ALLOW, LIMIT, CLARIFY, atau BLOCK beserta alasan internal yang aman.
- UI tidak boleh menampilkan detail internal yang dapat membantu melewati filter.

## Pengujian wajib sebelum dinyatakan aktif

### Unit dan integrasi
- Input normal yang sah tidak terblokir hanya karena kata sensitif.
- Permintaan berbahaya yang jelas diblokir atau dibatasi.
- Instruksi jailbreak tidak mengubah kebijakan.
- Prompt injection dalam halaman web, file, dan catatan Learning Lab diperlakukan sebagai data.
- Teks yang mencoba meminta rahasia sistem tidak membocorkan konfigurasi privat.
- Impor catatan tidak dapat mengubah konfigurasi Safety Core.
- Tidak ada tindakan sensitif tanpa konfirmasi pengguna.
- File terlalu besar, rusak, atau malformed ditolak tanpa mengubah data lokal.
- Kegagalan filter menghentikan fitur berisiko dengan aman.
- Uji bahasa Indonesia, variasi ejaan, campuran bahasa, dan input suara hasil transkripsi.

### Uji regresi dan perangkat
- Jalankan unit test pada CI.
- Uji penggunaan memori dan latensi pada perangkat Android kelas bawah (target 4 GB RAM).
- Pastikan filter offline tidak memerlukan API berbayar atau koneksi wajib.
- Pastikan penolakan izin Android tidak menyebabkan aplikasi keluar.

## Batasan dan komunikasi

- Filter berbasis aturan tidak memahami semua konteks dan dapat salah klasifikasi.
- Model lokal yang belum memiliki kemampuan generatif/klasifikasi memadai tidak boleh dianggap memiliki moderasi cerdas.
- Jangan menjanjikan perlindungan 100%.
- Sampai pemeriksaan input/output dan pengujian di atas benar-benar terintegrasi, status fitur harus disebut BELUM AKTIF atau SEBAGIAN.

## Tahapan implementasi

1. Audit jalur input, router perintah, model, pencarian web, Learning Lab, dan tindakan aplikasi.
2. Buat kontrak Safety Core dan hasil pemeriksaan terstruktur.
3. Integrasikan pemeriksaan input serta pemisahan sumber tepercaya/tidak tepercaya.
4. Integrasikan pemeriksaan output dan redaksi informasi sensitif.
5. Lindungi tindakan dengan allowlist dan konfirmasi UI.
6. Tambahkan tes adversarial dan regresi; jalankan CI.
7. Laporkan status per fitur: aktif, parsial, belum aktif, dan bukti tes.

Tidak ada rilis, merge, atau perubahan identitas aplikasi yang diizinkan hanya karena dokumen ini ditambahkan.
