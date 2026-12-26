import com.sun.net.httpserver.HttpServer;
import data.CsvDatasetLoader;
import data.Dataset;
import data.DatasetStore;
import tests.SortingSelfTest;
import web.BenchmarkController;
import web.DatasetController;
import web.StaticFileHandler;
import java.net.InetSocketAddress;
import java.nio.file.Path;
import java.util.Locale;
import java.util.concurrent.Executors;

/** Entry point: memuat dataset, menghubungkan endpoint, dan menjalankan server. */
public final class SortLab {
    public static void main(String[] args) throws Exception {
        long start = System.nanoTime();
        Path root = Path.of(System.getProperty("sortlab.root", "."))
                        .toAbsolutePath().normalize();
        Dataset dataset = new Dataset(CsvDatasetLoader.load(root.resolve("data/dataset.csv")));

        if (args.length > 0 && args[0].equals("--test")) {
            SortingSelfTest.run(dataset);
            return;
        }

        int port = args.length > 0 ? Integer.parseInt(args[0]) : 8080;
        DatasetStore store = new DatasetStore(dataset);
        DatasetController datasetController = new DatasetController(store);
        BenchmarkController controller = new BenchmarkController(store);
        HttpServer server = HttpServer.create(new InetSocketAddress("127.0.0.1", port), 0);

        server.createContext("/api/meta", datasetController::meta);
        server.createContext("/api/dataset/upload", datasetController::upload);
        server.createContext("/api/dataset/reset", datasetController::reset);
        server.createContext("/api/benchmark", controller::benchmark);
        server.createContext("/", new StaticFileHandler(root));
        // Satu worker mencegah benchmark bersaing dengan benchmark lain.
        server.setExecutor(Executors.newSingleThreadExecutor());
        server.start();

        System.out.printf(Locale.ROOT,
                "SortLab — %,d track dimuat dalam %.1f ms%nBuka http://localhost:%d%n",
                dataset.size(), (System.nanoTime() - start) / 1e6, port);
    }
}
