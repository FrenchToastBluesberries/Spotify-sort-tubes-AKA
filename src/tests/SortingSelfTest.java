package tests;

import benchmark.BenchmarkService;
import benchmark.Scenario;
import benchmark.ScenarioInput;
import benchmark.SortValidator;
import data.Dataset;
import data.CsvDatasetLoader;
import java.io.StringReader;
import java.io.IOException;
import model.*;
import sorting.SortingAlgorithms;

/** Self-test untuk semua algoritma dan data eksperimen. */
public final class SortingSelfTest {
    private SortingSelfTest() {}

    public static void run(Dataset dataset) throws IOException {
        testCsvLoader();
        testScenarios();
        Track x=new Track("x","X","","",5), y=new Track("y","Y","","",2), z=new Track("z","Z","","",5);
        Track[][] cases={new Track[0],new Track[]{x},new Track[]{x,y,z,y},new Track[]{y,x,z},new Track[]{x,x,x},dataset.sample(1000,42)};
        for(Track[] base:cases){
            for(String id:SortingAlgorithms.IDS){
                Track[] a=base.clone(); ComparisonCounter c=new ComparisonCounter(); SortingAlgorithms.sort(id,a,c);
                if(!SortValidator.isSorted(a)) throw new AssertionError(id);
                SortValidator.verifyPermutation(base,a);
                if(id.startsWith("selection")) {
                    long expected=(long)a.length*(a.length-1)/2;
                    if(c.getComparisons()!=expected)throw new AssertionError("Selection comparisons "+c.getComparisons());
                }
                if (id.equals("quick-rec") && base.length == 1000 && c.getComparisons() != 10205)
                    throw new AssertionError("Quick Sort comparison count");
            }
        }
        BenchmarkResult[] results=BenchmarkService.measureAll(SortingAlgorithms.IDS,dataset.sample(20000,42),1);
        for(BenchmarkResult r:results) System.out.printf("%s: %d ns, %d comparisons%n",r.id(),r.medianNs(),r.comparisons());
        Track[] boot=dataset.sample(dataset.size()+1,42);
        if(boot.length!=dataset.size()+1) throw new AssertionError("Bootstrap");
        System.out.println("PASS: semua algoritma, duplikasi, data kosong, hasil terurut, permutasi, jumlah perbandingan, sampling, bootstrap.");
    }


    private static void testCsvLoader() throws IOException {
        var rows = CsvDatasetLoader.load(new StringReader(
                "\uFEFF\"duration_ms\",track_name\r\n1500,\"Song, title\"\r\n500,Short\r\n"), 2);
        if (rows.size() != 2 || !rows.get(0).title().equals("Song, title")
                || rows.get(1).durationMs() != 500)
            throw new AssertionError("CSV parsing");
        var minimal = CsvDatasetLoader.load(new StringReader("duration_ms\n20\n10\n"), 2);
        if (minimal.size() != 2 || minimal.get(0).durationMs() != 20)
            throw new AssertionError("Minimal CSV");
        for (String invalid : new String[]{
                "price\n20\n", "duration_ms\n-1\n", "duration_ms\n",
                "duration_ms\n20\n10\n5\n", "duration_ms,track_name\n30,\"Not closed",
                "duration_ms,duration_ms\n10,20\n"
        }) {
            try {
                CsvDatasetLoader.load(new StringReader(invalid), 2);
                throw new AssertionError("Invalid CSV accepted");
            } catch (IOException expected) {
                // Invalid CSV must be rejected.
            }
        }
        System.out.println("PASS: CSV valid, header BOM, kutipan, kolom opsional dan CSV invalid.");
    }

    private static void testScenarios() {
        String[] ids = SortingAlgorithms.IDS;
        // Untuk nilai unik, best case Quick Sort harus tepat seimbang.
        for (int n = 1; n <= 128; n++) {
            Track[] source = new Track[n];
            for (int i = 0; i < n; i++) {
                source[i] = new Track(String.valueOf(i), "", "", "", n - i);
            }
            for (Scenario scenario : Scenario.values()) {
                Track[][] inputs = ScenarioInput.prepare(source, ids, scenario);
                for (int k = 0; k < ids.length; k++) {
                    SortValidator.verifyPermutation(source, inputs[k]);
                    if (scenario == Scenario.AVERAGE) {
                        for (int i = 0; i < n; i++) if (source[i] != inputs[k][i])
                            throw new AssertionError("Average input changed");
                    }
                    Track[] data = inputs[k].clone();
                    ComparisonCounter counter = new ComparisonCounter();
                    SortingAlgorithms.sort(ids[k], data, counter);
                    if (!SortValidator.isSorted(data)) throw new AssertionError("Scenario sorting");
                    long worst = (long)n * (n - 1) / 2;
                    if (ids[k].equals("selection-iter") && counter.getComparisons() != worst)
                        throw new AssertionError("Selection comparisons");
                    if (ids[k].equals("quick-rec") && scenario == Scenario.WORST
                            && counter.getComparisons() != worst)
                        throw new AssertionError("Quick worst comparisons");
                    if (ids[k].equals("quick-rec") && scenario == Scenario.BEST
                            && counter.getComparisons() != balancedComparisons(n))
                        throw new AssertionError("Quick best partition not balanced n=" + n);
                }
            }
        }
        // Data duplikat dan semua nilai sama tidak boleh hilang atau diubah.
        for (int spread : new int[]{1, 3, 7}) {
            Track[] source = new Track[40];
            for (int i = 0; i < source.length; i++) {
                source[i] = new Track(String.valueOf(i), "", "", "", i % spread);
            }
            for (Scenario scenario : Scenario.values()) {
                Track[][] inputs = ScenarioInput.prepare(source, ids, scenario);
                for (int k = 0; k < ids.length; k++) {
                    SortValidator.verifyPermutation(source, inputs[k]);
                    SortingAlgorithms.sort(ids[k], inputs[k], new ComparisonCounter());
                    if (!SortValidator.isSorted(inputs[k])) throw new AssertionError("Duplicate scenario");
                }
            }
        }
        System.out.println("PASS: best/worst/average, partisi seimbang, duplikat, dan jumlah perbandingan.");
    }

    private static long balancedComparisons(int n) {
        if (n < 2) return 0;
        int left = (n - 1) / 2;
        return n - 1L + balancedComparisons(left) + balancedComparisons(n - 1 - left);
    }
}
