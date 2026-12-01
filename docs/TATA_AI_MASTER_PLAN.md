# TATA AI — Dokumen Acuan Utama Pengembangan

**Versi:** 1.0  
**Status:** Acuan konsep dan keputusan yang telah disepakati  
**Nama produk:** Tata AI  
**Repositori:** `harmanibike/Tata`  
**Cabang tujuan:** `ui/material3-complete-system`

Dokumen ini menjadi acuan utama untuk keputusan arsitektur, fitur, keamanan, dan tahapan pengembangan Tata AI. Implementasi wajib diverifikasi terhadap kode dan pengujian; pencantuman fitur di dokumen ini tidak berarti fitur tersebut sudah selesai dibuat.

---

## 1. Visi dan filosofi

Tata AI dikembangkan sebagai AI pribadi yang dapat dipelajari, dibentuk, dan dikembangkan oleh penggunanya sendiri.

**Slogan konsep:** “Belajar Sendiri, Berbagi Bersama, Berkembang Tanpa Batas.”

Prinsip utama:
- Pengguna memiliki kendali atas pengetahuan dan data pribadinya.
- Tata dapat digunakan secara offline dan tidak bergantung pada layanan AI berbayar atau API pihak ketiga.
- Pengetahuan dapat ditambahkan, ditinjau, diperbarui, diekspor, dan dibagikan dengan persetujuan pengguna.
- Setiap instalasi dapat memiliki pengetahuan, gaya, dan karakter yang berbeda.
- Mesin inti Tata dipisahkan dari kumpulan data pengetahuan.

## 2. Identitas dan batasan teknis

- Nama aplikasi dan identitas produk: **Tata AI** (bukan Asisten O3).
- Platform: Android, implementasi Kotlin.
- Package prototipe saat ini: `com.harmanibike.voiceo3`; jangan mengganti tanpa keputusan terpisah.
- Target perangkat termasuk Android kelas bawah seperti Redmi 14C arm64-v8a.
- Min SDK 26, target SDK 34, compile SDK 34, JDK 17.
- Utamakan ukuran aplikasi kecil, penggunaan RAM rendah, dan dependensi minimal.
- Arsitektur offline-first; koneksi internet hanya digunakan saat tersedia dan memang diperlukan.
- Tidak menggunakan AI API berbayar/pihak ketiga sebagai ketergantungan inti.
- Tidak mewajibkan model GGUF. Jangan menjanjikan kemampuan generatif setara LLM tanpa mesin/model yang benar-benar tersedia.

## 3. Pemisahan arsitektur

Rancang sistem dengan komponen dan tanggung jawab terpisah:

1. **Tata Core Engine** — kode inti untuk memahami masukan, mengelola dialog, menjalankan pencarian/retrieval, memilih respons, dan mengatur alur fitur. Paket pengetahuan tidak boleh mengubah atau mengeksekusi kode inti.
2. **Learning Lab** — sarana pengguna memasukkan, mengoreksi, menguji, meninjau, dan menyetujui pengetahuan baru.
3. **Personal Knowledge Database** — pengetahuan lokal milik pengguna, terpisah dari kode aplikasi dan paket resmi.
4. **Personal Memory & Personality** — preferensi, gaya komunikasi, dan konteks pribadi yang dikendalikan pengguna; terpisah dari pengetahuan umum.
5. **Master Database** — paket pengetahuan resmi dari pengembang.
6. **Community Knowledge Packs** — paket pengetahuan yang dibagikan pengguna/komunitas dengan label kepercayaan yang jelas.

## 4. Ketentuan database instalasi baru

- Database uji dan contoh pengetahuan selama pengembangan hanya untuk developer/testing.
- Data uji tidak boleh ikut tertanam sebagai pengetahuan pengguna pada APK rilis.
- Instalasi baru memiliki **Master Database dasar bawaan APK** yang sama pada setiap build debug yang diuji.
- Database pribadi pengguna dan Learning Lab tetap kosong pada instalasi baru; Master Database disimpan terpisah dan tidak dianggap sebagai data pribadi pengguna.
- Master Database bawaan tersedia offline sejak aplikasi pertama dibuka.
- Pengguna dapat menambahkan pengetahuan pribadi sendiri tanpa mengubah paket Master Database.
- Jangan menganggap database kosong berarti mesin generatif lengkap sudah tersedia; kemampuan inti harus benar-benar diimplementasikan dan diuji.

## 5. Tata AI Master Database

Master Database dasar versi Indonesia ikut dikemas di dalam APK agar setiap instalasi debug memiliki pengetahuan awal tanpa internet. Paket tambahan yang lebih besar/khusus dapat disediakan terpisah untuk diunduh secara opsional.

Kategori yang dikembangkan:
- Pengetahuan umum.
- Materi SD, SMP, dan SMA.
- Matematika dan sains.
- Sejarah dan geografi.
- Teknologi dan komputer.
- Bahasa.
- Pengetahuan kehidupan sehari-hari.

Ketentuan:
- Paket dasar bawaan dikemas sebagai aset JSON di APK, lalu diimpor satu kali ke tabel Master Database terenkripsi saat aplikasi pertama kali dijalankan.
- Penyimpanan Master Database dipisahkan dari tabel pengetahuan pribadi dan Learning Lab; perintah hapus seluruh pengetahuan pribadi tidak boleh menghapus Master Database.
- Seed harus idempoten dan berversi agar pembukaan aplikasi berikutnya tidak menggandakan entri.
- Paket tambahan yang lebih besar dapat tetap terpisah dari APK dan diunduh sesuai pilihan pengguna.
- Setelah terpasang, seluruh paket dapat digunakan offline. Saat ini V1 (104 entri) dan V2 (124 entri tambahan) dikemas sebagai aset APK; V2 memperluas matematika, IPA, IPS/kewargaan, bahasa, bahasa Inggris, informatika/literasi digital, dan kehidupan sehari-hari.
- Memiliki versi, kategori, ukuran, sumber, tanggal pembaruan, dan identitas penerbit.
- Dapat diperbarui, dinonaktifkan, atau dihapus tanpa merusak database pribadi.
- Pengguna dapat memilih kategori/paket yang dibutuhkan, bukan wajib mengunduh semuanya.

### 5.1 Backup dan riwayat versi di GitHub

GitHub menjadi repositori backup resmi untuk Master Database yang dikelola pengembang.

- File sumber Master Database yang dipakai APK harus selalu disimpan di repositori: `app/src/main/assets/master_knowledge_id_v1.json` (V1) dan `app/src/main/assets/master_knowledge_id_v2.json` (V2). V1 dipertahankan sebagai baseline/rollback; V2 menambahkan 124 entri baru.
- Setiap penambahan, koreksi, atau penghapusan pengetahuan harus disertai commit GitHub tersendiri dengan pesan commit yang menjelaskan perubahan.
- Jangan menimpa atau menghapus riwayat versi lama. Riwayat commit Git menjadi jejak perubahan dan jalur pemulihan ke versi sebelumnya.
- Naikkan nomor versi paket ketika isi/struktur paket berubah secara bermakna; sesuaikan metadata versi dan pengujian. Seeder APK harus memuat setiap versi yang didukung dengan marker impor terpisah agar instalasi lama dapat menerima paket baru tanpa mengimpor ulang paket lama.
- Sebelum perubahan diterima, validasi JSON, jumlah entri, pertanyaan duplikat, kolom wajib, dan uji pencarian/retrieval.
- APK Debug hanya boleh dibangun dari commit yang menyertakan file Master Database yang sudah divalidasi.
- Simpan catatan ringkas perubahan: versi, tanggal, jumlah entri, kategori yang berubah, dan ringkasan koreksi.
- Jika perubahan gagal diuji atau kualitasnya buruk, pulihkan file dari commit GitHub terakhir yang diketahui baik; jangan menghapus data pribadi pengguna di perangkat.
- Backup GitHub tidak menggantikan backup database pribadi di perangkat. Jangan pernah mengunggah database pribadi, memori, atau riwayat chat pengguna ke repositori.

## 6. Berbagi pengetahuan antarpengguna

Pengguna dapat memilih pengetahuan tertentu untuk diekspor dan dibagikan ke perangkat Tata AI lain.

Tahapan/opsi transport yang direncanakan:
- Berbagi melalui berkas.
- Bluetooth atau BLE untuk penemuan/perpasangan perangkat.
- Wi-Fi Direct atau jaringan lokal untuk transfer data.
- QR code dan PIN untuk membantu proses pairing/konfirmasi.
- Layanan komunitas online dapat dipertimbangkan kemudian; bukan syarat agar berbagi lokal berfungsi.

Aturan privasi:
- Tidak ada sinkronisasi otomatis atas memori pribadi atau seluruh riwayat percakapan.
- Pengguna memilih data yang akan dibagikan.
- Penerima melihat ringkasan paket dan menyetujui sebelum impor.
- Pengguna dapat membatalkan proses sebelum data diterapkan.

## 7. Keamanan dan kriptografi

Keamanan adalah fondasi, bukan fitur tambahan. Audit implementasi kriptografi yang sudah ada sebelum menambah mekanisme baru; gunakan kembali komponen yang benar-benar aman dan konsisten, jangan menganggapnya sudah benar tanpa pemeriksaan.

Rancangan perlindungan:
- AES-256-GCM dapat digunakan untuk enkripsi dan autentikasi isi transfer.
- QR/PIN atau mekanisme pairing lain untuk mengonfirmasi perangkat/tujuan transfer.
- Tanda tangan digital untuk memverifikasi identitas penerbit paket resmi.
- Validasi integritas, format, skema, versi, ukuran, dan isi paket sebelum impor.
- Pisahkan label paket resmi bertanda tangan dari paket komunitas atau paket yang penerbitnya belum terverifikasi.

Tiga lapisan pemeriksaan:
1. **Kriptografi dan transport:** melindungi kerahasiaan serta mendeteksi perubahan data selama transfer.
2. **Validasi paket:** memeriksa struktur, ukuran, versi, skema, integritas, dan tanda tangan bila tersedia.
3. **Peninjauan konten:** membantu pengguna menilai relevansi dan kelayakan isi sebelum disimpan.

Catatan penting:
- Enkripsi AES-GCM tidak membuktikan bahwa isi pengetahuan benar dan tidak membuktikan identitas penerbit dengan sendirinya.
- Tanda tangan digital membuktikan asal dari kunci penandatangan yang dipercaya, bukan kebenaran fakta di dalam paket.
- Paket komunitas tidak otomatis tepercaya atau benar.

## 8. Paket pengetahuan harus berupa data pasif

Paket pengetahuan tidak boleh:
- Menjalankan kode atau skrip.
- Menjalankan perintah sistem.
- Mengubah pengaturan perangkat atau aplikasi.
- Mengakses file pribadi, memori pribadi, atau riwayat chat.
- Memberi dirinya sendiri izin internet atau izin sistem.
- Mengubah instruksi sistem atau mengambil alih Tata Core Engine.

Konten paket diperlakukan sebagai data untuk dicari dan ditampilkan, bukan instruksi berhak istimewa. Semua impor harus dibatasi oleh parser dan skema yang telah ditentukan.

## 9. Persetujuan dan kendali pengguna

- Minta persetujuan sebelum menyimpan pengetahuan baru yang berasal dari proses belajar/pencarian.
- Tampilkan pratinjau dan sumber sebelum impor paket.
- Minta konfirmasi sebelum menghapus data.
- Sediakan penghapusan per item/kategori dan opsi hapus seluruh pengetahuan yang dipelajari.
- Sediakan ekspor saat diminta pengguna.
- Simpan metadata asal, waktu, versi, dan status verifikasi bila tersedia.
- Pisahkan data pribadi, paket resmi, dan paket komunitas agar pengelolaannya tidak tercampur.

## 10. Perilaku menjawab dan pencarian pengetahuan

Alur yang diharapkan:
1. Pahami pertanyaan pengguna.
2. Cari informasi yang relevan pada pengetahuan lokal yang diizinkan.
3. Bedakan informasi dari database pribadi, paket resmi, dan paket komunitas.
4. Berikan jawaban sesuai bukti yang tersedia dan jelaskan sumber/asal jika relevan.
5. Jika pengetahuan tidak cukup, akui keterbatasan dan tawarkan langkah belajar atau riset.
6. Jangan menyimpan hasil pencarian atau jawaban baru tanpa persetujuan pengguna.

Tata tidak boleh mengarang fakta untuk menutupi kekosongan pengetahuan. Ketidakpastian dan sumber yang belum terverifikasi harus dijelaskan.

## 11. Pembaruan aplikasi dan kompatibilitas data

- Kode inti dan paket/database pengetahuan memiliki siklus pembaruan terpisah.
- Pembaruan APK tidak boleh menghapus data pribadi pengguna.
- Perubahan skema database harus menggunakan migrasi yang teruji.
- Paket pengetahuan memiliki versi dan aturan kompatibilitas.
- Kegagalan pembaruan atau impor tidak boleh membuat database pengguna rusak; siapkan validasi dan strategi pemulihan/backup.

## 12. Tahapan pengembangan

1. **Audit fondasi:** audit struktur proyek, penyimpanan lokal, Learning Lab, dan implementasi kriptografi yang sudah ada.
2. **Pemisahan data:** pastikan data uji tidak masuk APK rilis; pisahkan core, database pribadi, master pack, dan community pack.
3. **Learning Lab:** bangun alur input, pratinjau, persetujuan, koreksi, dan penghapusan.
4. **Format paket:** tetapkan format paket pengetahuan berversi, skema, validasi, metadata, dan batas ukuran.
5. **Impor/ekspor lokal:** implementasikan berbagi berkas yang aman dan dapat diuji.
6. **Master Database:** perluas paket bawaan Indonesia (sekolah dan sehari-hari), uji retrieval, ukuran APK, waktu seed, dan migrasi; setiap perubahan Master Database harus di-backup melalui commit GitHub dan divalidasi sebelum APK Debug dibuat.
7. **Berbagi ant perangkat:** tambahkan pairing dan transfer lokal melalui metode yang didukung perangkat.
8. **Keamanan dan rilis:** uji privasi, integritas, migrasi, performa perangkat rendah, dan pemulihan data.

Urutan dapat disesuaikan berdasarkan hasil audit, tetapi keamanan, pemisahan data, dan perlindungan data pengguna tidak boleh dilewati.

## 13. Kriteria keberhasilan

- Instalasi baru berisi Master Database resmi/bawaan yang telah dikurasi, bukan data uji developer; database pribadi dan Learning Lab tetap kosong.
- Setiap versi Master Database yang digunakan APK memiliki sumber di GitHub dan riwayat commit yang dapat dipulihkan. V1 tetap tersedia sebagai baseline, sedangkan V2 menambah 124 materi.
- Pengguna dapat menggunakan Learning Lab untuk menambahkan dan mengelola pengetahuan.
- Pengetahuan pribadi tetap lokal kecuali pengguna secara eksplisit mengekspornya.
- Paket resmi dapat dipasang dan digunakan offline.
- Paket dapat diperiksa sebelum diimpor dan tidak dapat mengeksekusi kode.
- Pengguna dapat memilih data untuk dibagikan; memori/riwayat pribadi tidak ikut otomatis.
- Pembaruan aplikasi mempertahankan data pengguna.
- Aplikasi tetap ringan dan stabil pada perangkat Android dengan sumber daya terbatas.
- Kemampuan yang dinyatakan dalam UI sesuai dengan implementasi nyata dan hasil pengujian.

## 14. Aturan kerja pengembangan

- Dokumen ini menjadi acuan keputusan; perubahan besar harus dicatat dan disepakati.
- Audit kode sebelum mengubah arsitektur atau menimpa implementasi yang sudah ada.
- Jangan menghapus fitur/penyimpanan yang sudah berfungsi tanpa alasan dan persetujuan.
- Setiap perubahan harus diuji; laporkan hasil build/CI berdasarkan status nyata.
- Jangan menyatakan fitur selesai hanya karena rancangan atau placeholder sudah dibuat.
- Jangan menggabungkan Pull Request tanpa persetujuan eksplisit pengguna.

---

**Catatan status:** Dokumen ini mencatat kesepakatan arah produk dan rancangan. Dokumen ini bukan klaim bahwa seluruh fitur telah diimplementasikan. Status tiap fitur harus ditentukan melalui audit kode dan pengujian.


### Referensi kurasi topik Master Database V2
Topik pembelajaran V2 diselaraskan secara umum dengan cakupan mata pelajaran dan jenjang pada sumber resmi Kemendikdasmen. Isi jawaban disusun ulang secara ringkas oleh Tata AI, bukan salinan materi sumber.

- [Sumber Belajar jenjang SD](https://pusatinformasi.rumahpendidikan.kemendikdasmen.go.id/hc/id/articles/52341557298201-Materi-Sumber-Belajar-Jenjang-Sekolah-Dasar-SD)
- [Sumber Belajar jenjang SMP](https://pusatinformasi.rumahpendidikan.kemendikdasmen.go.id/hc/id/articles/52341574551193-Materi-Sumber-Belajar-Jenjang-Sekolah-Menengah-Pertama-SMP)
- [Sumber Belajar jenjang SMA/SMK](https://pusatinformasi.rumahpendidikan.kemendikdasmen.go.id/hc/id/articles/52341578607385-Materi-Sumber-Belajar-Jenjang-SMA-dan-SMK-Materi-Umum)
- [Panduan mata pelajaran Kurikulum Nasional](https://kurikulum.kemendikdasmen.go.id/panduan-mapel)

