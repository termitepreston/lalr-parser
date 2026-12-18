package lalr.core.analysis;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Queue;
import java.util.Set;
import java.util.TreeSet;

import lalr.core.grammar.Grammar;
import lalr.core.grammar.Symbol;
import lalr.core.grammar.Terminal;

public final class Lr1Automaton {
    private final Grammar grammar;
    private final List<Lr1State> states;
    private final Lr1State startState;

    public Lr1Automaton(Grammar grammar, FirstFollow firstFollow) {
        this.grammar = Objects.requireNonNull(grammar, "grammar");
        Objects.requireNonNull(firstFollow, "firstFollow");

        Lr1Item startItem = new Lr1Item(
                new Lr0Item(grammar.augmentedProduction(), 0),
                Terminal.END);
        TreeSet<Lr1Item> startItems = Lr1Closure.closure(Set.of(startItem), grammar, firstFollow);

        Map<Set<Lr1Item>, Lr1State> index = new HashMap<>();
        List<Lr1State> builtStates = new ArrayList<>();
        Lr1State start = new Lr1State(0, startItems);
        index.put(startItems, start);
        builtStates.add(start);
        Queue<Lr1State> queue = new ArrayDeque<>();
        queue.add(start);

        while (!queue.isEmpty()) {
            Lr1State state = queue.remove();
            for (Symbol symbol : grammar.transitionSymbols()) {
                TreeSet<Lr1Item> kernel = new TreeSet<>();
                for (Lr1Item item : state.items()) {
                    if (symbol.equals(item.nextSymbol())) {
                        kernel.add(item.advance());
                    }
                }
                if (kernel.isEmpty()) {
                    continue;
                }
                TreeSet<Lr1Item> targetItems = Lr1Closure.closure(kernel, grammar, firstFollow);
                Lr1State target = index.get(targetItems);
                if (target == null) {
                    target = new Lr1State(builtStates.size(), targetItems);
                    index.put(targetItems, target);
                    builtStates.add(target);
                    queue.add(target);
                }
                state.addTransition(symbol, target);
            }
        }

        this.states = Collections.unmodifiableList(new ArrayList<>(builtStates));
        this.startState = start;
    }

    public Grammar grammar() {
        return grammar;
    }

    public Lr1State startState() {
        return startState;
    }

    public List<Lr1State> states() {
        return states;
    }

    public Lr1State state(int id) {
        return states.get(id);
    }

    public int stateCount() {
        return states.size();
    }
}
