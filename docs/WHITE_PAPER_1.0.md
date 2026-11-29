# TATA AI — WHITE PAPER 1.0
## Konsep, Prinsip, Arsitektur, dan Arah Pengembangan

**Produk:** Tata AI  
**Dokumen:** White Paper 1.0  
**Status:** Dokumen konsep dan prinsip pengembangan  
**Repositori:** `harmanibike/Tata`  
**Platform utama:** Android native (Kotlin)

> Dokumen ini menjelaskan arah dan prinsip Tata AI. Status fitur harus selalu dibaca bersama kode, pengujian, dan catatan rilis pada branch yang bersangkutan. Penyebutan suatu fitur dalam dokumen ini tidak otomatis berarti fitur tersebut telah lulus pengujian pada perangkat nyata.

---

## 1. Ringkasan eksekutif

Tata AI adalah proyek asisten digital Android yang dikembangkan dengan penekanan pada pemrosesan lokal, efisiensi perangkat, kendali pengguna atas data, dan transparansi kemampuan.

Tata dirancang agar fungsi lokal yang tersedia tetap dapat digunakan tanpa internet. Jika koneksi tersedia, aplikasi dapat memakai fitur online yang memang telah diimplementasikan, misalnya pengambilan berita dari sumber RSS. Koneksi internet tidak berarti seluruh percakapan atau data pribadi harus dikirim ke server.

Prinsip penting Tata adalah memisahkan **kemampuan** dari **pengetahuan**:

- Kemampuan ditentukan oleh kode aplikasi dan komponen mesin yang dijalankan.
- Pengetahuan faktual yang dikelola pengguna disimpan terpisah dan dapat diperbarui tanpa mengubah kode aplikasi.
- Informasi baru tidak boleh menjadi pengetahuan permanen tanpa tindakan persetujuan pengguna.

Tata dikembangkan secara bertahap. Tata tidak boleh mengklaim kemampuan, keamanan, atau kualitas yang belum dibuktikan melalui implementasi dan pengujian.

## 2. Latar belakang

Asisten digital yang bergantung sepenuhnya pada layanan cloud dapat menghadapi kendala konektivitas, biaya, privasi, dan ketergantungan pada penyedia eksternal. Perangkat dengan sumber daya terbatas juga membutuhkan desain yang hemat memori dan komputasi.

Tata mengeksplorasi pendekatan yang mengutamakan perangkat pengguna: fungsi dasar dijalankan secara lokal, data pengetahuan disimpan di perangkat, dan fitur online digunakan secara terbatas sesuai kebutuhan serta persetujuan pengguna.

## 3. Visi dan misi

### Visi

Membangun asisten kecerdasan buatan yang ringan, dapat berkembang, transparan, dan memberi pengguna kendali yang kuat atas data mereka.

### Misi

1. Mengembangkan asisten Android yang tetap berguna untuk fungsi lokal saat offline.
2. Menggunakan internet hanya untuk kemampuan online yang tersedia dan relevan.
3. Memisahkan kode kemampuan dari basis pengetahuan.
4. Meminta persetujuan sebelum menyimpan atau menghapus data pembelajaran.
5. Mengembangkan interaksi teks dan suara secara bertahap.
6. Menjaga kompatibilitas dan efisiensi pada perangkat Android dengan spesifikasi terbatas.
7. Menguji setiap klaim kemampuan sebelum dinyatakan siap.

## 4. Prinsip desain

### 4.1 Offline-first dan mode otomatis

Tata memiliki arah operasi berikut:

- **Offline:** menjalankan fungsi lokal yang tersedia.
- **Online:** menggunakan fitur online yang sudah didukung aplikasi.
- **Otomatis:** memilih jalur yang sesuai dengan ketersediaan jaringan dan dukungan fitur.

Jika suatu fungsi memerlukan internet sementara jaringan tidak tersedia, Tata harus menjelaskan keterbatasan tersebut, bukan berpura-pura berhasil.

### 4.2 Privasi dan kendali pengguna

Data pengguna harus diperlakukan sebagai milik pengguna. Penyimpanan, kontribusi, ekspor, impor, dan penghapusan perlu memiliki tujuan serta alur yang jelas.

Persetujuan untuk menyimpan riwayat percakapan, menyimpan pengetahuan, berbagi data, dan menggunakan data untuk eksperimen pelatihan merupakan hal yang berbeda dan tidak boleh digabung menjadi satu izin umum.

### 4.3 Transparansi

Tata harus membedakan fakta yang diketahui, hasil pencarian, perkiraan, dan hal yang belum diketahui. Tata tidak boleh mengarang sumber, menyatakan pencarian berhasil jika tidak dilakukan, atau menyamakan pencocokan berbasis aturan dengan pemahaman model neural.

### 4.4 Efisiensi

Fitur dan dependensi harus dipilih dengan mempertimbangkan RAM, CPU, penyimpanan, suhu, baterai, serta kompatibilitas Android. Model lokal besar bersifat opsional dan harus diuji pada perangkat sasaran.

## 5. Arsitektur konseptual

Arsitektur Tata dibagi menjadi beberapa lapisan yang saling berhubungan.

### 5.1 Aplikasi dan mesin inti

Aplikasi Android native berbasis Kotlin menjadi tempat interaksi pengguna, pengelolaan izin, pengaturan, dan penghubung ke kemampuan lokal maupun online.

Mesin percakapan berbasis kode menangani jalur yang memang telah diprogram, seperti perintah, identitas, percakapan ringan, kalkulasi, serta pencarian pengetahuan lokal. Mesin berbasis aturan ini tidak boleh disebut sebagai model neural generatif.

### 5.2 Pengetahuan lokal

Pengetahuan pengguna disimpan terpisah dari kode kemampuan. Pengguna dapat mengelola materi pengetahuan melalui alur aplikasi. Catatan pembelajaran yang belum ditinjau atau belum disetujui tidak boleh diperlakukan sebagai fakta aktif.

### 5.3 Model generatif lokal (opsional)

Repositori memiliki integrasi awal bridge Kotlin/JNI ke llama.cpp untuk menjalankan model GGUF yang kompatibel pada perangkat Android arm64-v8a. Model tidak dibundel ke APK dan harus dikelola serta diaktifkan oleh pengguna.

Jalur GGUF ini merupakan opsi terpisah. Tata juga mengembangkan jalur generator berbasis Kotlin yang tidak memerlukan GGUF, API AI, atau jaringan. Generator berbasis kode tersebut bukan neural network dan tidak otomatis mengetahui fakta dunia.

Keberadaan bridge atau keberhasilan kompilasi tidak membuktikan bahwa inferensi telah stabil pada semua perangkat. Kualitas jawaban, konsumsi RAM, suhu, baterai, dan stabilitas harus diuji pada perangkat fisik.

### 5.4 Fitur online

Fitur online yang tercatat dalam proyek mencakup pengambilan berita dari sumber RSS yang dikelola aplikasi. Pencarian web untuk pertanyaan terbuka harus mengikuti alur eksplisit yang diterapkan aplikasi; hasil pencarian tidak otomatis menjadi pengetahuan permanen.

### 5.5 Interaksi suara

Tata menggunakan layanan speech recognition dan text-to-speech Android yang tersedia pada perangkat. Ketersediaan bahasa, paket offline, pilihan suara, dan kualitas hasil dapat berbeda antarperangkat. Tata tidak boleh menjanjikan suara tertentu jika layanan perangkat tidak menyediakannya.

## 6. Pemisahan kemampuan, pengetahuan, dan memori

Pemisahan berikut merupakan prinsip arsitektur utama:

| Bagian | Fungsi | Cara perubahan |
|---|---|---|
| Kemampuan | Menentukan tindakan yang dapat dilakukan Tata | Perubahan kode dan build aplikasi |
| Pengetahuan | Menyimpan fakta, definisi, panduan, dan koreksi | Dikelola melalui aplikasi dengan persetujuan |
| Konteks sementara | Menjaga kesinambungan sesi | Berada sementara di memori aplikasi |
| Riwayat percakapan | Catatan percakapan jika pengguna mengizinkan | Dikelola melalui pengaturan privasi |

Mengubah deskripsi atau katalog kemampuan tidak dengan sendirinya menciptakan kemampuan baru. Menambahkan kemampuan yang benar-benar baru memerlukan implementasi kode, pengujian, dan build.

## 7. Tata AI Lab dan tata kelola pembelajaran

Tata AI Lab merupakan konsep ruang untuk meninjau koreksi dan materi baru sebelum diterapkan.

Alur yang diharapkan:

1. Materi atau koreksi diterima.
2. Tata menampilkan isi dan sumber yang tersedia.
3. Pengguna meninjau serta mengedit bila perlu.
4. Pengguna menyetujui penerapan.
5. Materi yang disetujui dapat dimasukkan ke pengetahuan aktif.

Catatan yang masih menunggu tinjauan atau ditolak tidak boleh digunakan sebagai fakta aktif. Pengeditan materi harus membatalkan persetujuan sebelumnya sehingga materi perlu ditinjau ulang.

Data percakapan pribadi, memori pengguna, dan catatan pembelajaran tidak boleh otomatis dijadikan dataset pelatihan model.

## 8. Keamanan dan privasi

Keamanan harus dibuktikan melalui desain, implementasi, dan pengujian. Prinsip yang menjadi acuan:

- Penyimpanan lokal dilindungi dengan mekanisme keamanan Android yang sesuai.
- Kunci dan rahasia tidak ditanam sebagai teks biasa di repositori.
- Akses jaringan dibatasi pada fitur yang memerlukannya.
- Pengguna diberi kendali atas riwayat, pengetahuan, dan cadangan.
- Impor data divalidasi sebelum diterapkan.
- Penghapusan data memerlukan konfirmasi yang sesuai.
- Kegagalan membuka database atau memulihkan cadangan tidak boleh menyebabkan data lama diam-diam ditimpa.

Penyaringan konten sensitif perlu mempertimbangkan konteks dan tingkat risiko. Penyaringan bukan jaminan bahwa sistem dapat mengenali seluruh risiko; Tata harus mengakui ketidakpastian dan tidak memberi instruksi berbahaya.

## 9. Perangkat dan teknologi sasaran

Konfigurasi teknis awal yang tercatat pada proyek:

- Platform: Android native.
- Bahasa utama: Kotlin.
- Minimum Android: API 26.
- Compile SDK dan target SDK: API 34.
- JDK: 17.
- Arsitektur uji utama: arm64-v8a.
- Salah satu perangkat sasaran pengujian: Redmi 14C dengan RAM 4 GB.

Angka tersebut merupakan sasaran konfigurasi proyek, bukan jaminan bahwa seluruh fitur berjalan lancar pada semua perangkat. Pengujian nyata tetap diperlukan.

## 10. Arah pengembangan neural network milik Tata

Proyek memiliki roadmap eksperimen untuk membangun model neural network sendiri, termasuk tata kelola korpus, pemeriksaan privasi dan lisensi, tokenizer, pembagian data train/validation/test, spesifikasi Transformer kecil, training, serta evaluasi.

Tahapan tersebut harus dijalankan dengan data yang sah, berizin, dan telah ditinjau. Dataset uji tidak boleh bocor ke proses training. Metrik seperti loss dan perplexity tidak cukup untuk membuktikan bahwa model benar, aman, atau berguna sebagai asisten.

Roadmap dan alat eksperimen yang tersedia bukan bukti bahwa model neural network Tata telah selesai dilatih atau siap digunakan. Status model harus diperbarui hanya berdasarkan hasil eksperimen yang dapat direproduksi.

## 11. Keterbatasan yang harus dinyatakan

1. Mesin percakapan berbasis aturan memiliki cakupan yang terbatas.
2. Generator berbasis Kotlin bukan model neural network dan tidak memiliki pengetahuan dunia secara otomatis.
3. Model GGUF memerlukan file model yang kompatibel dan sumber daya perangkat yang memadai.
4. Pencarian serta berita online memerlukan koneksi dan sumber yang dapat diakses.
5. Pengenalan dan keluaran suara bergantung pada layanan Android yang terpasang.
6. Build CI membuktikan proses build dan tes yang dijalankan, bukan seluruh perilaku pada perangkat fisik.
7. Sistem pembelajaran tidak boleh diklaim melatih bobot model jika yang dilakukan hanya menyimpan pengetahuan atau koreksi.

## 12. Peta jalan

### Tahap A — Fondasi aplikasi
Menjaga identitas, struktur Android, percakapan lokal, pengetahuan lokal, dan kompatibilitas pembaruan.

### Tahap B — Keamanan dan kendali data
Menguji perlindungan database, persetujuan penyimpanan, penghapusan, impor, ekspor, serta pemulihan cadangan.

### Tahap C — Kualitas percakapan
Meningkatkan pemahaman maksud, konteks sesi, kejelasan jawaban, dan penanganan pertanyaan yang belum diketahui.

### Tahap D — Online dan suara
Meningkatkan keandalan fitur online, sumber informasi, speech recognition, text-to-speech, dan fallback offline.

### Tahap E — Riset model mandiri
Menjalankan eksperimen korpus berizin, tokenizer, Transformer kecil, training, evaluasi, dan uji perangkat secara terukur.

Setiap tahap harus memiliki kriteria penerimaan dan hasil pengujian sebelum dinyatakan selesai.

## 13. Standar perubahan proyek

Setiap perubahan Tata AI harus mengikuti aturan berikut:

1. Jangan menghapus atau menimpa data pengguna secara diam-diam.
2. Jangan mengubah identitas aplikasi tanpa keputusan yang disetujui.
3. Jangan menambahkan dependensi berat tanpa alasan teknis.
4. Jangan mengklaim fitur selesai sebelum implementasi dan pengujiannya diperiksa.
5. Pertahankan kompatibilitas pembaruan dan identitas aplikasi.
6. Dokumentasikan perubahan arsitektur, keamanan, dan batasan.
7. Pisahkan perubahan dokumentasi dari perubahan kode jika tidak diperlukan.
8. Jangan menggabungkan pull request atau merilis aplikasi tanpa persetujuan pemilik proyek.

## 14. Penutup

Tata AI dibangun sebagai proyek jangka panjang yang mengutamakan privasi, kendali pengguna, efisiensi, dan pengembangan yang bertanggung jawab.

Keberhasilan Tata tidak hanya diukur dari jumlah fitur, tetapi dari keandalan, keamanan, kejelasan batas kemampuan, dan kemampuan berkembang tanpa mengorbankan data pengguna.

**Tata AI adalah asisten kecerdasan buatan yang dirancang untuk membantu melalui kemampuan yang benar-benar tersedia, pengetahuan yang dapat dikelola pengguna, dan pengembangan bertahap yang dapat diuji.**

---

**Akhir dokumen — Tata AI White Paper 1.0**

Dokumen ini merupakan pernyataan konsep dan prinsip. Dokumen ini bukan sertifikasi keamanan, laporan audit independen, atau bukti bahwa seluruh roadmap telah selesai.
