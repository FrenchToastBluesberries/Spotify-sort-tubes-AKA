package data;

import model.Track;
import java.io.*;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.util.*;

/** Membaca CSV sumber; mendukung koma, kutipan, dan baris baru di dalam field. */
public final class CsvDatasetLoader {
    private CsvDatasetLoader() {}

    // Dataset bawaan dan upload menggunakan parser CSV yang sama.
    public static List<Track> load(Path path) throws IOException {
        try (Reader reader = Files.newBufferedReader(path, StandardCharsets.UTF_8)) {
            return load(reader, Integer.MAX_VALUE);
        }
    }

    public static List<Track> load(Reader source, int maxRows) throws IOException {
        List<Track> out = new ArrayList<>();
        try (PushbackReader reader = new PushbackReader(source, 1)) {
            // Hilangkan BOM UTF-8 sebelum memproses header, termasuk header berkutip.
            int first = reader.read();
            if (first != -1 && first != 0xFEFF) reader.unread(first);
            List<String> header = csvRecord(reader);
            if (header == null) throw new IOException("Header CSV tidak ditemukan.");

            Map<String, Integer> cols = new HashMap<>();
            for (int i = 0; i < header.size(); i++) {
                String name = header.get(i).strip().toLowerCase(Locale.ROOT);
                if (!name.isEmpty() && cols.putIfAbsent(name, i) != null)
                    throw new IOException("Kolom CSV duplikat: " + name);
            }
            if (!cols.containsKey("duration_ms"))
                throw new IOException("Kolom wajib hilang: duration_ms.");

            List<String> row;
            int record = 1;
            while ((row = csvRecord(reader)) != null) {
                record++;
                if (row.size() == 1 && row.get(0).isBlank()) continue;
                if (row.size() != header.size())
                    throw new IOException("Jumlah kolom tidak valid pada record " + record);
                if (out.size() >= maxRows)
                    throw new IOException("Maksimal " + maxRows + " record CSV.");
                try {
                    int ms = Integer.parseInt(row.get(cols.get("duration_ms")).strip());
                    if (ms < 0) throw new NumberFormatException();
                    out.add(new Track(
                            optional(row, cols, "track_id"),
                            optional(row, cols, "track_name"),
                            optional(row, cols, "artists"),
                            optional(row, cols, "track_genre"), ms));
                } catch (NumberFormatException ex) {
                    throw new IOException("duration_ms harus bilangan bulat nonnegatif pada record " + record, ex);
                }
            }
        }
        if (out.isEmpty()) throw new IOException("CSV tidak memiliki record lagu.");
        return out;
    }

    private static String optional(List<String> row, Map<String, Integer> cols, String name) {
        Integer index = cols.get(name);
        return index == null ? "" : row.get(index);
    }

    static List<String> csvRecord(PushbackReader r) throws IOException {
        List<String> fields = new ArrayList<>(); StringBuilder field = new StringBuilder();
        boolean quoted = false, any = false; int c;
        while ((c=r.read())!=-1) {
            any=true;
            if(quoted) {
                if(c=='"') { int next=r.read(); if(next=='"') field.append('"'); else { quoted=false; if(next!=-1) r.unread(next); } }
                else field.append((char)c);
            } else if(c=='"' && field.length()==0) quoted=true;
            else if(c==',') { fields.add(field.toString()); field.setLength(0); }
            else if(c=='\r'||c=='\n') {
                if(c=='\r') { int next=r.read(); if(next!=-1 && next!='\n') r.unread(next); }
                fields.add(field.toString()); return fields;
            } else field.append((char)c);
        }
        if(quoted) throw new IOException("CSV mengandung kutipan tidak ditutup.");
        if(!any) return null;
        fields.add(field.toString()); return fields;
    }

}
