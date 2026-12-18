package lalr.core.analysis;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.TreeSet;

import lalr.core.grammar.Grammar;
import lalr.core.grammar.Nonterminal;
import lalr.core.grammar.Production;
import lalr.core.grammar.Symbol;
import lalr.core.grammar.SymbolOrder;
import lalr.core.grammar.Terminal;

public final class FirstFollow {
    public record FirstSet(Set<Terminal> terminals, boolean nullable) {
        public FirstSet {
            Objects.requireNonNull(terminals, "terminals");
            TreeSet<Terminal> sorted = new TreeSet<>(SymbolOrder.lookaheadComparator());
            sorted.addAll(terminals);
            terminals = Collections.unmodifiableSet(sorted);
        }
    }

    private final Grammar grammar;
    private final Set<Nonterminal> nullable = new HashSet<>();
    private final Map<Nonterminal, Set<Terminal>> first = new LinkedHashMap<>();
    private final Map<Nonterminal, Set<Terminal>> follow = new LinkedHashMap<>();

    public FirstFollow(Grammar grammar) {
        this.grammar = Objects.requireNonNull(grammar, "grammar");
        computeNullable();
        initializeEmptyMaps();
        computeFirst();
        computeFollow();
    }

    private void computeNullable() {
        boolean changed = true;
        while (changed) {
            changed = false;
            for (Production production : grammar.productions()) {
                if (nullable.contains(production.lhs())) {
                    continue;
                }
                boolean allNullable = true;
                for (Symbol symbol : production.rhs()) {
                    if (symbol instanceof Terminal) {
                        allNullable = false;
                        break;
                    }
                    Nonterminal nonterminal = (Nonterminal) symbol;
                    if (!nullable.contains(nonterminal)) {
                        allNullable = false;
                        break;
                    }
                }
                if (allNullable) {
                    nullable.add(production.lhs());
                    changed = true;
                }
            }
        }
    }

    private void initializeEmptyMaps() {
        for (Nonterminal nonterminal : grammar.nonterminals()) {
            first.put(nonterminal, new TreeSet<>(SymbolOrder.lookaheadComparator()));
            follow.put(nonterminal, new TreeSet<>(SymbolOrder.lookaheadComparator()));
        }
    }

    private void computeFirst() {
        boolean changed = true;
        while (changed) {
            changed = false;
            for (Production production : grammar.productions()) {
                Set<Terminal> destination = first.get(production.lhs());
                for (Symbol symbol : production.rhs()) {
                    if (symbol instanceof Terminal terminal) {
                        changed |= destination.add(terminal);
                        break;
                    }
                    Nonterminal nonterminal = (Nonterminal) symbol;
                    changed |= destination.addAll(first.get(nonterminal));
                    if (!nullable.contains(nonterminal)) {
                        break;
                    }
                }
            }
        }
    }

    private void computeFollow() {
        Set<Terminal> augmentedFollow = follow.get(grammar.augmentedStartSymbol());
        augmentedFollow.add(Terminal.END);
        follow.get(grammar.startSymbol()).add(Terminal.END);

        boolean changed = true;
        while (changed) {
            changed = false;
            for (Production production : grammar.productions()) {
                List<Symbol> rhs = production.rhs();
                for (int i = 0; i < rhs.size(); i++) {
                    if (!(rhs.get(i) instanceof Nonterminal nonterminal)) {
                        continue;
                    }
                    FirstSet suffix = firstOfSequence(rhs.subList(i + 1, rhs.size()));
                    Set<Terminal> destination = follow.get(nonterminal);
                    changed |= destination.addAll(suffix.terminals());
                    if (suffix.nullable()) {
                        changed |= destination.addAll(follow.get(production.lhs()));
                    }
                }
            }
        }
    }

    public boolean isNullable(Nonterminal nonterminal) {
        return nullable.contains(nonterminal);
    }

    public FirstSet firstOfSequence(List<Symbol> sequence) {
        TreeSet<Terminal> terminals = new TreeSet<>(SymbolOrder.lookaheadComparator());
        for (Symbol symbol : sequence) {
            if (symbol instanceof Terminal terminal) {
                terminals.add(terminal);
                return new FirstSet(terminals, false);
            }
            Nonterminal nonterminal = (Nonterminal) symbol;
            terminals.addAll(first.get(nonterminal));
            if (!nullable.contains(nonterminal)) {
                return new FirstSet(terminals, false);
            }
        }
        return new FirstSet(terminals, true);
    }

    public FirstSet firstOfSuffixWithLookahead(List<Symbol> beta, Terminal lookahead) {
        List<Symbol> sequence = new ArrayList<>(beta.size() + 1);
        sequence.addAll(beta);
        sequence.add(lookahead);
        return firstOfSequence(sequence);
    }

    public Set<Terminal> first(Nonterminal nonterminal) {
        return first.get(nonterminal);
    }

    public Set<Terminal> follow(Nonterminal nonterminal) {
        return follow.get(nonterminal);
    }

    public Set<Nonterminal> nullableNonterminals() {
        return Collections.unmodifiableSet(nullable);
    }

    /** FIRST sets for all nonterminals, in grammar reference order. */
    public Map<Nonterminal, Set<Terminal>> firstSets() {
        Map<Nonterminal, Set<Terminal>> result = new LinkedHashMap<>();
        for (Nonterminal nonterminal : grammar.nonterminals()) {
            result.put(nonterminal, Collections.unmodifiableSet(first.get(nonterminal)));
        }
        return Collections.unmodifiableMap(result);
    }

    /** FOLLOW sets for all nonterminals, in grammar reference order. */
    public Map<Nonterminal, Set<Terminal>> followSets() {
        Map<Nonterminal, Set<Terminal>> result = new LinkedHashMap<>();
        for (Nonterminal nonterminal : grammar.nonterminals()) {
            result.put(nonterminal, Collections.unmodifiableSet(follow.get(nonterminal)));
        }
        return Collections.unmodifiableMap(result);
    }
}
