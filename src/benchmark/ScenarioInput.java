package benchmark;

import model.Track;

/**
 * Menyiapkan urutan sampel dari dataset asli untuk setiap skenario.
 * Seluruh proses persiapan ini dijalankan DI LUAR timer benchmark.
 */
public final class ScenarioInput {
    private ScenarioInput() {}

    public static Track[][] prepare(Track[] sample, String[] ids, Scenario scenario) {
        Track[][] inputs = new Track[ids.length][];
        Track[] ascending = null;
        if (scenario != Scenario.AVERAGE) {
            ascending = sample.clone();
            // Merge sort manual HANYA untuk persiapan input (bukan algoritma yang diuji).
            mergeSort(ascending, new Track[ascending.length], 0, ascending.length);
        }
        for (int i = 0; i < ids.length; i++) {
            if (scenario == Scenario.AVERAGE) {
                inputs[i] = sample.clone();
                continue;
            }
            Track[] arranged = ascending.clone();
            if (scenario == Scenario.BEST && ids[i].equals("quick-rec")) {
                balancePivot(arranged, 0, arranged.length - 1);
            } else if (scenario == Scenario.WORST && ids[i].equals("selection-iter")) {
                for (int l = 0, r = arranged.length - 1; l < r; l++, r--) {
                    swap(arranged, l, r);
                }
            }
            inputs[i] = arranged;
        }
        return inputs;
    }

    /**
     * Membentuk partisi Lomuto yang sedekat mungkin dengan ukuran seimbang.
     * Untuk durasi unik, pivot tengah menghasilkan dua subarray seimbang.
     * Untuk durasi duplikat, pilih batas kelompok nilai yang terdekat tengah:
     * semua elemen <= pivot harus masuk partisi kiri.
     *
     * Setelah sisi kiri/kanan dibentuk, pindahkan pivot ke ujung. Saat
     * Quick Sort menempatkan pivot kembali, kedua subarray tersebut persis
     * kembali ke susunan yang sudah dibentuk.
     */
    private static void balancePivot(Track[] data, int left, int right) {
        if (left >= right || data[left].durationMs() == data[right].durationMs()) return;
        int middle = left + (right - left) / 2;
        int value = data[middle].durationMs();
        int end = middle;
        while (end < right && data[end + 1].durationMs() == value) end++;
        int start = middle;
        while (start > left && data[start - 1].durationMs() == value) start--;
        int before = start - 1;
        int pivot = end;
        if (before >= left && Math.abs(before - middle) < Math.abs(end - middle)) {
            pivot = before;
        }
        balancePivot(data, left, pivot - 1);
        balancePivot(data, pivot + 1, right);
        swap(data, pivot, right);
    }

    // Persiapan urutan menaik, tidak dicatat sebagai running time/comparisons.
    private static void mergeSort(Track[] data, Track[] temp, int left, int right) {
        if (right - left < 2) return;
        int middle = left + (right - left) / 2;
        mergeSort(data, temp, left, middle);
        mergeSort(data, temp, middle, right);
        int i = left, j = middle, k = left;
        while (i < middle && j < right) {
            temp[k++] = data[i].durationMs() <= data[j].durationMs() ? data[i++] : data[j++];
        }
        while (i < middle) temp[k++] = data[i++];
        while (j < right) temp[k++] = data[j++];
        for (k = left; k < right; k++) data[k] = temp[k];
    }

    private static void swap(Track[] data, int i, int j) {
        Track temp = data[i];
        data[i] = data[j];
        data[j] = temp;
    }
}
