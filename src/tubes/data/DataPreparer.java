package tubes.data;

import java.util.Arrays;
import java.util.Random;
import tubes.model.Song;
import tubes.sort.QuickSortStrategy;

/**
 * Menyiapkan data uji untuk n tertentu dan skenario tertentu.
 *
 * - Dataset diacak SEKALI (Fisher-Yates, seed tetap), lalu sampel n = n elemen pertama.
 *   Hasilnya reproducible dan sampel yang lebih kecil selalu bagian dari sampel yang lebih besar.
 * - RANDOM   : sampel apa adanya (acak)  -> skenario average
 * - SORTED   : sampel diurutkan naik     -> best case Selection Sort / worst case Quick Sort (pivot terakhir)
 * - REVERSED : sampel diurutkan turun    -> worst case
 *
 * Pengurutan untuk menyiapkan SORTED/REVERSED memakai QuickSortStrategy (pivot acak) milik kelompok,
 * bukan fungsi sort bawaan Java. Waktu persiapan ini TIDAK ikut diukur.
 */
public class DataPreparer {

    public enum Scenario {
        RANDOM, SORTED, REVERSED;

        public static Scenario parse(String s) {
            return switch (s == null ? "" : s.toLowerCase()) {
                case "random" -> RANDOM;
                case "sorted" -> SORTED;
                case "reversed" -> REVERSED;
                default -> throw new IllegalArgumentException("Skenario tidak dikenal: " + s);
            };
        }

        public String id() {
            return name().toLowerCase();
        }
    }

    private final Song[] shuffled;

    public DataPreparer(Song[] all, long seed) {
        this.shuffled = all.clone();
        Random rnd = new Random(seed);
        for (int i = shuffled.length - 1; i > 0; i--) {
            int j = rnd.nextInt(i + 1);
            Song t = shuffled[i];
            shuffled[i] = shuffled[j];
            shuffled[j] = t;
        }
    }

    public int size() {
        return shuffled.length;
    }

    /** Mengembalikan array BARU berisi n lagu sesuai skenario. */
    public Song[] prepare(int n, Scenario scenario) {
        if (n < 1 || n > shuffled.length) {
            throw new IllegalArgumentException("n harus antara 1 dan " + shuffled.length);
        }
        Song[] base = Arrays.copyOfRange(shuffled, 0, n);
        if (scenario == Scenario.RANDOM) return base;

        new QuickSortStrategy(QuickSortStrategy.PivotMode.RANDOM).sort(base);
        if (scenario == Scenario.REVERSED) {
            for (int i = 0, j = base.length - 1; i < j; i++, j--) {
                Song t = base[i];
                base[i] = base[j];
                base[j] = t;
            }
        }
        return base;
    }
}
