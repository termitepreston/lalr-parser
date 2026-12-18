package lalr.core.analysis;

import java.util.Collections;
import java.util.Objects;
import java.util.Set;
import java.util.TreeSet;

import lalr.core.grammar.Symbol;
import lalr.core.grammar.SymbolOrder;
import lalr.core.grammar.Terminal;

public record PropagationEdge(
        StateItem source,
        Symbol symbol,
        StateItem target,
        Set<Terminal> spontaneousLookaheads,
        boolean propagates) {
    public PropagationEdge {
        Objects.requireNonNull(source, "source");
        Objects.requireNonNull(symbol, "symbol");
        Objects.requireNonNull(target, "target");
        Objects.requireNonNull(spontaneousLookaheads, "spontaneousLookaheads");
        TreeSet<Terminal> sorted = new TreeSet<>(SymbolOrder.lookaheadComparator());
        sorted.addAll(spontaneousLookaheads);
        spontaneousLookaheads = Collections.unmodifiableSet(sorted);
    }
}

