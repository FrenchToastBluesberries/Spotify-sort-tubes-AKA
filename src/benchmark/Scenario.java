package benchmark;

/** Skenario input pengujian, bukan perubahan pada algoritma sorting. */
public enum Scenario {
    BEST("best", "Best Case"),
    WORST("worst", "Worst Case"),
    AVERAGE("average", "Average Case");

    private final String id;
    private final String label;

    Scenario(String id, String label) {
        this.id = id;
        this.label = label;
    }

    public String id() { return id; }
    public String label() { return label; }

    public static Scenario parse(String id) {
        for (Scenario scenario : values()) {
            if (scenario.id.equals(id)) return scenario;
        }
        throw new IllegalArgumentException("Skenario tidak valid. Pilih best, worst, atau average.");
    }

    public String inputOrder(String algorithm) {
        boolean quick = algorithm.equals("quick-rec");
        return switch (this) {
            case AVERAGE -> "Data acak (seed)";
            case BEST -> quick ? "Pivot mendekati median" : "Durasi menaik";
            case WORST -> quick ? "Durasi menaik (pivot maksimum)" : "Durasi menurun";
        };
    }
}
