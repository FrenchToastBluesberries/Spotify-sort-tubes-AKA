package web;

import com.sun.net.httpserver.HttpExchange;
import data.CsvDatasetLoader;
import data.Dataset;
import data.DatasetStore;
import java.io.*;
import java.nio.charset.StandardCharsets;
import java.nio.charset.CharacterCodingException;
import java.util.Locale;
import static web.HttpUtils.*;

/** Endpoint metadata dan upload CSV; tidak berisi logika pengukuran sorting. */
public final class DatasetController {
    public static final int MAX_BYTES = 30 * 1024 * 1024;
    public static final int MAX_ROWS = 250000;
    private final DatasetStore store;

    public DatasetController(DatasetStore store) {
        this.store = store;
    }

    public void meta(HttpExchange e) throws IOException {
        if (get(e)) sendMeta(e, store.active());
    }

    public void upload(HttpExchange e) throws IOException {
        if (!post(e, "text/csv")) return;
        String name = query(e.getRequestURI().getRawQuery()).getOrDefault("name", "upload.csv");
        if (name.isBlank() || name.length() > 255 || !name.toLowerCase(Locale.ROOT).endsWith(".csv")
                || name.chars().anyMatch(c -> c < 32 || c == 127)) {
            json(e, 400, "{\"error\":\"Nama file CSV tidak valid.\"}");
            return;
        }

        try {
            byte[] bytes;
            try (InputStream body = e.getRequestBody()) {
                bytes = body.readNBytes(MAX_BYTES + 1);
            }
            if (bytes.length > MAX_BYTES) {
                json(e, 413, "{\"error\":\"Ukuran file melebihi 30 MB.\"}");
                return;
            }

            // Decoder melaporkan UTF-8 invalid dan tidak menggantinya diam-diam.
            Reader reader = new InputStreamReader(new ByteArrayInputStream(bytes),
                    StandardCharsets.UTF_8.newDecoder());
            Dataset uploaded = new Dataset(CsvDatasetLoader.load(reader, MAX_ROWS));
            sendMeta(e, store.useUpload(uploaded, name));
        } catch (CharacterCodingException ex) {
            json(e, 400, "{\"error\":\"Gunakan CSV ber-encoding UTF-8.\"}");
        } catch (IllegalArgumentException | IOException ex) {
            json(e, 400, "{\"error\":" + quote(ex.getMessage() == null ? "CSV tidak valid." : ex.getMessage()) + "}");
        }
    }

    public void reset(HttpExchange e) throws IOException {
        if (!post(e, "application/json")) return;
        try (InputStream body = e.getRequestBody()) {
            if (body.readNBytes(1025).length > 1024) {
                json(e, 413, "{\"error\":\"Request terlalu besar.\"}");
                return;
            }
        }
        sendMeta(e, store.reset());
    }

    private static boolean post(HttpExchange e, String contentType) throws IOException {
        if (!e.getRequestMethod().equals("POST")) {
            json(e, 405, "{\"error\":\"Gunakan metode POST.\"}");
            return false;
        }
        String header = e.getRequestHeaders().getFirst("Content-Type");
        if (header == null || !header.split(";", 2)[0].strip().equalsIgnoreCase(contentType)) {
            json(e, 415, "{\"error\":\"Content-Type tidak didukung.\"}");
            return false;
        }
        return true;
    }

    private static void sendMeta(HttpExchange e, DatasetStore.Source source) throws IOException {
        Dataset dataset = source.dataset();
        int previewSize = Math.min(dataset.size(), 10);
        json(e, 200, "{\"rows\":" + dataset.size()
                + ",\"genres\":" + dataset.genreCount()
                + ",\"minDuration\":" + dataset.minDuration()
                + ",\"maxDuration\":" + dataset.maxDuration()
                + ",\"java\":" + quote(System.getProperty("java.version"))
                + ",\"sourceName\":" + quote(source.name())
                + ",\"uploaded\":" + source.uploaded()
                + ",\"revision\":" + source.revision()
                + ",\"preview\":" + rows(dataset.sample(previewSize, 42), previewSize) + "}");
    }
}
