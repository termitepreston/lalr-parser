package lalr.core.analysis;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Objects;
import java.util.Set;

import lalr.core.grammar.Symbol;

public final class Lr0State {
    private final int id;
    private final Set<Lr0Item> items;
    private final Set<Lr0Item> kernelItems;
    private final Map<Symbol, Lr0State> transitions = new LinkedHashMap<>();

    Lr0State(int id, Set<Lr0Item> items, Set<Lr0Item> kernelItems) {
        this.id = id;
        this.items = Collections.unmodifiableSet(items);
        this.kernelItems = Collections.unmodifiableSet(Objects.requireNonNull(kernelItems, "kernelItems"));
    }

    public int id() {
        return id;
    }

    public Set<Lr0Item> items() {
        return items;
    }

    public Set<Lr0Item> kernelItems() {
        return kernelItems;
    }

    public Map<Symbol, Lr0State> transitions() {
        return Collections.unmodifiableMap(transitions);
    }

    void addTransition(Symbol symbol, Lr0State target) {
        transitions.put(symbol, target);
    }
}

