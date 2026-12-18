package lalr.core.analysis;

import java.util.Objects;

import lalr.core.grammar.Terminal;

public record ActionCell(int state, Terminal lookahead) {
    public ActionCell {
        if (state < 0) {
            throw new IllegalArgumentException("State id must not be negative");
        }
        Objects.requireNonNull(lookahead, "lookahead");
    }
}

