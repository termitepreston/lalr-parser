package lalr.core.analysis;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeSet;

import org.junit.jupiter.api.Test;

import lalr.core.TestSupport;
import lalr.core.grammar.Grammar;
import lalr.core.grammar.GrammarReader;
import lalr.core.grammar.Nonterminal;
import lalr.core.grammar.SymbolOrder;
import lalr.core.grammar.Terminal;

class AutomataTest {
    private Grammar grammar(String sample) {
        return new GrammarReader().read(TestSupport.sample(sample)).grammar();
    }

    @Test
    void stateCountsMatchTheReference() {
        int[][] expected = {
                // a, b, c, d
                {10, 14},
                {13, 14},
                {12, 22},
                {6, 6}
        };
        String[] samples = {"a.bnf", "b.bnf", "c.bnf", "d.bnf"};
        for (int i = 0; i < samples.length; i++) {
            Grammar grammar = grammar(samples[i]);
            assertNotNull(grammar);
            FirstFollow firstFollow = new FirstFollow(grammar);
            Lr0Automaton lr0 = new Lr0Automaton(grammar);
            Lr1Automaton lr1 = new Lr1Automaton(grammar, firstFollow);
            assertEquals(expected[i][0], lr0.stateCount(), samples[i] + " LR(0) states");
            assertEquals(expected[i][1], lr1.stateCount(), samples[i] + " CLR(1) states");
        }
    }

    @Test
    void firstAndFollowSetsMatchKnownValues() {
        Grammar d = grammar("d.bnf");
        FirstFollow firstFollow = new FirstFollow(d);
        assertTrue(firstFollow.isNullable(d.nonterminal("S")));
        assertTrue(firstFollow.isNullable(d.nonterminal("A")));
        assertTrue(firstFollow.isNullable(d.nonterminal("B")));
        assertEquals(Set.of(new Terminal("a"), new Terminal("b")),
                firstFollow.first(d.nonterminal("S")));
        assertEquals(Set.of(new Terminal("b"), Terminal.END),
                firstFollow.follow(d.nonterminal("A")));
        assertEquals(Set.of(Terminal.END),
                firstFollow.follow(d.nonterminal("B")));

        Grammar c = grammar("c.bnf");
        FirstFollow cFirst = new FirstFollow(c);
        assertEquals(Set.of(new Terminal("("), new Terminal("id")),
                cFirst.first(c.nonterminal("E")));
        assertEquals(Set.of(new Terminal("("), new Terminal("id")),
                cFirst.first(c.nonterminal("T")));
        assertEquals(Set.of(new Terminal("("), new Terminal("id")),
                cFirst.first(c.nonterminal("F")));
        assertFalse(cFirst.isNullable(c.nonterminal("E")));
    }

    @Test
    void lalrLookaheadsResolveTheSlrConflictWithoutMerging() {
        Grammar a = grammar("a.bnf");
        FirstFollow firstFollow = new FirstFollow(a);
        Lr0Automaton lr0 = new Lr0Automaton(a);
        LalrLookaheads lalr = new LalrLookaheads(a, lr0, firstFollow);

        Lr0State stateOne = lr0.state(1);
        Lr0Item starKernel = new Lr0Item(a.production(3), 1);
        assertTrue(stateOne.kernelItems().contains(starKernel));
        assertEquals(Set.of(new Terminal("="), Terminal.END),
                lalr.kernelLookaheadSet(1, starKernel));

        Lr0State stateFour = lr0.state(4);
        Lr0Item reduceR = new Lr0Item(a.production(5), 1);
        assertTrue(stateFour.kernelItems().contains(reduceR));
        assertEquals(Set.of(Terminal.END), lalr.kernelLookaheadSet(4, reduceR));
        assertEquals(Set.of(new Terminal("="), Terminal.END),
                lalr.kernelLookaheadSet(6, reduceR));
        assertFalse(lalr.kernelLookaheadSet(4, reduceR).contains(new Terminal("=")));
    }

    @Test
    void lalrPropagationAgreesWithMergedCanonicalLookaheads() {
        for (String sample : new String[] {"a.bnf", "b.bnf", "c.bnf", "d.bnf"}) {
            Grammar grammar = grammar(sample);
            FirstFollow firstFollow = new FirstFollow(grammar);
            Lr0Automaton lr0 = new Lr0Automaton(grammar);
            Lr1Automaton lr1 = new Lr1Automaton(grammar, firstFollow);
            LalrLookaheads lalr = new LalrLookaheads(grammar, lr0, firstFollow);

            Map<Set<Lr0Item>, Map<Lr0Item, Set<Terminal>>> merged = new LinkedHashMap<>();
            for (Lr1State state : lr1.states()) {
                Map<Lr0Item, Set<Terminal>> byCore = merged.computeIfAbsent(
                        state.coreItems(),
                        ignored -> new LinkedHashMap<>());
                for (Lr1Item item : state.items()) {
                    byCore.computeIfAbsent(item.core(),
                                    ignored -> new TreeSet<>(SymbolOrder.lookaheadComparator()))
                            .add(item.lookahead());
                }
            }

            for (Lr0State state : lr0.states()) {
                Map<Lr0Item, Set<Terminal>> expected = merged.get(state.items());
                assertNotNull(expected, sample + " merged CLR core for LR(0) state " + state.id());
                Map<Lr0Item, Set<Terminal>> actual = lalr.allLookaheads().get(state.id());
                assertEquals(expected.keySet(), actual.keySet(),
                        sample + " item set for state " + state.id());
                for (Lr0Item item : expected.keySet()) {
                    assertEquals(expected.get(item), actual.get(item),
                            sample + " state " + state.id() + " item " + item);
                }
            }
        }
    }

    @Test
    void mergeMapGroupsCanonicalStatesByTheirLr0Core() {
        for (String sample : new String[] {"a.bnf", "b.bnf", "c.bnf", "d.bnf"}) {
            Grammar grammar = grammar(sample);
            FirstFollow firstFollow = new FirstFollow(grammar);
            Lr0Automaton lr0 = new Lr0Automaton(grammar);
            Lr1Automaton lr1 = new Lr1Automaton(grammar, firstFollow);
            LalrMergeMap mergeMap = new LalrMergeMap(lr0, lr1);

            assertEquals(lr0.stateCount(), mergeMap.allGroups().size(),
                    sample + " LALR state count");
            for (Lr1State state : lr1.states()) {
                int lalrState = mergeMap.lalrStateOf(state.id());
                assertTrue(mergeMap.canonicalStates(lalrState).contains(state.id()),
                        sample + " canonical state " + state.id());
                assertEquals(Set.copyOf(state.coreItems()),
                        Set.copyOf(lr0.state(lalrState).items()),
                        sample + " core for canonical state " + state.id());
            }
        }

        Grammar a = grammar("a.bnf");
        FirstFollow aFirst = new FirstFollow(a);
        LalrMergeMap aMap = new LalrMergeMap(new Lr0Automaton(a), new Lr1Automaton(a, aFirst));
        assertEquals(List.of(1, 9), aMap.canonicalStates(1));
        assertEquals(List.of(2, 10), aMap.canonicalStates(2));
        assertEquals(List.of(6, 11), aMap.canonicalStates(6));
        assertEquals(List.of(7, 13), aMap.canonicalStates(7));
        assertEquals(4, aMap.allGroups().values().stream().filter(g -> g.size() > 1).count());

        Grammar b = grammar("b.bnf");
        FirstFollow bFirst = new FirstFollow(b);
        LalrMergeMap bMap = new LalrMergeMap(new Lr0Automaton(b), new Lr1Automaton(b, bFirst));
        assertEquals(List.of(4, 7), bMap.canonicalStates(4));
        assertEquals(1, bMap.allGroups().values().stream().filter(g -> g.size() > 1).count());

        Grammar c = grammar("c.bnf");
        FirstFollow cFirst = new FirstFollow(c);
        LalrMergeMap cMap = new LalrMergeMap(new Lr0Automaton(c), new Lr1Automaton(c, cFirst));
        assertEquals(10, cMap.allGroups().values().stream().filter(g -> g.size() > 1).count());
        assertEquals(List.of(1, 6), cMap.canonicalStates(1));
        assertEquals(List.of(18, 21), cMap.canonicalStates(11));

        Grammar d = grammar("d.bnf");
        FirstFollow dFirst = new FirstFollow(d);
        LalrMergeMap dMap = new LalrMergeMap(new Lr0Automaton(d), new Lr1Automaton(d, dFirst));
        assertTrue(dMap.allGroups().values().stream().allMatch(g -> g.size() == 1));
    }
}
