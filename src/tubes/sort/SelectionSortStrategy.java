package tubes.sort;

import javax.xml.crypto.Data;

import tubes.model.Song;

/**
 * Selection Sort (ITERATIF) berdasarkan durasi lagu.
 *
 * TODO (ditulis sendiri oleh kelompok): isi method sort() di bawah.
 *
 * Pseudocode:
 *
 *   comparisons <- 0
 *   for i <- 0 to n-2:
 *       minIdx <- i
 *       for j <- i+1 to n-1:
 *           comparisons++                          // hitung SETIAP perbandingan durasi
 *           if data[j].durasi < data[minIdx].durasi:
 *               minIdx <- j
 *       if minIdx != i: swap(data[i], data[minIdx])
 *
 * Aturan:
 *   - Pakai loop (iteratif), tanpa fungsi sort bawaan (Arrays.sort, Collections.sort, dll).
 *   - Urutkan array yang diberikan (in-place), sama seperti QuickSortStrategy.
 *   - Reset comparisons = 0 di awal sort().
 *
 * Cara mengecek hasilnya:
 *   - Jumlah perbandingan HARUS persis n(n-1)/2 (n=100 -> 4.950, n=1.000 -> 499.500),
 *     apa pun skenario datanya (acak / terurut / terbalik).
 *   - Di halaman web, kolom "Status" harus menunjukkan "Terurut".
 */
public class SelectionSortStrategy implements SortStrategy {

    private long comparisons;

    @Override
    public String getName() {
        return "Selection Sort";
    }

    @Override
    public void sort(Song[] data) {
        int n = data.length;
    int comparisons = 0;

    for (int i = 0; i <= n - 2; i++) {
        int minIdx = i;
        for (int j = i + 1; j <= n - 1; j++) {
            comparisons++; // hitung SETIAP perbandingan durasi
            if (data[j].durasi < data[minIdx].durasi) {
                minIdx = j;
            }
        }
        if (minIdx != i) {
            Data temp = data[i];
            data[i] = data[minIdx];
            data[minIdx] = temp;
        }
    }
        // TODO: tulis algoritma Selection Sort di sini.
    }

    @Override
    public long getComparisons() {
        return comparisons;
    }
}
