package lalr.core.grammar;

/** A 1-based source location; line 0 means that no source location applies. */
public record SourceLocation(int line, int column) {
    public static final SourceLocation NONE = new SourceLocation(0, 0);

    public SourceLocation {
        if (line < 0 || column < 0) {
            throw new IllegalArgumentException("Source location must not be negative");
        }
    }

    public boolean isPresent() {
        return line > 0;
    }

    public static SourceLocation at(int line, int column) {
        return new SourceLocation(line, column);
    }
}

