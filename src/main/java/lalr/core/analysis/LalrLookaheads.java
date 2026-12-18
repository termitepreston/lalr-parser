package lalr.core.analysis;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.TreeMap;
import java.util.TreeSet;

import lalr.core.grammar.Grammar;
import lalr.core.grammar.Symbol;
import lalr.core.grammar.SymbolOrder;
import lalr.core.grammar.Terminal;

public final class LalrLookaheads {
    private record EdgeKey(StateItem source, Symbol symbol, StateItem target) {
    }

    private final Map<Integer, Map<Lr0Item, Set<Terminal>>> kernelLookaheads;
    private final Map<Integer, Map<Lr0Item, Set<Terminal>>> allLookaheads;
    private final List<PropagationEdge> propagationEdges;

    public LalrLookaheads(Grammar grammar, Lr0Automaton lr0, FirstFollow firstFollow) {
        Objects.requireNonNull(grammar, "grammar");
        Objects.requireNonNull(lr0, "lr0");
        Objects.requireNonNull(firstFollow, "firstFollow");

        Map<Integer, Map<Lr0Item, TreeSet<Terminal>>> kernels = new LinkedHashMap<>();
        for (Lr0State state : lr0.states()) {
            Map<Lr0Item, TreeSet<Terminal>> byItem = new TreeMap<>();
            for (Lr0Item item : state.kernelItems()) {
                byItem.put(item, new TreeSet<>(SymbolOrder.lookaheadComparator()));
            }
            kernels.put(state.id(), byItem);
        }

        Lr0Item startItem = new Lr0Item(grammar.augmentedProduction(), 0);
        kernels.get(lr0.startState().id()).get(startItem).add(Terminal.END);

        Map<EdgeKey, TreeSet<Terminal>> spontaneous = new HashMap<>();
        Set<EdgeKey> propagating = new HashSet<>();
        Set<EdgeKey> edgeKeys = new HashSet<>();

        for (Lr0State state : lr0.states()) {
            for (Lr0Item kernelItem : state.kernelItems()) {
                TreeSet<Lr1Item> closure = Lr1Closure.closureOf(
                        new Lr1Item(kernelItem, Terminal.DUMMY), grammar, firstFollow);
                for (Lr1Item item : closure) {
                    Symbol next = item.nextSymbol();
                    if (next == null) {
                        continue;
                    }
                    Lr0State targetState = state.transitions().get(next);
                    if (targetState == null) {
                        continue;
                    }
                    StateItem source = new StateItem(state.id(), kernelItem);
                    StateItem target = new StateItem(targetState.id(), item.core().advance());
                    EdgeKey key = new EdgeKey(source, next, target);
                    edgeKeys.add(key);
                    if (item.lookahead().equals(Terminal.DUMMY)) {
                        propagating.add(key);
                    } else {
                        spontaneous.computeIfAbsent(
                                key,
                                ignored -> new TreeSet<>(SymbolOrder.lookaheadComparator()))
                                .add(item.lookahead());
                    }
                }
            }
        }

        for (Map.Entry<EdgeKey, TreeSet<Terminal>> entry : spontaneous.entrySet()) {
            StateItem target = entry.getKey().target();
            kernels.get(target.stateId()).get(target.item()).addAll(entry.getValue());
        }

        Map<Symbol, Integer> symbolRank = new HashMap<>();
        List<Symbol> transitionSymbols = grammar.transitionSymbols();
        for (int i = 0; i < transitionSymbols.size(); i++) {
            symbolRank.put(transitionSymbols.get(i), i);
        }
        Comparator<EdgeKey> edgeKeyComparator = Comparator
                .comparingInt((EdgeKey key) -> key.source().stateId())
                .thenComparing(key -> key.source().item())
                .thenComparingInt(key -> symbolRank.getOrDefault(key.symbol(), Integer.MAX_VALUE))
                .thenComparingInt(key -> key.target().stateId())
                .thenComparing(key -> key.target().item());

        List<EdgeKey> sortedEdgeKeys = new ArrayList<>(edgeKeys);
        sortedEdgeKeys.sort(edgeKeyComparator);

        boolean changed = true;
        while (changed) {
            changed = false;
            for (EdgeKey key : sortedEdgeKeys) {
                if (!propagating.contains(key)) {
                    continue;
                }
                Set<Terminal> sourceSet = kernels.get(key.source().stateId()).get(key.source().item());
                Set<Terminal> targetSet = kernels.get(key.target().stateId()).get(key.target().item());
                if (targetSet.addAll(sourceSet)) {
                    changed = true;
                }
            }
        }

        List<PropagationEdge> edges = new ArrayList<>();
        for (EdgeKey key : sortedEdgeKeys) {
            Set<Terminal> edgeSpontaneous = spontaneous.get(key);
            edges.add(new PropagationEdge(
                    key.source(),
                    key.symbol(),
                    key.target(),
                    edgeSpontaneous == null ? Set.of() : edgeSpontaneous,
                    propagating.contains(key)));
        }
        this.propagationEdges = List.copyOf(edges);
        this.kernelLookaheads = copyLookaheadMap(kernels);
        this.allLookaheads = buildAllLookaheads(grammar, lr0, firstFollow, this.kernelLookaheads);
    }

    private Map<Integer, Map<Lr0Item, Set<Terminal>>> copyLookaheadMap(
            Map<Integer, Map<Lr0Item, TreeSet<Terminal>>> source) {
        Map<Integer, Map<Lr0Item, Set<Terminal>>> result = new LinkedHashMap<>();
        for (Map.Entry<Integer, Map<Lr0Item, TreeSet<Terminal>>> stateEntry : source.entrySet()) {
            Map<Lr0Item, Set<Terminal>> itemMap = new TreeMap<>();
            for (Map.Entry<Lr0Item, TreeSet<Terminal>> itemEntry : stateEntry.getValue().entrySet()) {
                itemMap.put(itemEntry.getKey(), Collections.unmodifiableSet(itemEntry.getValue()));
            }
            result.put(stateEntry.getKey(), Collections.unmodifiableMap(itemMap));
        }
        return Collections.unmodifiableMap(result);
    }

    private Map<Integer, Map<Lr0Item, Set<Terminal>>> buildAllLookaheads(
            Grammar grammar,
            Lr0Automaton lr0,
            FirstFollow firstFollow,
            Map<Integer, Map<Lr0Item, Set<Terminal>>> kernelSets) {
        Map<Integer, Map<Lr0Item, Set<Terminal>>> result = new LinkedHashMap<>();
        for (Lr0State state : lr0.states()) {
            Map<Lr0Item, TreeSet<Terminal>> byItem = new TreeMap<>();
            for (Lr0Item item : state.items()) {
                byItem.put(item, new TreeSet<>(SymbolOrder.lookaheadComparator()));
            }
            TreeSet<Lr1Item> seeds = new TreeSet<>();
            Map<Lr0Item, Set<Terminal>> kernelSet = kernelSets.get(state.id());
            for (Lr0Item kernelItem : state.kernelItems()) {
                for (Terminal lookahead : kernelSet.get(kernelItem)) {
                    seeds.add(new Lr1Item(kernelItem, lookahead));
                }
            }
            if (!seeds.isEmpty()) {
                TreeSet<Lr1Item> closure = Lr1Closure.closure(seeds, grammar, firstFollow);
                for (Lr1Item item : closure) {
                    byItem.get(item.core()).add(item.lookahead());
                }
            }
            Map<Lr0Item, Set<Terminal>> itemMap = new TreeMap<>();
            for (Map.Entry<Lr0Item, TreeSet<Terminal>> entry : byItem.entrySet()) {
                itemMap.put(entry.getKey(), Collections.unmodifiableSet(entry.getValue()));
            }
            result.put(state.id(), Collections.unmodifiableMap(itemMap));
        }
        return Collections.unmodifiableMap(result);
    }

    public Map<Integer, Map<Lr0Item, Set<Terminal>>> kernelLookaheads() {
        return kernelLookaheads;
    }

    public Map<Integer, Map<Lr0Item, Set<Terminal>>> allLookaheads() {
        return allLookaheads;
    }

    public List<PropagationEdge> propagationEdges() {
        return propagationEdges;
    }

    public Set<Terminal> kernelLookaheadSet(int stateId, Lr0Item item) {
        return kernelLookaheads.getOrDefault(stateId, Map.of()).getOrDefault(item, Set.of());
    }

    public Set<Terminal> allLookaheadSet(int stateId, Lr0Item item) {
        return allLookaheads.getOrDefault(stateId, Map.of()).getOrDefault(item, Set.of());
    }
}
