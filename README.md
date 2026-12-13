# Spotify Tracks Sorter (Tugas Besar AKA)

Aplikasi web lokal untuk mengurutkan lagu berdasarkan durasi (`duration_ms`) dengan
**Selection Sort (iteratif)** dan **Quick Sort (rekursif)**, lengkap dengan waktu eksekusi dan jumlah perbandingan.

> README ini baru panduan menjalankan. Bagian masalah, relevansi algoritma, pseudocode, hasil uji,
> grafik, analisis, dan ADR masih harus ditulis kelompok.

## Menjalankan

Prasyarat: JDK 17 atau lebih baru (tanpa Maven, tanpa library tambahan).

```
./run.sh          # Linux / macOS
run.bat           # Windows
```

Lalu buka <http://localhost:8080>. Port dan lokasi CSV bisa diganti: `./run.sh data/dataset.csv 9000`.

## Struktur

| Lokasi | Isi |
|---|---|
| `src/tubes/sort/` | `SortStrategy` (interface), `QuickSortStrategy`, `SelectionSortStrategy` |
| `src/tubes/data/` | `DatasetLoader` (baca CSV), `DataPreparer` (sampling dan skenario data) |
| `src/tubes/service/SortService.java` | Menjalankan dan mengukur satu pengurutan |
| `src/tubes/web/WebServer.java` | Server HTTP (JDK bawaan) dan endpoint API |
| `web/index.html` | Tampilan |
| `data/dataset.csv` | Spotify Tracks Dataset (Kaggle, maharshipandya) |

## API

- `GET /api/info` : jumlah data, daftar algoritma dan skenario
- `GET /api/sort?algo=quick-last&n=1000&scenario=random&bigStack=true`
  - `algo`: `selection`, `quick-last`, `quick-random`, `quick-median3`
  - `scenario`: `random`, `sorted`, `reversed`

## Catatan desain

- Data dibaca sekali saat start, diacak dengan seed tetap, lalu sampel n = n elemen pertama (reproducible).
- Tiap pengujian mengurutkan **salinan** data, dan hanya pemanggilan `sort()` yang diukur.
- Baris dengan judul/artis/album kosong dibuang (1 baris). Data duplikat tidak dihapus supaya n = 100.000 tercapai (113.999 lagu valid).
- Skenario terurut/terbalik disiapkan memakai `QuickSortStrategy` milik sendiri, bukan fungsi sort bawaan Java.
- Menambah algoritma baru: buat class yang `implements SortStrategy`, lalu daftarkan di `SortService.create()` dan `algorithms()`.
