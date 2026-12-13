package tubes.data;

import java.io.BufferedReader;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import tubes.model.Song;

/**
 * Membaca CSV Spotify Tracks Dataset menjadi Song[].
 * Kolom dicari lewat nama header (kolom pertama dataset adalah indeks tanpa nama).
 * Baris dibuang kalau judul/artis/album kosong atau durasi tidak valid (<= 0).
 */
public class DatasetLoader {

    public record LoadResult(Song[] songs, int totalRows, int skippedRows) {}

    public static LoadResult load(Path csv) throws IOException {
        List<Song> list = new ArrayList<>();
        int total = 0;
        int skipped = 0;

        try (BufferedReader br = Files.newBufferedReader(csv, StandardCharsets.UTF_8)) {
            String headerLine = br.readLine();
            if (headerLine == null) throw new IOException("File CSV kosong: " + csv);
            List<String> header = parseLine(headerLine);
            int iName = indexOf(header, "track_name");
            int iArtist = indexOf(header, "artists");
            int iAlbum = indexOf(header, "album_name");
            int iDur = indexOf(header, "duration_ms");
            int maxIdx = Math.max(Math.max(iName, iArtist), Math.max(iAlbum, iDur));

            String line;
            while ((line = br.readLine()) != null) {
                if (line.isBlank()) continue;
                total++;
                List<String> f = parseLine(line);
                if (f.size() <= maxIdx) { skipped++; continue; }

                String name = f.get(iName).trim();
                String artist = f.get(iArtist).trim();
                String album = f.get(iAlbum).trim();
                if (name.isEmpty() || artist.isEmpty() || album.isEmpty()) { skipped++; continue; }

                int dur;
                try {
                    dur = Integer.parseInt(f.get(iDur).trim());
                } catch (NumberFormatException e) {
                    skipped++;
                    continue;
                }
                if (dur <= 0) { skipped++; continue; }

                list.add(new Song(name, artist, album, dur));
            }
        }
        return new LoadResult(list.toArray(new Song[0]), total, skipped);
    }

    private static int indexOf(List<String> header, String col) throws IOException {
        int i = header.indexOf(col);
        if (i < 0) throw new IOException("Kolom '" + col + "' tidak ditemukan di header CSV");
        return i;
    }

    /** Parser satu baris CSV sederhana yang menangani tanda kutip dan koma di dalam kutip. */
    static List<String> parseLine(String s) {
        List<String> out = new ArrayList<>();
        StringBuilder sb = new StringBuilder();
        boolean inQuotes = false;
        for (int i = 0; i < s.length(); i++) {
            char c = s.charAt(i);
            if (c == '"') {
                if (inQuotes && i + 1 < s.length() && s.charAt(i + 1) == '"') {
                    sb.append('"');
                    i++;
                } else {
                    inQuotes = !inQuotes;
                }
            } else if (c == ',' && !inQuotes) {
                out.add(sb.toString());
                sb.setLength(0);
            } else {
                sb.append(c);
            }
        }
        out.add(sb.toString());
        return out;
    }
}
