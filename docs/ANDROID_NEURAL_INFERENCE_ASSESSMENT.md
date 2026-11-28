# Penilaian jalur inferensi neural network Tata di Android

**Status: ekspor ONNX eksperimental, tokenizer Kotlin, dan modul PoC ONNX Runtime Android terisolasi sudah tersedia. Android unit tests lulus pada CI; tes instrumentasi emulator dan pengujian perangkat fisik belum terverifikasi. Belum ada integrasi ke aplikasi utama.**

## Temuan dari kode saat ini

| Area | Kondisi yang terverifikasi |
|---|---|
| Android utama | `minSdk 26`, `targetSdk 34`, Java/Kotlin JVM 17 |
| ABI native aplikasi utama | Hanya `arm64-v8a` yang dikonfigurasi |
| Native build | CMake 3.22.1; C++17 |
| Runtime native aplikasi utama | `llama.cpp` pada commit yang dipatok di CMake |
| Format model jalur llama.cpp | GGUF |
| Model Tata dari training | Checkpoint PyTorch `.pt` dan tokenizer Character-BPE JSON |
| Ekspor bobot Tata | Eksperimental melalui `tools/model/export_transformer_onnx.py`; diuji pada fixture sintetis |
| Tokenizer Kotlin Character-BPE | Parser JSON tersedia; unit test parity dengan fixture sintetis Python tersedia |
| Modul ONNX Android | PoC aplikasi mandiri `:onnx-poc`, dependency ONNX Runtime Android 1.32.0 |
| Tes ONNX Android | Unit tests lulus; instrumentasi emulator masih menunggu hasil akhir |
| Integrasi aplikasi utama | Belum dilakukan dan tidak boleh diasumsikan selesai |

### Kesimpulan penting

Runtime `llama.cpp` yang sudah ada adalah jalur kompatibilitas GGUF. Ia **tidak otomatis dapat memuat checkpoint PyTorch Tata**. Mengubah ekstensi `.pt` menjadi `.gguf` juga tidak mengubah format atau arsitektur bobot.

Modul `:onnx-poc` merupakan eksperimen terisolasi. Ia membuka model dari file lokal, tidak meminta izin INTERNET, dan menguji fixture Identity serta Transformer sintetis. Ini belum membuktikan model produksi Tata siap dijalankan di Android.

## Arah evaluasi runtime

Kandidat yang sedang diuji adalah ekspor model Tata ke ONNX lalu menjalankannya melalui ONNX Runtime Android CPU. Ini belum merupakan keputusan runtime produksi.

Urutan pembuktian:
1. Ekspor checkpoint hasil training yang sah ke ONNX dan validasi manifest/checksum.
2. Buktikan kesetaraan numerik PyTorch dan ONNX Runtime untuk batch dan sequence berbeda.
3. Perluas parity tokenizer Kotlin/Python pada kumpulan uji Bahasa Indonesia.
4. Jalankan inferensi autoregresif lokal tanpa jaringan.
5. Ukur ukuran APK/AAR, RAM puncak, waktu token pertama, token/detik, panas, dan baterai.
6. Uji pada perangkat Android fisik dengan ABI dan versi Android yang benar-benar didukung.
7. Baru pertimbangkan integrasi ke aplikasi utama setelah seluruh gerbang lulus dan mendapat persetujuan.

## Batasan dan gerbang yang masih terbuka

- Belum ada korpus produksi berizin yang lolos review; training model produksi belum boleh dimulai.
- Checkpoint CI berasal dari data sintetis dan hanya menguji pipeline, bukan kualitas model.
- Belum ada bobot Tata produksi terlatih untuk diekspor.
- Tes instrumentasi emulator untuk ONNX Runtime Android belum memiliki hasil akhir terverifikasi.
- Belum ada pengujian runtime model Tata pada perangkat fisik.
- Belum ada pengukuran performa inferensi pada perangkat fisik.
- `minSdk 26` berarti konfigurasi proyek menargetkan Android 8.0 ke atas; jangan menyatakan dukungan Android 6/7 tanpa perubahan dan pengujian.
- Jalur model Tata yang baru harus tetap tanpa permintaan jaringan dan diuji offline.

## Kriteria selesai

Tahap inferensi Android baru dapat disebut selesai jika ekspor dari checkpoint yang sah, parity tokenizer pada kumpulan uji yang memadai, kesetaraan numerik, runtime offline, validasi paket, dan uji performa perangkat fisik semuanya lulus. Sampai itu terjadi, mesin aturan Kotlin dan jalur GGUF yang ada tidak boleh disebut sebagai neural network Tata hasil training sendiri.

## Eksperimen ekspor ONNX yang tersedia di branch

Skrip `tools/model/export_transformer_onnx.py` menyediakan ekspor eksperimental dari checkpoint `best_validation`. Skrip memuat checkpoint memakai `weights_only=True`, memeriksa format/role, asal bobot, ukuran vocabulary, hash tokenizer, dan konsistensi hash register sumber train/validation. Graph diekspor dengan ONNX opset 17 dan disertai manifest checksum.

Contoh pemakaian setelah tersedia checkpoint dan tokenizer hasil pipeline training yang sah:

```bash
python -m pip install torch onnx
python -m tools.model.export_transformer_onnx \
  --checkpoint runs/tata.best.pt \
  --tokenizer artifacts/tokenizer.json \
  --output artifacts/tata-experimental.onnx
```

Manifest berstatus `experimental_not_android_validated`. Ekspor yang lolos ONNX checker belum membuktikan kesetaraan numerik dengan PyTorch, kompatibilitas ONNX Runtime Android, atau kelayakan performa perangkat. Jangan masukkan artefak ini ke APK produksi sebelum seluruh gerbang tersebut lulus.

## Dokumen terkait

- `docs/ONNX_ANDROID_POC_PLAN.md`: rincian modul PoC, dependency, instrumentasi, dan gerbang validasi.
- `docs/OWN_NEURAL_NETWORK_ROADMAP.md`: roadmap model neural network Tata.


## Hasil benchmark fisik awal — Redmi 14C

**Sumber hasil:** screenshot yang dikirim pengguna dari aplikasi Tata ONNX PoC. Perangkat menjalankan ONNX Runtime 1.32.0 dan fixture Transformer sintetis 14 KB.

| Pengukuran | Hasil yang terlihat |
|---|---:|
| Salin model | 2,81 ms |
| Buka sesi ONNX | 90,58 ms |
| Inferensi 1 × 1 token | median 2,084 ms |
| Inferensi 1 × 4 token | median 2,752 ms |
| Inferensi 1 × 8 token | median 2,602 ms |
| Inferensi 2 × 8 token | median 3,049 ms |

Angka inferensi memakai 3 warm-up dan median dari 10 pengukuran. Hasil ini membuktikan fixture kecil dapat dieksekusi pada perangkat tersebut. Hasil ini **tidak** mengukur model bahasa produksi, waktu per token autoregresif, RAM native puncak, konsumsi baterai, atau performa model dengan vocabulary dan hidden size besar. Tidak boleh diekstrapolasi menjadi klaim token/detik untuk model Tata.

### Gerbang berikutnya sebelum integrasi

1. Jalankan stress fixture terpisah dengan vocabulary, hidden size, layer, dan panjang konteks yang dinaikkan bertahap; jangan mengubah fixture parity kecil yang sudah dipakai tes.
2. Catat ukuran ONNX, waktu buka sesi, latensi inferensi, serta batas bentuk input/output untuk setiap konfigurasi.
3. Ukur RAM proses/native dengan alat profiling Android yang sesuai; angka heap Java saja tidak cukup untuk menyatakan total RAM ONNX.
4. Uji stabilitas dengan beberapa siklus inferensi dan kondisi perangkat normal, lalu ulangi pada perangkat fisik.
5. Jangan integrasikan model ke chat Tata sebelum model berasal dari checkpoint training yang sah, tokenizer parity memadai, dan seluruh pengujian offline lulus.


## Stress fixture Android tahap 1

PoC Android berikutnya menggunakan fixture sintetis terbatas, terpisah dari fixture parity 8-token yang dipakai instrumented tests:

- Vocabulary: 516 token (4 special + 512 simbol sintetis)
- Hidden size: 128
- Transformer layers: 2
- Attention heads: 4
- Intermediate size: 512
- Context length: 128
- Tied embeddings: aktif
- Parameter analitis: 479.232
- Estimasi bobot FP32: sekitar 1,83 MiB

Stress fixture dibuat dengan inisialisasi acak dan tidak berisi korpus bahasa atau pengetahuan. Pengujian perangkat menjalankan bentuk input 1×1, 1×32, 1×64, 1×128, dan 2×128 token; masing-masing memakai 3 warm-up dan median 10 pengukuran.

PoC juga menampilkan PSS proses sebelum membuka sesi, setelah sesi, dan setelah kasus terbesar. PSS merupakan snapshot perkiraan yang mencakup memori native yang dipetakan ke proses, bukan peak-RAM sistem atau pengukuran eksklusif ONNX Runtime. Angka perlu dibaca bersama kondisi perangkat dan aplikasi lain yang sedang berjalan.

Fixture stress ini adalah tahap awal yang sengaja dibatasi. Hasilnya belum membuktikan model produksi cocok untuk perangkat 4 GB, belum mengukur kualitas generasi, dan tidak boleh dipakai untuk mengklaim token/detik model bahasa Tata. Jika pengujian stabil, profil berikutnya dinaikkan satu dimensi pada satu waktu agar penyebab kenaikan latensi/memori dapat dilacak.


## Hasil stress test fisik tahap 1 — Redmi 14C

**Sumber:** screenshot hasil aplikasi Tata ONNX PoC yang dikirim pengguna. Profil fixture: vocabulary 516, hidden size 128, 2 Transformer layers, 4 attention heads, intermediate size 512, context length 128; bobot acak sintetis.

| Pengukuran | Hasil |
|---|---:|
| Ukuran model ONNX | 2.142 KB |
| Salin model | 71,18 ms |
| Buka sesi | 151,09 ms |
| Inferensi 1 × 1 token | median 5,80 ms |
| Inferensi 1 × 32 token | median 6,20 ms |
| Inferensi 1 × 64 token | median 12,18 ms |
| Inferensi 1 × 128 token | median 15,58 ms |
| Inferensi 2 × 128 token | median 25,23 ms |
| PSS sebelum sesi | 43 MB |
| PSS setelah sesi | 109 MB |
| PSS setelah kasus terbesar | 123 MB |

Setiap bentuk input menggunakan 3 warm-up dan median 10 pengukuran. PSS adalah snapshot proses, bukan peak RAM sistem dan bukan alokasi eksklusif ONNX Runtime. Hasil ini menunjukkan fixture sintetis tahap 1 dapat dijalankan pada perangkat yang diuji dengan PSS snapshot 123 MB. Ini bukan bukti model bahasa produksi akan memakai memori atau memiliki latensi yang sama.

### Keputusan setelah tahap 1

- Pertahankan konfigurasi ini sebagai baseline perangkat yang berhasil.
- Tahap berikutnya menaikkan hidden size dari 128 menjadi 192 dengan 2 layer, 4 heads, intermediate size 768, vocabulary 516, dan context length 128.
- Ubah satu kelompok ukuran model secara terukur; bandingkan ukuran ONNX, waktu buka sesi, latensi, dan PSS.
- Hentikan peningkatan jika terjadi crash, output tidak finite, atau lonjakan memori/latensi yang tidak wajar.
- Belum ada integrasi ke aplikasi chat Tata dan belum ada klaim kualitas generasi bahasa.
