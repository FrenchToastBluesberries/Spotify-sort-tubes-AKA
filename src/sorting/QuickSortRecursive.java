package sorting;

import model.Track;
import model.ComparisonCounter;

public final class QuickSortRecursive {

    public static void sort(Track[] data, ComparisonCounter counter) {
        quickSort(data, 0, data.length - 1, counter);
    }

    private static void quickSort(Track[] data, int left, int right,
                                  ComparisonCounter counter) {
        if (left < right) {
            int pivot = data[right].durationMs();
            int i = left - 1;

            for (int j = left; j < right; j++) {
                counter.increment();
                if (data[j].durationMs() <= pivot) {
                    i++;
                    swap(data, i, j);
                }
            }

            swap(data, i + 1, right);

            quickSort(data, left, i, counter);
            quickSort(data, i + 2, right, counter);
        }
    }

    private static void swap(Track[] data, int i, int j) {
        Track temp = data[i];
        data[i] = data[j];
        data[j] = temp;
    }
}
