package lalr.core.analysis;

public enum ConflictType {
    SHIFT_REDUCE("shift/reduce"),
    REDUCE_REDUCE("reduce/reduce");

    private final String label;

    ConflictType(String label) {
        this.label = label;
    }

    public String label() {
        return label;
    }
}

