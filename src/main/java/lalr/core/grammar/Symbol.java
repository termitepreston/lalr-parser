package lalr.core.grammar;

/** A grammar symbol: either a {@link Terminal} or a {@link Nonterminal}. */
public sealed interface Symbol permits Terminal, Nonterminal {
    String name();

    default boolean isTerminal() {
        return this instanceof Terminal;
    }

    default boolean isNonterminal() {
        return this instanceof Nonterminal;
    }
}

