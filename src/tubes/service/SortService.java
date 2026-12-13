package tubes.service;

import java.util.Arrays;
import java.util.List;
import java.util.concurrent.atomic.AtomicReference;
import tubes.data.DataPreparer;
import tubes.data.DataPreparer.Scenario;
import tubes.model.Song;
import tubes.sort.QuickSortStrategy;
import tubes.sort.QuickSortStrategy.PivotMode;
import tubes.sort.SelectionSortStrategy;
import tubes.sort.SortStrategy;

/**
 * Menjalankan satu pengurutan dan mengukur waktunya.
 *
 * Kode di sini hanya bergantung pada interface SortStrategy (Strategy Pattern):
 * menambah algoritma baru cukup menambah satu baris di create() dan algorithms().
 */
public class SortService {

    public record AlgoInfo(String id, String name) {}

    public record Result(String algorithm, int n, String scenario, double timeMs,
                         long comparisons, boolean verified, String error, List<Song> rows) {}

    private static final long BIG_STACK_BYTES = 256L * 1024 * 1024;
    private static final int PREVIEW_ROWS = 50;

    private final DataPreparer preparer;

    public SortService(DataPreparer preparer) {
        this.preparer = preparer;
    }

    public static List<AlgoInfo> algorithms() {
        return List.of(
                new AlgoInfo("selection", "Selection Sort (iteratif)"),
                new AlgoInfo("quick-last", "Quick Sort (rekursif, pivot terakhir)"),
                new AlgoInfo("quick-random", "Quick Sort (rekursif, pivot acak)"),
                new AlgoInfo("quick-median3", "Quick Sort (rekursif, median-of-three)"));
    }

    private static SortStrategy create(String id) {
        return switch (id) {
            case "selection" -> new SelectionSortStrategy();
            case "quick-last" -> new QuickSortStrategy(PivotMode.LAST);
            case "quick-random" -> new QuickSortStrategy(PivotMode.RANDOM);
            case "quick-median3" -> new QuickSortStrategy(PivotMode.MEDIAN3);
            default -> throw new IllegalArgumentException("Algoritma tidak dikenal: " + id);
        };
    }

    /**
     * @param bigStack true = jalankan di thread dengan stack besar supaya Quick Sort rekursif
     *                 tidak StackOverflow pada worst case; false = stack bawaan JVM.
     */
    public Result run(String algoId, int n, Scenario scenario, boolean bigStack) throws InterruptedException {
        SortStrategy strategy = create(algoId);       // instance baru per pengujian (counter tidak bercampur)
        Song[] work = preparer.prepare(n, scenario);  // array BARU, aman untuk diurutkan langsung
        long sumBefore = sumDurations(work);

        long[] elapsedNanos = new long[1];
        AtomicReference<Throwable> failure = new AtomicReference<>();
        Runnable job = () -> {
            try {
                long t0 = System.nanoTime();
                strategy.sort(work);                  // <- hanya bagian ini yang diukur
                elapsedNanos[0] = System.nanoTime() - t0;
            } catch (Throwable t) {
                failure.set(t);
            }
        };
        Thread worker = new Thread(null, job, "sort-worker", bigStack ? BIG_STACK_BYTES : 0);
        worker.start();
        worker.join();

        Throwable t = failure.get();
        if (t != null) {
            return new Result(strategy.getName(), n, scenario.id(), 0, strategy.getComparisons(),
                    false, describe(t), List.of());
        }

        boolean verified = isSorted(work) && sumDurations(work) == sumBefore;
        List<Song> rows = Arrays.asList(Arrays.copyOfRange(work, 0, Math.min(PREVIEW_ROWS, work.length)));
        return new Result(strategy.getName(), n, scenario.id(), elapsedNanos[0] / 1_000_000.0,
                strategy.getComparisons(), verified, null, rows);
    }

    private static String describe(Throwable t) {
        if (t instanceof StackOverflowError) {
            return "StackOverflowError: kedalaman rekursi melebihi kapasitas stack. "
                    + "Aktifkan 'Stack besar', atau pakai pivot acak / median-of-three.";
        }
        if (t instanceof OutOfMemoryError) {
            return "OutOfMemoryError: memori tidak cukup untuk menjalankan pengurutan ini.";
        }
        String msg = t.getMessage();
        return msg != null ? msg : t.getClass().getSimpleName();
    }

    private static boolean isSorted(Song[] a) {
        for (int i = 1; i < a.length; i++) {
            if (a[i - 1].getDurationMs() > a[i].getDurationMs()) return false;
        }
        return true;
    }

    private static long sumDurations(Song[] a) {
        long s = 0;
        for (Song song : a) s += song.getDurationMs();
        return s;
    }
}
