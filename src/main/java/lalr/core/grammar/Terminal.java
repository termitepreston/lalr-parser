package lalr.core.grammar;

import java.util.Objects;

/** A terminal token spelling. */
public record Terminal(String name) implements Symbol {
    /** The end-of-input marker. It is never a grammar terminal. */
    public static final Terminal END = new Terminal("$");

    /** The propagation-only dummy lookahead. It is never a grammar terminal. */
    public static final Terminal DUMMY = new Terminal("#");

    public Terminal {
        Objects.requireNonNull(name, "name");
        if (name.isEmpty()) {
            throw new IllegalArgumentException("A terminal name must not be empty");
        }
    }

    public boolean isEnd() {
        return name.equals("$");
    }

    @Override
    public String toString() {
        return name;
    }
}

