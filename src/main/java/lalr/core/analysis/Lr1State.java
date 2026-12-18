package lalr.core.analysis;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.TreeSet;

import lalr.core.grammar.Symbol;

public final class Lr1State {
    private final int id;
    private final Set<Lr1Item> items;
    private final Map<Symbol, Lr1State> transitions = new LinkedHashMap<>();

    Lr1State(int id, Set<Lr1Item> items) {
        this.id = id;
        this.items = Collections.unmodifiableSet(Objects.requireNonNull(items, "items"));
    }

    public int id() {
        return id;
    }

    public Set<Lr1Item> items() {
        return items;
    }

    public Map<Symbol, Lr1State> transitions() {
        return Collections.unmodifiableMap(transitions);
    }

    /** The LR(0) core of this state: its items with lookaheads removed. */
    public Set<Lr0Item> coreItems() {
        TreeSet<Lr0Item> core = new TreeSet<>();
        for (Lr1Item item : items) {
            core.add(item.core());
        }
        return Collections.unmodifiableSet(core);
    }

    void addTransition(Symbol symbol, Lr1State target) {
        transitions.put(symbol, target);
    }
}

