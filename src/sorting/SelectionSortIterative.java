package sorting;

import model.Track;
import model.ComparisonCounter;

public final class SelectionSortIterative {

    public static void sort(Track[] data, ComparisonCounter counter) {
        int n = data.length;

        for (int i = 0; i < n - 1; i++) {
            int minIdx = i;

            for (int j = i + 1; j < n; j++) {
                counter.increment();
                if (data[j].durationMs() < data[minIdx].durationMs()) {
                    minIdx = j;
                }
            }

            if (minIdx != i) {
                Track temp = data[i];
                data[i] = data[minIdx];
                data[minIdx] = temp;
            }
        }
    }
}
