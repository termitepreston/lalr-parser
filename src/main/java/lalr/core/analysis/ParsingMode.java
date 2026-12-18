package lalr.core.analysis;

public enum ParsingMode {
    SLR("SLR(1)"),
    LALR("LALR(1)"),
    CLR("CLR(1)");

    private final String label;

    ParsingMode(String label) {
        this.label = label;
    }

    public String label() {
        return label;
    }

    @Override
    public String toString() {
        return label;
    }
}

