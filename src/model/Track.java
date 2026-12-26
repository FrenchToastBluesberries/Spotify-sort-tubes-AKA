package model;

/** Satu record lagu; durationMs adalah kunci pengurutan. */
public record Track(
        String id,
        String title,
        String artist,
        String genre,
        int durationMs
) {}
