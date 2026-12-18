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
import lalr.core.grammar.Nonterminal;
import lalr.core.grammar.Production;
import lalr.core.grammar.Symbol;

public final class Lr0Automaton {
    private final Grammar grammar;
    private final List<Lr0State> states;
    private final Lr0State startState;

    public Lr0Automaton(Grammar grammar) {
        this.grammar = Objects.requireNonNull(grammar, "grammar");
        Lr0Item startItem = new Lr0Item(grammar.augmentedProduction(), 0);
        TreeSet<Lr0Item> startItems = closure(Set.of(startItem));

        Map<Set<Lr0Item>, Lr0State> index = new HashMap<>();
        List<Lr0State> builtStates = new ArrayList<>();
        Lr0State start = new Lr0State(0, startItems, Set.of(startItem));
        index.put(startItems, start);
        builtStates.add(start);
        Queue<Lr0State> queue = new ArrayDeque<>();
        queue.add(start);

        while (!queue.isEmpty()) {
            Lr0State state = queue.remove();
            for (Symbol symbol : grammar.transitionSymbols()) {
                TreeSet<Lr0Item> kernel = new TreeSet<>();
                for (Lr0Item item : state.items()) {
                    if (symbol.equals(item.nextSymbol())) {
                        kernel.add(item.advance());
                    }
                }
                if (kernel.isEmpty()) {
                    continue;
                }
                TreeSet<Lr0Item> targetItems = closure(kernel);
                Lr0State target = index.get(targetItems);
                if (target == null) {
                    target = new Lr0State(builtStates.size(), targetItems, kernel);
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

    private TreeSet<Lr0Item> closure(Set<Lr0Item> seed) {
        TreeSet<Lr0Item> result = new TreeSet<>(seed);
        ArrayDeque<Lr0Item> queue = new ArrayDeque<>(seed);
        while (!queue.isEmpty()) {
            Lr0Item item = queue.removeFirst();
            Symbol next = item.nextSymbol();
            if (!(next instanceof Nonterminal nonterminal)) {
                continue;
            }
            for (Production production : grammar.productionsFor(nonterminal)) {
                Lr0Item generated = new Lr0Item(production, 0);
                if (result.add(generated)) {
                    queue.addLast(generated);
                }
            }
        }
        return result;
    }

    public Grammar grammar() {
        return grammar;
    }

    public Lr0State startState() {
        return startState;
    }

    public List<Lr0State> states() {
        return states;
    }

    public Lr0State state(int id) {
        return states.get(id);
    }

    public int stateCount() {
        return states.size();
    }
}

