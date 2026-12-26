package web;

import com.sun.net.httpserver.HttpExchange;
import benchmark.BenchmarkService;
import benchmark.Scenario;
import benchmark.ScenarioInput;
import data.Dataset;
import data.DatasetStore;
import model.*;
import sorting.SortingAlgorithms;
import java.io.IOException;
import java.util.*;
import static web.HttpUtils.*;

/** Handler /api/benchmark; tidak berisi algoritma sorting lagu. */
public final class BenchmarkController {
    private static final int MAX_SELECTION = 20000;
    private static final int MAX_QUICK = 250000;
    private final DatasetStore store;

    public BenchmarkController(DatasetStore store) {
        this.store = store;
    }

    public void benchmark(HttpExchange e) throws IOException {
        if(!get(e))return;
        try {
            Map<String,String> q = query(e.getRequestURI().getRawQuery());
            DatasetStore.Source source = store.active();
            Dataset dataset = source.dataset();
            if (q.containsKey("revision") && Long.parseLong(q.get("revision")) != source.revision()) {
                json(e,409,"{\"error\":\"Dataset sudah berubah dari tab lain. Muat ulang halaman.\"}");
                return;
            }
            Scenario scenario = Scenario.parse(q.getOrDefault("scenario","average"));
            String sizeText=q.getOrDefault("sizes","100,500,1000,5000,10000");
            String[] parts=sizeText.split(",",-1);
            if(parts.length<1||parts.length>8) throw new IllegalArgumentException("Gunakan 1–8 ukuran data.");
            String[] ids=q.getOrDefault("algorithms",String.join(",",SortingAlgorithms.IDS)).split(",",-1);
            if(ids.length<1||ids.length>2) throw new IllegalArgumentException("Pilih 1–2 algoritma.");
            Set<String> used=new HashSet<>(); boolean hasSelection=false;
            for(String id:ids){
                boolean known=false; for(String allowed:SortingAlgorithms.IDS) if(allowed.equals(id))known=true;
                if(!known||!used.add(id)) throw new IllegalArgumentException("Pilihan algoritma tidak valid.");
                if(id.startsWith("selection"))hasSelection=true;
            }
            int max=(hasSelection || scenario != Scenario.AVERAGE)?MAX_SELECTION:MAX_QUICK;
            int[] sizes=new int[parts.length]; Set<Integer> unique=new HashSet<>();
            for(int i=0;i<parts.length;i++){
                sizes[i]=Integer.parseInt(parts[i].trim());
                if(sizes[i]<1||sizes[i]>max||!unique.add(sizes[i])) throw new IllegalArgumentException("Ukuran unik harus antara 1 dan "+max+".");
            }
            // Manual insertion sort for the axis labels, not the measured track sorts.
            for(int i=1;i<sizes.length;i++){ int v=sizes[i],j=i-1; while(j>=0&&sizes[j]>v){sizes[j+1]=sizes[j--];}sizes[j+1]=v; }
            int repeats=Integer.parseInt(q.getOrDefault("repeats","3"));
            if(repeats<1||repeats>7)throw new IllegalArgumentException("Pengulangan harus 1–7.");
            long seed=Long.parseLong(q.getOrDefault("seed","42"));
            StringBuilder b=new StringBuilder("{\"sourceName\":").append(quote(source.name())).append(",\"revision\":").append(source.revision()).append(",\"scenario\":").append(quote(scenario.id())).append(",\"scenarioLabel\":").append(quote(scenario.label())).append(",\"seed\":").append(seed).append(",\"repeats\":").append(repeats).append(",\"experiments\":[");
            Track[][] lastInputs=null;
            for(int s=0;s<sizes.length;s++){
                Track[] original=dataset.sample(sizes[s],seed);
                Track[][] inputs=ScenarioInput.prepare(original,ids,scenario);
                lastInputs=inputs;
                if(s>0)b.append(',');
                b.append("{\"size\":").append(sizes[s]).append(",\"sampling\":").append(quote(sizes[s]<=dataset.size()?"sampling":"bootstrap")).append(",\"results\":[");
                BenchmarkResult[] results=BenchmarkService.measureAll(ids,inputs,repeats);
                for(int i=0;i<results.length;i++){
                    BenchmarkResult r=results[i]; if(i>0)b.append(',');
                    b.append("{\"id\":").append(quote(r.id())).append(",\"inputOrder\":").append(quote(scenario.inputOrder(r.id()))).append(",\"comparisons\":").append(r.comparisons())
                     .append(",\"medianNs\":").append(r.medianNs()).append(",\"timesNs\":[");
                    for(int j=0;j<r.times().length;j++){if(j>0)b.append(',');b.append(r.times()[j]);}
                    b.append("],\"sorted\":").append(r.sorted()).append('}');
                }
                b.append("]}");
            }
            // Preview harus menampilkan urutan input sebenarnya untuk setiap algoritma.
            b.append("],\"previewSize\":").append(lastInputs[0].length).append(",\"previews\":[");
            String firstBefore = null, firstAfter = null;
            for (int k = 0; k < ids.length; k++) {
                Track[] previewInput = lastInputs[k];
                Track[] sorted = previewInput.clone();
                SortingAlgorithms.sort(ids[k],sorted,new ComparisonCounter());
                String before = rows(previewInput,20), after = rows(sorted,20);
                if (k == 0) { firstBefore = before; firstAfter = after; }
                else b.append(',');
                b.append("{\"id\":").append(quote(ids[k]))
                 .append(",\"inputOrder\":").append(quote(scenario.inputOrder(ids[k])))
                 .append(",\"before\":").append(before).append(",\"after\":").append(after).append('}');
            }
            b.append("],\"before\":").append(firstBefore).append(",\"after\":").append(firstAfter).append('}');
            json(e,200,b.toString());
        }catch(IllegalArgumentException ex){json(e,400,"{\"error\":"+quote(ex.getMessage()==null?"Parameter tidak valid.":ex.getMessage())+"}");}
        catch(StackOverflowError ex){json(e,422,"{\"error\":\"Stack rekursi penuh. Jalankan server dengan -Xss32m atau kurangi ukuran data.\"}");}
        catch(Exception ex){ex.printStackTrace();json(e,500,"{\"error\":\"Benchmark gagal: "+ "galat internal server.\"}");}
    }
}
