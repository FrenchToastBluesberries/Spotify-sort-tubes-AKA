# SortLab — Analisis Kompleksitas Algoritma

Aplikasi web lokal untuk Tugas Besar Analisis Kompleksitas Algoritma. Backend ditulis dalam Java murni menggunakan HTTP server bawaan JDK; frontend HTML, CSS dan JavaScript (hanya tampilan/interaksi, algoritma tidak dijalankan di browser).

## Persyaratan dan cara menjalankan

- Gunakan **JDK 21** (OpenJDK atau Oracle JDK), bukan hanya JRE. Pastikan `java -version` tersedia.
- Ekstrak ZIP sehingga folder `spotify-sort-tubes` beserta src, public, dan data tetap utuh.
- Windows: klik dua kali `run.bat` atau buka terminal pada folder spotify-sort-tubes lalu jalankan:
  ```bat
  mkdir build
  javac -encoding UTF-8 -sourcepath src -d build src/SortLab.java
  java -Xss32m -cp build SortLab 8080
  ```
- Linux/macOS: jalankan `./run.sh` atau `bash run.sh`.
- Buka **http://localhost:8080** di browser. Biarkan terminal berjalan. Ctrl+C untuk menghentikan server. Saat halaman dibuka atau dimuat ulang, hanya metadata dan pratinjau dataset yang dimuat. Pengujian sorting baru berjalan setelah klik **Jalankan eksperimen**.
- Jika port 8080 sudah dipakai, jalankan `run.bat 8081` (Windows) atau `bash run.sh 8081` (Linux/macOS), lalu buka port 8081.
- Launcher otomatis melakukan kompilasi seluruh kelas ke folder `build/` menggunakan modul compiler bawaan JDK 21. Tidak memerlukan Maven, Spring, npm, akun atau koneksi internet.

## Dataset dan eksperimen

Dataset `data/dataset.csv` adalah salinan utuh dataset yang diberikan (114.000 record; 114 genre). Kunci pengurutan `duration_ms` (ascending). Setiap record lagu tetap terhubung dengan judul, artis, ID dan genre selama pengurutan.

- Masukkan hingga 8 ukuran unik. Default n = 100, 500, 1.000, 5.000, 10.000.
- Pilih kombinasi implementasi (Quick Sort rekursif, Selection Sort iteratif).
- Random sampling tanpa pengembalian untuk n ≤ jumlah dataset; bootstrap dengan pengembalian jika n lebih besar. Seed yang sama menghasilkan input yang sama (untuk ukuran yang sama). Record sampelnya identik untuk semua algoritma; susunannya mengikuti skenario masing-masing.
- Maksimum 20.000 jika Selection Sort dipilih atau skenario Best/Worst Case digunakan agar pengujian O(n²) tetap praktis. Maksimum 250.000 jika hanya Quick Sort pada Average Case, sehingga bootstrap dapat diuji.
- Pengulangan 1–7. Median running time dihitung dari semua pengulangan. Default 3; warm-up 2 kali per versi pada maksimal 1.000 record.
- Waktu diukur dengan `System.nanoTime()` **hanya selama proses sort**, termasuk counter perbandingan dan stack internal algoritma jika ada. Pembacaan CSV, sampling, clone, validasi dan render berada di luar pengukuran.
- Jumlah comparisons adalah perbandingan antar nilai durasi; loop bounds dan pemeriksaan indeks tidak dihitung.
- Setiap hasil diverifikasi untuk urutan ascending dan menjaga identitas/jumlah record. Waktu tiap pengulangan juga tersedia di CSV ekspor.
- Grafik menggunakan ukuran data sebagai kategori (jarak visual antarkategori sama). Skala Y dapat diubah dari log ke linear. Nilai nol, jika ada, ditampilkan pada tick khusus paling bawah grafik log.
- Running time berubah menurut JIT JVM, beban CPU, GC, dan perangkat. Angka Grafik adalah hasil pengukuran asli pada mesin yang menjalankan backend, bukan hasil simulasi.

## Upload CSV sendiri

1. Buka bagian **Konfigurasi eksperimen**, pilih file CSV, lalu klik **Gunakan CSV**.
2. Dataset aktif, statistik lagu, pratinjau, dan ukuran uji otomatis diperbarui. Ukuran uji awal adalah jumlah record CSV, dibatasi 20.000 jika Selection Sort terpilih (250.000 jika hanya Quick Sort).
3. Sesuaikan ukuran data, pengulangan, seed, dan pilihan algoritma, lalu klik **Jalankan eksperimen**. Sampling dan bootstrap tetap dilakukan dari dataset aktif.
4. Gunakan **Kembali ke dataset bawaan** untuk mengaktifkan lagi dataset Spotify asli.

Format CSV UTF-8, pemisah koma, header wajib `duration_ms` (bilangan bulat nonnegatif dalam milidetik). Kolom `track_id`, `track_name`, `artists`, dan `track_genre` opsional; kolom lain diabaikan. Link **Unduh contoh CSV** menyediakan contoh dari dataset asli. CSV dengan kutipan dan BOM UTF-8 didukung. Maksimal 30 MiB dan 250.000 record per upload. Data upload tersimpan di RAM server lokal, bukan menimpa file dataset bawaan; setelah server dihentikan, dataset aktif kembali ke bawaan. Dataset aktif berlaku untuk semua tab yang terhubung ke server lokal tersebut.

Jika file tidak valid, server menolak upload dan mempertahankan dataset sebelumnya. Nama dataset aktif tercantum pada hasil dan ekspor CSV.

## Skenario best case, worst case, average case

Pilih skenario di bagian **Konfigurasi eksperimen**, lalu klik **Jalankan eksperimen**. Kedua algoritma dapat diuji dalam satu skenario. Grafik, tabel, pratinjau dan hasil ekspor mengikuti skenario yang dipilih. Untuk mengekspor seluruh kasus, jalankan masing-masing skenario lalu ekspor CSV hasilnya.

| Skenario | Quick Sort rekursif (pivot terakhir, Lomuto) | Selection Sort iteratif |
|---|---|---|
| Best Case | Susunan dengan pivot sedekat mungkin dengan median di setiap partisi; O(n log n) untuk nilai unik | Durasi menaik, tidak terjadi pertukaran; O(n²) |
| Worst Case | Durasi menaik, pivot selalu maksimum; tepat n(n−1)/2 comparisons dan O(n²) | Durasi menurun sebagai input terbalik yang lazim diuji; O(n²) |
| Average Case | Sampel acak ber-seed; O(n log n) rata-rata untuk kunci unik | Sampel acak yang sama; O(n²) |

**Catatan penting:** data menaik bukan best case Quick Sort karena pivot terakhir selalu maksimum. Durasi duplikat dapat menghalangi partisi seimbang karena pseudocode menggunakan `<= pivot`; best case pada data tersebut adalah persiapan mendekati kondisi ideal, tidak menjamin O(n log n). Selection Sort selalu memiliki tepat n(n−1)/2 key comparisons pada semua skenario. Input menurun digunakan sebagai skenario buruk konvensional, bukan jaminan jumlah pertukaran maksimum ataupun running time tertinggi. Average Case menguji input acak yang dapat direplikasi, bukan menghitung ekspektasi waktu atas seluruh permutasi.

Kode persiapan skenario dipisah di `benchmark/ScenarioInput.java`. Sampel dibuat dari dataset aktif; merge sort manual digunakan **hanya untuk persiapan input**, dan seluruh proses persiapan tidak termasuk running time atau comparisons yang dilaporkan. Kedua algoritma sorting utama tidak diubah. Pratinjau memungkinkan memilih algoritma untuk melihat urutan input sebenarnya pada kasus tersebut.

## Implementasi

Semua sort ditulis manual. Tidak menggunakan Arrays.sort, Collections.sort, stream.sorted, atau library sorting pihak ketiga.

| Algoritma | Versi | Implementasi | Kompleksitas waktu | Ruang tambahan |
|---|---|---|---|---|
| Quick Sort | Rekursif | Lomuto: pivot terakhir, <= pivot, dua recursive call | best/avg O(n log n), worst O(n²) | rata-rata O(log n), worst O(n) |
| Selection Sort | Iteratif | Loop luar dan dalam sesuai pseudocode; swap bila indeks minimum berbeda | O(n²) semua kasus | O(1) |

Selection Sort iteratif memiliki tepat n(n-1)/2 key comparisons untuk setiap input berukuran n. Kedua sorting tidak stabil secara umum. `-Xss32m` disediakan untuk kedalaman call stack rekursif; Quick Sort rekursif tetap berpotensi mengalami stack overflow pada input yang sangat tidak seimbang. API menangani galat ini.

## Struktur proyek

```
spotify-sort-tubes/
├── data/dataset.csv
├── src/
│   ├── SortLab.java                       Entry point / HTTP server
│   ├── sorting/
│   │   ├── QuickSortRecursive.java        Quick Sort rekursif
│   │   ├── SelectionSortIterative.java    Selection Sort iteratif
│   │   └── SortingAlgorithms.java        Pemetaan ID ke implementasi
│   ├── model/
│   │   ├── Track.java                     Model lagu
│   │   ├── ComparisonCounter.java         Penghitung perbandingan
│   │   └── BenchmarkResult.java           Model hasil eksperimen
│   ├── data/
│   │   ├── CsvDatasetLoader.java          Membaca CSV asli
│   │   ├── Dataset.java                   Statistik, sampling, bootstrap
│   │   └── DatasetStore.java              Dataset aktif / bawaan
│   ├── benchmark/
│   │   ├── BenchmarkService.java          Timer, pengulangan, median
│   │   ├── SortValidator.java             Validasi hasil sorting
│   │   ├── Scenario.java                  Definisi skenario
│   │   └── ScenarioInput.java             Persiapan urutan input
│   ├── web/
│   │   ├── BenchmarkController.java       Endpoint benchmark
│   │   ├── DatasetController.java         Upload CSV, metadata, reset
│   │   ├── HttpUtils.java                 HTTP dan JSON
│   │   └── StaticFileHandler.java         Melayani frontend
│   └── tests/
│       └── SortingSelfTest.java           Pengujian algoritma
├── public/
│   ├── index.html
│   ├── style.css
│   ├── app.js
│   └── contoh-dataset.csv               Contoh CSV dari dataset asli
├── run.bat / run.sh                        Launcher
└── test.bat / test.sh                      Self-test
```

## Panduan presentasi kode

Untuk menjelaskan implementasi tanpa terganggu kode web/API, buka dua kelas algoritma di folder `src/sorting/`. Setiap kelas berisi implementasi lengkap algoritma **termasuk partisi atau loop pencarian minimum dan pertukaran elemen**, sehingga tidak perlu berpindah file saat menjelaskan logikanya.

Urutan yang disarankan:

1. `model/Track.java` dan `model/ComparisonCounter.java`: jelaskan durasi sebagai key dan perbandingan yang dihitung.
2. `sorting/QuickSortRecursive.java`: pivot terakhir, partisi Lomuto (`<=`), dua recursive call sesuai pseudocode.
3. `sorting/SelectionSortIterative.java`: loop luar dan loop pencarian minimum sesuai pseudocode.
4. `benchmark/BenchmarkService.java`: dua pemanggilan `System.nanoTime()` yang membatasi eksekusi sort.
5. `data/Dataset.java`: sampling dan bootstrap menggunakan dataset asli.

Counter baru diinisialisasi di luar sorting untuk setiap percobaan. Algoritma menerima input `Track[]` dan counter; tidak bergantung pada filesystem, HTTP, maupun UI.

## API

- GET /api/meta — informasi dataset aktif dan preview.
- POST /api/dataset/upload?name=lagu.csv — body CSV mentah dengan Content-Type: text/csv.
- POST /api/dataset/reset — Content-Type: application/json; mengaktifkan dataset bawaan.
- GET /api/benchmark?sizes=100,500,1000&algorithms=quick-rec,selection-iter&scenario=average&repeats=3&seed=42
- Server bind hanya ke 127.0.0.1; aplikasi untuk eksperimen lokal, bukan server publik.

## Pengujian

Jalankan `test.bat` di Windows atau `bash test.sh` di Linux/macOS dari folder spotify-sort-tubes. Self-test mengecek array kosong, satu record, input dengan durasi duplikat, input terurut, sampel 1.000 dan 20.000 record, jumlah perbandingan sesuai hasil referensi, permutasi hasil, serta bootstrap, CSV dan tiga skenario.
