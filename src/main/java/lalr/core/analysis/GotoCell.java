package lalr.core.analysis;

import java.util.Objects;

import lalr.core.grammar.Nonterminal;

public record GotoCell(int state, Nonterminal nonterminal) {
    public GotoCell {
        if (state < 0) {
            throw new IllegalArgumentException("State id must not be negative");
        }
        Objects.requireNonNull(nonterminal, "nonterminal");
    }
}

