package lalr.core.analysis;

import java.util.Objects;

import lalr.core.grammar.Symbol;
import lalr.core.grammar.SymbolOrder;
import lalr.core.grammar.Terminal;

public record Lr1Item(Lr0Item core, Terminal lookahead) implements Comparable<Lr1Item> {
    public Lr1Item {
        Objects.requireNonNull(core, "core");
        Objects.requireNonNull(lookahead, "lookahead");
    }

    public boolean isComplete() {
        return core.isComplete();
    }

    public Symbol nextSymbol() {
        return core.nextSymbol();
    }

    public Lr1Item advance() {
        return new Lr1Item(core.advance(), lookahead);
    }

    public String display() {
        return "[" + core.body() + ", " + lookahead.name() + "]";
    }

    @Override
    public int compareTo(Lr1Item other) {
        int byCore = core.compareTo(other.core);
        if (byCore != 0) {
            return byCore;
        }
        return SymbolOrder.compareLookahead(lookahead, other.lookahead);
    }

    @Override
    public String toString() {
        return display();
    }
}

