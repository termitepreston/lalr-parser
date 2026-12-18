package lalr.core.grammar;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

public final class Grammar {
    private final Nonterminal startSymbol;
    private final Nonterminal augmentedStartSymbol;
    private final List<Production> productions;
    private final List<Production> sourceProductions;
    private final List<Nonterminal> originalNonterminals;
    private final List<Nonterminal> nonterminals;
    private final List<Terminal> terminals;
    private final List<Symbol> transitionSymbols;
    private final List<Terminal> actionTerminals;
    private final Map<String, Terminal> terminalsByName;
    private final Map<String, Nonterminal> nonterminalsByName;
    private final Map<Nonterminal, List<Production>> productionsByLhs;

    public Grammar(
            Nonterminal startSymbol,
            Nonterminal augmentedStartSymbol,
            List<Production> productions,
            List<Nonterminal> originalNonterminals,
            List<Terminal> terminals) {
        this.startSymbol = Objects.requireNonNull(startSymbol, "startSymbol");
        this.augmentedStartSymbol = Objects.requireNonNull(augmentedStartSymbol, "augmentedStartSymbol");
        this.productions = List.copyOf(Objects.requireNonNull(productions, "productions"));
        if (this.productions.isEmpty() || this.productions.get(0).number() != 0) {
            throw new IllegalArgumentException("Production 0 must be present as the augmented production");
        }
        for (int i = 0; i < this.productions.size(); i++) {
            if (this.productions.get(i).number() != i) {
                throw new IllegalArgumentException("Production numbers must be contiguous from 0");
            }
        }
        this.sourceProductions = List.copyOf(this.productions.subList(1, this.productions.size()));
        this.originalNonterminals = List.copyOf(Objects.requireNonNull(originalNonterminals, "originalNonterminals"));

        List<Terminal> sortedTerminals = new ArrayList<>(Objects.requireNonNull(terminals, "terminals"));
        sortedTerminals.sort(SymbolOrder.terminalComparator());
        this.terminals = List.copyOf(sortedTerminals);

        List<Nonterminal> allNonterminals = new ArrayList<>();
        allNonterminals.add(augmentedStartSymbol);
        allNonterminals.addAll(this.originalNonterminals);
        this.nonterminals = List.copyOf(allNonterminals);

        Map<String, Terminal> terminalMap = new LinkedHashMap<>();
        for (Terminal terminal : this.terminals) {
            terminalMap.put(terminal.name(), terminal);
        }
        this.terminalsByName = Collections.unmodifiableMap(terminalMap);

        Map<String, Nonterminal> nonterminalMap = new LinkedHashMap<>();
        for (Nonterminal nonterminal : this.nonterminals) {
            nonterminalMap.put(nonterminal.name(), nonterminal);
        }
        this.nonterminalsByName = Collections.unmodifiableMap(nonterminalMap);

        Map<Nonterminal, List<Production>> byLhs = new LinkedHashMap<>();
        for (Production production : this.productions) {
            byLhs.computeIfAbsent(production.lhs(), ignored -> new ArrayList<>()).add(production);
        }
        Map<Nonterminal, List<Production>> immutableByLhs = new LinkedHashMap<>();
        for (Map.Entry<Nonterminal, List<Production>> entry : byLhs.entrySet()) {
            immutableByLhs.put(entry.getKey(), List.copyOf(entry.getValue()));
        }
        this.productionsByLhs = Collections.unmodifiableMap(immutableByLhs);

        List<Symbol> symbols = new ArrayList<>();
        symbols.addAll(this.terminals);
        symbols.addAll(this.nonterminals);
        this.transitionSymbols = List.copyOf(symbols);

        List<Terminal> action = new ArrayList<>(this.terminals);
        action.add(Terminal.END);
        this.actionTerminals = List.copyOf(action);
    }

    public Nonterminal startSymbol() {
        return startSymbol;
    }

    public Nonterminal augmentedStartSymbol() {
        return augmentedStartSymbol;
    }

    /** All productions, including the augmented production at index 0. */
    public List<Production> productions() {
        return productions;
    }

    /** Source productions, numbered 1..n. */
    public List<Production> sourceProductions() {
        return sourceProductions;
    }

    public Production augmentedProduction() {
        return productions.get(0);
    }

    public Production production(int number) {
        return productions.get(number);
    }

    /** The original (non-synthetic) nonterminals in first-LHS-appearance order. */
    public List<Nonterminal> originalNonterminals() {
        return originalNonterminals;
    }

    /** Reference nonterminal order: augmented start first, then originals. */
    public List<Nonterminal> nonterminals() {
        return nonterminals;
    }

    /** Grammar terminals only, sorted by code point; no END or DUMMY. */
    public List<Terminal> terminals() {
        return terminals;
    }

    /** Terminals sorted, then nonterminals in reference order. */
    public List<Symbol> transitionSymbols() {
        return transitionSymbols;
    }

    /** ACTION columns: grammar terminals sorted, then END. */
    public List<Terminal> actionTerminals() {
        return actionTerminals;
    }

    public Terminal terminal(String name) {
        return terminalsByName.get(name);
    }

    public Nonterminal nonterminal(String name) {
        return nonterminalsByName.get(name);
    }

    public boolean isTerminalName(String name) {
        return terminalsByName.containsKey(name);
    }

    public List<Production> productionsFor(Nonterminal nonterminal) {
        return productionsByLhs.getOrDefault(nonterminal, List.of());
    }

    @Override
    public String toString() {
        StringBuilder builder = new StringBuilder();
        for (Production production : sourceProductions) {
            builder.append(production.display()).append('\n');
        }
        return builder.toString();
    }
}
