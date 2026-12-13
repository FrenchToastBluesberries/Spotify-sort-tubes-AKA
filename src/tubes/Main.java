package tubes;

import java.nio.file.Path;
import tubes.data.DataPreparer;
import tubes.data.DatasetLoader;
import tubes.service.SortService;
import tubes.web.WebServer;

/**
 * Titik masuk aplikasi.
 * Pemakaian: java -cp out tubes.Main [lokasi-csv] [port]
 * Bawaan   : data/dataset.csv dan port 8080 (dijalankan dari folder proyek).
 */
public class Main {
    public static void main(String[] args) throws Exception {
        Path csv = Path.of(args.length > 0 ? args[0] : "data/dataset.csv");
        int port = args.length > 1 ? Integer.parseInt(args[1]) : 8080;

        long t0 = System.nanoTime();
        DatasetLoader.LoadResult data = DatasetLoader.load(csv);   // dimuat sekali; tidak ikut diukur
        long ms = (System.nanoTime() - t0) / 1_000_000;
        System.out.printf("Dataset dimuat: %d lagu valid (%d baris dibaca, %d dilewati) dalam %d ms%n",
                data.songs().length, data.totalRows(), data.skippedRows(), ms);

        DataPreparer preparer = new DataPreparer(data.songs(), 42);
        WebServer server = new WebServer(new SortService(preparer), preparer.size(), Path.of("web"));
        server.start(port);
        System.out.println("Server berjalan. Buka http://localhost:" + port + "  (Ctrl+C untuk berhenti)");
    }
}
