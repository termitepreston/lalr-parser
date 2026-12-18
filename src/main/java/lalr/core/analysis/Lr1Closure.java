package lalr.core.analysis;

import java.util.ArrayDeque;
import java.util.Deque;
import java.util.List;
import java.util.Set;
import java.util.TreeSet;

import lalr.core.grammar.Grammar;
import lalr.core.grammar.Nonterminal;
import lalr.core.grammar.Production;
import lalr.core.grammar.Symbol;
import lalr.core.grammar.Terminal;

public final class Lr1Closure {
    private Lr1Closure() {
    }

    public static TreeSet<Lr1Item> closure(Set<Lr1Item> seed, Grammar grammar, FirstFollow firstFollow) {
        TreeSet<Lr1Item> result = new TreeSet<>(seed);
        Deque<Lr1Item> queue = new ArrayDeque<>(seed);
        while (!queue.isEmpty()) {
            Lr1Item item = queue.removeFirst();
            Symbol next = item.nextSymbol();
            if (!(next instanceof Nonterminal nonterminal)) {
                continue;
            }
            List<Symbol> sourceRhs = item.core().production().rhs();
            List<Symbol> beta = sourceRhs.subList(item.core().dot() + 1, sourceRhs.size());
            Set<Terminal> lookaheads = firstFollow
                    .firstOfSuffixWithLookahead(beta, item.lookahead())
                    .terminals();
            for (Production production : grammar.productionsFor(nonterminal)) {
                Lr0Item core = new Lr0Item(production, 0);
                for (Terminal lookahead : lookaheads) {
                    Lr1Item generated = new Lr1Item(core, lookahead);
                    if (result.add(generated)) {
                        queue.addLast(generated);
                    }
                }
            }
        }
        return result;
    }

    public static TreeSet<Lr1Item> closureOf(Lr1Item item, Grammar grammar, FirstFollow firstFollow) {
        return closure(Set.of(item), grammar, firstFollow);
    }
}
