package tubes.sort;

import tubes.model.Song;

public interface SortStrategy {
    String getName();
    void sort(Song[] data);
    long getComparisons();
}
