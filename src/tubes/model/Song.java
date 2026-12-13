package tubes.model;

public class Song {
    private final String trackName;
    private final String artists;
    private final String albumName;
    private final int durationMs;

    public Song(String trackName, String artists, String albumName, int durationMs) {
        this.trackName = trackName;
        this.artists = artists;
        this.albumName = albumName;
        this.durationMs = durationMs;
    }

    public String getTrackName() {
        return trackName;
    }

    public String getArtists() {
        return artists;
    }

    public String getAlbumName() {
        return albumName;
    }

    public int getDurationMs() {
        return durationMs;
    }
}
