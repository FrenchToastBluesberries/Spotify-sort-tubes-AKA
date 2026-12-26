package model;

/** Menghitung hanya perbandingan nilai durasi, bukan pengecekan indeks. */
public final class ComparisonCounter {
    private long comparisons = 0;

    public void increment() {
        comparisons++;
    }

    public long getComparisons() {
        return comparisons;
    }
}
