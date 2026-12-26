package benchmark;

import model.Track;
import java.util.*;

/** Validasi hasil sorting, tidak dijalankan di dalam timer. */
public final class SortValidator {
    private SortValidator() {}

    public static boolean isSorted(Track[] a) {
        for(int i=1;i<a.length;i++) if(a[i-1].durationMs()>a[i].durationMs()) return false;
        return true;
    }

    public static void verifyPermutation(Track[] original, Track[] sorted) {
        Map<Track,Integer> counts=new IdentityHashMap<>();
        for(Track t:original) counts.merge(t,1,Integer::sum);
        for(Track t:sorted) {
            Integer count=counts.get(t);
            if(count==null||count==0) throw new IllegalStateException("Data berubah selama pengurutan.");
            if(count==1) counts.remove(t); else counts.put(t,count-1);
        }
        if(!counts.isEmpty()) throw new IllegalStateException("Data hilang selama pengurutan.");
    }
}
