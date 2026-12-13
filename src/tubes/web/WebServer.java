package tubes.web;

import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpServer;
import java.io.IOException;
import java.io.OutputStream;
import java.net.InetAddress;
import java.net.InetSocketAddress;
import java.net.URLDecoder;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashMap;
import java.util.Locale;
import java.util.Map;
import java.util.concurrent.Executors;
import tubes.data.DataPreparer.Scenario;
import tubes.model.Song;
import tubes.service.SortService;

/**
 * Server HTTP sederhana (JDK saja, tanpa library tambahan), hanya menerima koneksi dari localhost.
 *
 *   GET /api/info                                         -> info dataset, daftar algoritma & skenario
 *   GET /api/sort?algo=..&n=..&scenario=..&bigStack=..    -> jalankan satu pengurutan
 *   GET /...                                              -> file statis dari folder web/
 */
public class WebServer {

    private final SortService service;
    private final int datasetSize;
    private final Path webDir;
    private final Object runLock = new Object();   // pengujian dijalankan satu per satu agar waktu tidak saling mengganggu

    public WebServer(SortService service, int datasetSize, Path webDir) {
        this.service = service;
        this.datasetSize = datasetSize;
        this.webDir = webDir.toAbsolutePath().normalize();
    }

    public void start(int port) throws IOException {
        HttpServer server = HttpServer.create(new InetSocketAddress(InetAddress.getByName("127.0.0.1"), port), 0);
        server.createContext("/api/info", this::handleInfo);
        server.createContext("/api/sort", this::handleSort);
        server.createContext("/", this::handleStatic);
        server.setExecutor(Executors.newFixedThreadPool(4));
        server.start();
    }

    // ---------------------------------------------------------------- API

    private void handleInfo(HttpExchange ex) throws IOException {
        StringBuilder sb = new StringBuilder();
        sb.append("{\"datasetSize\":").append(datasetSize).append(",\"algorithms\":[");
        boolean first = true;
        for (SortService.AlgoInfo a : SortService.algorithms()) {
            if (!first) sb.append(',');
            first = false;
            sb.append("{\"id\":").append(str(a.id())).append(",\"name\":").append(str(a.name())).append('}');
        }
        sb.append("],\"scenarios\":[")
          .append("{\"id\":\"random\",\"label\":\"Acak (average case)\"},")
          .append("{\"id\":\"sorted\",\"label\":\"Sudah terurut naik\"},")
          .append("{\"id\":\"reversed\",\"label\":\"Terurut terbalik (turun)\"}")
          .append("]}");
        sendJson(ex, 200, sb.toString());
    }

    private void handleSort(HttpExchange ex) throws IOException {
        try {
            Map<String, String> q = parseQuery(ex.getRequestURI().getRawQuery());
            String algo = q.get("algo");
            if (algo == null) throw new IllegalArgumentException("Parameter 'algo' wajib diisi");
            int n;
            try {
                n = Integer.parseInt(q.getOrDefault("n", ""));
            } catch (NumberFormatException e) {
                throw new IllegalArgumentException("Parameter 'n' harus berupa bilangan bulat");
            }
            Scenario scenario = Scenario.parse(q.getOrDefault("scenario", "random"));
            boolean bigStack = !"false".equalsIgnoreCase(q.getOrDefault("bigStack", "true"));

            SortService.Result r;
            synchronized (runLock) {
                r = service.run(algo, n, scenario, bigStack);
            }
            sendJson(ex, 200, toJson(r));
        } catch (IllegalArgumentException e) {
            sendJson(ex, 400, "{\"error\":" + str(e.getMessage()) + "}");
        } catch (Exception e) {
            sendJson(ex, 500, "{\"error\":" + str(String.valueOf(e)) + "}");
        }
    }

    private static String toJson(SortService.Result r) {
        StringBuilder sb = new StringBuilder();
        sb.append('{')
          .append("\"algorithm\":").append(str(r.algorithm())).append(',')
          .append("\"n\":").append(r.n()).append(',')
          .append("\"scenario\":").append(str(r.scenario())).append(',')
          .append("\"timeMs\":").append(String.format(Locale.ROOT, "%.4f", r.timeMs())).append(',')
          .append("\"comparisons\":").append(r.comparisons()).append(',')
          .append("\"verified\":").append(r.verified()).append(',')
          .append("\"error\":").append(r.error() == null ? "null" : str(r.error())).append(',')
          .append("\"rows\":[");
        boolean first = true;
        for (Song s : r.rows()) {
            if (!first) sb.append(',');
            first = false;
            sb.append("{\"track\":").append(str(s.getTrackName()))
              .append(",\"artists\":").append(str(s.getArtists()))
              .append(",\"album\":").append(str(s.getAlbumName()))
              .append(",\"durationMs\":").append(s.getDurationMs()).append('}');
        }
        sb.append("]}");
        return sb.toString();
    }

    // ------------------------------------------------------------- static files

    private void handleStatic(HttpExchange ex) throws IOException {
        String path = ex.getRequestURI().getPath();
        if (path.equals("/")) path = "/index.html";
        Path file = webDir.resolve(path.substring(1)).normalize();
        if (!file.startsWith(webDir) || !Files.isRegularFile(file)) {
            byte[] msg = "404 Not Found".getBytes(StandardCharsets.UTF_8);
            ex.getResponseHeaders().set("Content-Type", "text/plain; charset=utf-8");
            ex.sendResponseHeaders(404, msg.length);
            try (OutputStream os = ex.getResponseBody()) { os.write(msg); }
            return;
        }
        byte[] body = Files.readAllBytes(file);
        ex.getResponseHeaders().set("Content-Type", contentType(file.getFileName().toString()));
        ex.sendResponseHeaders(200, body.length);
        try (OutputStream os = ex.getResponseBody()) { os.write(body); }
    }

    private static String contentType(String name) {
        if (name.endsWith(".html")) return "text/html; charset=utf-8";
        if (name.endsWith(".css")) return "text/css; charset=utf-8";
        if (name.endsWith(".js")) return "application/javascript; charset=utf-8";
        if (name.endsWith(".json")) return "application/json; charset=utf-8";
        if (name.endsWith(".svg")) return "image/svg+xml";
        if (name.endsWith(".png")) return "image/png";
        return "application/octet-stream";
    }

    // ------------------------------------------------------------------ helpers

    private static void sendJson(HttpExchange ex, int status, String json) throws IOException {
        byte[] body = json.getBytes(StandardCharsets.UTF_8);
        ex.getResponseHeaders().set("Content-Type", "application/json; charset=utf-8");
        ex.getResponseHeaders().set("Cache-Control", "no-store");
        ex.sendResponseHeaders(status, body.length);
        try (OutputStream os = ex.getResponseBody()) { os.write(body); }
    }

    private static Map<String, String> parseQuery(String raw) {
        Map<String, String> map = new HashMap<>();
        if (raw == null || raw.isEmpty()) return map;
        for (String pair : raw.split("&")) {
            int eq = pair.indexOf('=');
            String k = eq < 0 ? pair : pair.substring(0, eq);
            String v = eq < 0 ? "" : pair.substring(eq + 1);
            map.put(URLDecoder.decode(k, StandardCharsets.UTF_8), URLDecoder.decode(v, StandardCharsets.UTF_8));
        }
        return map;
    }

    /** Membuat string JSON (dengan tanda kutip) dan meng-escape karakter khusus. */
    private static String str(String s) {
        StringBuilder sb = new StringBuilder(s.length() + 2);
        sb.append('"');
        for (int i = 0; i < s.length(); i++) {
            char c = s.charAt(i);
            switch (c) {
                case '"' -> sb.append("\\\"");
                case '\\' -> sb.append("\\\\");
                case '\n' -> sb.append("\\n");
                case '\r' -> sb.append("\\r");
                case '\t' -> sb.append("\\t");
                default -> {
                    if (c < 0x20) sb.append(String.format("\\u%04x", (int) c));
                    else sb.append(c);
                }
            }
        }
        sb.append('"');
        return sb.toString();
    }
}
