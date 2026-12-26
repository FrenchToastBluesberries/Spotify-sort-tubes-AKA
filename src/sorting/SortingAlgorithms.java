package sorting;

import model.Track;
import model.ComparisonCounter;

/** Menyambungkan ID pada API ke kelas algoritma yang sesuai. */
public final class SortingAlgorithms {
    private SortingAlgorithms() {}

    public static final String[] IDS = {
            "quick-rec", "selection-iter"
    };

    public static void sort(String id, Track[] data, ComparisonCounter counter) {
        switch (id) {
            case "quick-rec" -> QuickSortRecursive.sort(data, counter);
            case "selection-iter" -> SelectionSortIterative.sort(data, counter);
            default -> throw new IllegalArgumentException("Algoritma tidak dikenali.");
        }
    }
}
