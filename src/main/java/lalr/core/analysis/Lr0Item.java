package lalr.core.analysis;

import java.util.Objects;

import lalr.core.grammar.Production;
import lalr.core.grammar.Symbol;

public record Lr0Item(Production production, int dot) implements Comparable<Lr0Item> {
    public Lr0Item {
        Objects.requireNonNull(production, "production");
        if (dot < 0 || dot > production.rhs().size()) {
            throw new IllegalArgumentException("Dot position out of range: " + dot);
        }
    }

    public boolean isComplete() {
        return dot == production.rhs().size();
    }

    public Symbol nextSymbol() {
        return isComplete() ? null : production.rhs().get(dot);
    }

    public Lr0Item advance() {
        if (isComplete()) {
            throw new IllegalStateException("Cannot advance a complete item");
        }
        return new Lr0Item(production, dot + 1);
    }

    /** Display without enclosing brackets, e.g. {@code S → L • = R}. */
    public String body() {
        StringBuilder builder = new StringBuilder(production.lhs().name()).append(" →");
        for (int i = 0; i <= production.rhs().size(); i++) {
            if (i == dot) {
                builder.append(" •");
            }
            if (i < production.rhs().size()) {
                builder.append(' ').append(production.rhs().get(i).name());
            }
        }
        return builder.toString();
    }

    /** Bracketed display form, e.g. {@code [S → L • = R]}. */
    public String display() {
        return "[" + body() + "]";
    }

    @Override
    public int compareTo(Lr0Item other) {
        int byProduction = Integer.compare(production.number(), other.production.number());
        if (byProduction != 0) {
            return byProduction;
        }
        return Integer.compare(dot, other.dot);
    }

    @Override
    public String toString() {
        return display();
    }
}

