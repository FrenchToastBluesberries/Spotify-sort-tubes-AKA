package tubes.sort;

import java.util.Random;
import tubes.model.Song;

// Kode dari teman kelompok (hanya ditambah package/import).
public class QuickSortStrategy implements SortStrategy {

    public enum PivotMode { LAST, RANDOM, MEDIAN3 }

    private final PivotMode pivotMode;
    private final Random random = new Random(42);
    private long comparisons;

    public QuickSortStrategy() {
        this(PivotMode.LAST);
    }

    public QuickSortStrategy(PivotMode pivotMode) {
        this.pivotMode = pivotMode;
    }

    @Override
    public String getName() {
        return "Quick Sort (" + pivotMode + ")";
    }

    @Override
    public void sort(Song[] data) {
        comparisons = 0;
        quickSort(data, 0, data.length - 1);
    }

    @Override
    public long getComparisons() {
        return comparisons;
    }

    private void quickSort(Song[] a, int lo, int hi) {
        if (lo < hi) {
            int p = partition(a, lo, hi);
            quickSort(a, lo, p - 1);
            quickSort(a, p + 1, hi);
        }
    }

    private int partition(Song[] a, int lo, int hi) {
        int p = choosePivot(a, lo, hi);
        swap(a, p, hi);
        int pivot = a[hi].getDurationMs();
        int i = lo - 1;

        for (int j = lo; j < hi; j++) {
            comparisons++;
            if (a[j].getDurationMs() <= pivot) {
                i++;
                swap(a, i, j);
            }
        }
        swap(a, i + 1, hi);
        return i + 1;
    }

    private int choosePivot(Song[] a, int lo, int hi) {
        switch (pivotMode) {
            case RANDOM:
                return lo + random.nextInt(hi - lo + 1);
            case MEDIAN3:
                int mid = (lo + hi) >>> 1;
                int x = a[lo].getDurationMs();
                int y = a[mid].getDurationMs();
                int z = a[hi].getDurationMs();
                if ((x <= y && y <= z) || (z <= y && y <= x)) return mid;
                if ((y <= x && x <= z) || (z <= x && x <= y)) return lo;
                return hi;
            default:
                return hi;
        }
    }

    private void swap(Song[] a, int i, int j) {
        Song t = a[i];
        a[i] = a[j];
        a[j] = t;
    }
}
