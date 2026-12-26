package model;

/** Satu hasil pengukuran untuk satu implementasi algoritma. */
public record BenchmarkResult(
        String id,
        long comparisons,
        long medianNs,
        long[] times,
        boolean sorted
) {}
