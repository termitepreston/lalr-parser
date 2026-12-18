package lalr.core.grammar;

import java.util.List;
import java.util.Objects;
import java.util.stream.Collectors;

public final class Production {
    private final int number;
    private final Nonterminal lhs;
    private final List<Symbol> rhs;
    private final SourceLocation location;

    public Production(int number, Nonterminal lhs, List<Symbol> rhs, SourceLocation location) {
        if (number < 0) {
            throw new IllegalArgumentException("Production number must not be negative");
        }
        this.number = number;
        this.lhs = Objects.requireNonNull(lhs, "lhs");
        this.rhs = List.copyOf(Objects.requireNonNull(rhs, "rhs"));
        this.location = location == null ? SourceLocation.NONE : location;
    }

    public int number() {
        return number;
    }

    public Nonterminal lhs() {
        return lhs;
    }

    public List<Symbol> rhs() {
        return rhs;
    }

    public SourceLocation location() {
        return location;
    }

    public boolean isAugmented() {
        return number == 0;
    }

    public boolean isEpsilon() {
        return rhs.isEmpty();
    }

    public String rhsText() {
        if (rhs.isEmpty()) {
            return "ε";
        }
        return rhs.stream().map(Symbol::name).collect(Collectors.joining(" "));
    }

    /** Unnumbered display form, e.g. {@code S → L = R}. */
    public String display() {
        return lhs.name() + " → " + rhsText();
    }

    /** Numbered display form, e.g. {@code (1) S → L = R}. */
    public String displayWithNumber() {
        return "(" + number + ") " + display();
    }

    @Override
    public String toString() {
        return displayWithNumber();
    }
}

