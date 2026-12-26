package data;

import model.Track;
import java.util.*;

/** Penyimpanan dataset asli, statistik, dan sampling reproducible. */
public final class Dataset {
    private final List<Track> tracks;
    private final int genreCount;
    private final int minDuration;
    private final int maxDuration;

    public Dataset(List<Track> tracks) {
        if (tracks.isEmpty()) throw new IllegalArgumentException("Dataset kosong.");
        this.tracks = List.copyOf(tracks);
        Set<String> genres = new HashSet<>();
        int min = Integer.MAX_VALUE;
        int max = Integer.MIN_VALUE;
        for (Track track : tracks) {
            if (!track.genre().isBlank()) genres.add(track.genre());
            min = Math.min(min, track.durationMs());
            max = Math.max(max, track.durationMs());
        }
        this.genreCount = genres.size();
        this.minDuration = min;
        this.maxDuration = max;
    }

    public int size() { return tracks.size(); }
    public int genreCount() { return genreCount; }
    public int minDuration() { return minDuration; }
    public int maxDuration() { return maxDuration; }

    /**
     * Mengambil record asli secara acak dengan seed.
     * n <= dataset: sampling tanpa pengembalian (partial Fisher–Yates).
     * n > dataset: bootstrap dengan pengembalian.
     */
    public Track[] sample(int n, long seed) {
        Random random = new Random(seed);
        Track[] data = new Track[n];

        if (n <= tracks.size()) {
            int[] indices = new int[tracks.size()];
            for (int i = 0; i < indices.length; i++) {
                indices[i] = i;
            }

            for (int i = 0; i < n; i++) {
                int j = i + random.nextInt(indices.length - i);
                int temp = indices[i];
                indices[i] = indices[j];
                indices[j] = temp;
                data[i] = tracks.get(indices[i]);
            }
        } else {
            // Bootstrap: record yang sama dapat terambil lebih dari sekali.
            for (int i = 0; i < n; i++) {
                data[i] = tracks.get(random.nextInt(tracks.size()));
            }
        }
        return data;
    }
}
