package data;

/** Dataset bawaan tidak pernah ditimpa; CSV upload hanya tersimpan di RAM server lokal. */
public final class DatasetStore {
    public record Source(Dataset dataset, String name, boolean uploaded, long revision) {}

    private final Dataset bundled;
    private Source active;
    private long revision = 0;

    public DatasetStore(Dataset bundled) {
        this.bundled = bundled;
        this.active = new Source(bundled, "dataset.csv", false, revision);
    }

    public synchronized Source active() {
        return active;
    }

    public synchronized Source useUpload(Dataset dataset, String name) {
        return active = new Source(dataset, name, true, ++revision);
    }

    public synchronized Source reset() {
        return active = new Source(bundled, "dataset.csv", false, ++revision);
    }
}
