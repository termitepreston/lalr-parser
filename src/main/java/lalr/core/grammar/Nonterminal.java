package lalr.core.grammar;

import java.util.Objects;

public record Nonterminal(String name) implements Symbol {
    public Nonterminal {
        Objects.requireNonNull(name, "name");
        if (name.isEmpty()) {
            throw new IllegalArgumentException("A nonterminal name must not be empty");
        }
    }

    @Override
    public String toString() {
        return name;
    }
}

