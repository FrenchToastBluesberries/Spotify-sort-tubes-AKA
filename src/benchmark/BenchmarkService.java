package benchmark;

import model.Track;
import model.ComparisonCounter;
import model.BenchmarkResult;
import sorting.SortingAlgorithms;
import java.util.Arrays;

/** Melakukan warm-up, menghitung running time, dan mengambil median. */
public final class BenchmarkService {
    private BenchmarkService() {}

    public static BenchmarkResult[] measureAll(String[] ids, Track[] original, int repeats) {
        Track[][] inputs = new Track[ids.length][];
        for (int i = 0; i < ids.length; i++) inputs[i] = original;
        return measureAll(ids, inputs, repeats);
    }

    public static BenchmarkResult[] measureAll(String[] ids, Track[][] inputs, int repeats) {
        // Warm-up JVM sebelum pengukuran untuk setiap algoritma.
        for (int k = 0; k < ids.length; k++) {
            int warmN = Math.min(inputs[k].length, 1000);
            Track[] warm = Arrays.copyOf(inputs[k], warmN);
            for (int i = 0; i < 2; i++) {
                SortingAlgorithms.sort(ids[k], warm.clone(), new ComparisonCounter());
            }
        }

        long[][] times = new long[ids.length][repeats];
        long[] comparisons = new long[ids.length];

        for (int run = 0; run < repeats; run++) {
            // Rotasi urutan algoritma guna mengurangi bias urutan eksekusi.
            for (int step = 0; step < ids.length; step++) {
                int k = (run + step) % ids.length;

                // Setiap pengulangan mendapat salinan input yang identik untuk algoritma ini.
                Track[] original = inputs[k];
                Track[] data = original.clone();
                ComparisonCounter counter = new ComparisonCounter();

                // HANYA proses sorting yang diukur.
                long start = System.nanoTime();
                SortingAlgorithms.sort(ids[k], data, counter);
                long end = System.nanoTime();

                times[k][run] = end - start;

                // Validasi dilakukan di luar running time.
                if (!SortValidator.isSorted(data)) {
                    throw new IllegalStateException("Hasil tidak terurut: " + ids[k]);
                }
                SortValidator.verifyPermutation(original, data);

                if (run > 0 && comparisons[k] != counter.getComparisons()) {
                    throw new IllegalStateException("Jumlah perbandingan tidak konsisten.");
                }
                comparisons[k] = counter.getComparisons();
            }
        }

        BenchmarkResult[] results = new BenchmarkResult[ids.length];
        for (int k = 0; k < ids.length; k++) {
            results[k] = new BenchmarkResult(ids[k], comparisons[k],
                    median(times[k]), times[k], true);
        }
        return results;
    }

    // Insertion sort manual untuk array kecil berisi waktu pengukuran.
    // Tidak memakai fungsi sort bawaan dan tidak termasuk running time.
    private static long median(long[] values) {
        long[] data = values.clone();
        for (int i = 1; i < data.length; i++) {
            long value = data[i];
            int j = i - 1;
            while (j >= 0 && data[j] > value) {
                data[j + 1] = data[j];
                j--;
            }
            data[j + 1] = value;
        }

        int middle = data.length / 2;
        if (data.length % 2 == 1) return data[middle];
        return data[middle - 1] + (data[middle] - data[middle - 1]) / 2;
    }
}
