package lalr.core.analysis;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import lalr.core.grammar.Grammar;
import lalr.core.grammar.Nonterminal;
import lalr.core.grammar.Production;
import lalr.core.grammar.Terminal;

final class ParsingTableBuilder {
    private ParsingTableBuilder() {
    }

    static ParsingTable build(
            ParsingMode mode,
            Grammar grammar,
            FirstFollow firstFollow,
            Lr0Automaton lr0,
            Lr1Automaton clr,
            LalrLookaheads lalr) {
        return switch (mode) {
            case SLR -> buildSlr(grammar, firstFollow, lr0);
            case LALR -> buildLalr(grammar, lr0, lalr);
            case CLR -> buildClr(grammar, clr);
        };
    }

    private static ParsingTable buildSlr(
            Grammar grammar,
            FirstFollow firstFollow,
            Lr0Automaton lr0) {
        Map<ActionCell, List<ParserAction>> actions = new LinkedHashMap<>();
        Map<GotoCell, Integer> gotos = new LinkedHashMap<>();
        for (Lr0State state : lr0.states()) {
            addShiftActions(grammar, state, actions);
            for (Lr0Item item : state.items()) {
                if (!item.isComplete()) {
                    continue;
                }
                Production production = item.production();
                if (production.isAugmented()) {
                    addAction(actions, state.id(), Terminal.END, ParserAction.accept());
                } else {
                    for (Terminal lookahead : firstFollow.follow(production.lhs())) {
                        addAction(actions, state.id(), lookahead, ParserAction.reduce(production.number()));
                    }
                }
            }
            addGotoActions(grammar, state.id(), state.transitions(), gotos);
        }
        return new ParsingTable(ParsingMode.SLR, grammar, lr0.stateCount(), actions, gotos);
    }

    private static ParsingTable buildLalr(
            Grammar grammar,
            Lr0Automaton lr0,
            LalrLookaheads lalr) {
        Map<ActionCell, List<ParserAction>> actions = new LinkedHashMap<>();
        Map<GotoCell, Integer> gotos = new LinkedHashMap<>();
        for (Lr0State state : lr0.states()) {
            addShiftActions(grammar, state, actions);
            Map<Lr0Item, java.util.Set<Terminal>> lookaheads =
                    lalr.allLookaheads().getOrDefault(state.id(), Map.of());
            for (Lr0Item item : state.items()) {
                if (!item.isComplete()) {
                    continue;
                }
                Production production = item.production();
                java.util.Set<Terminal> itemLookaheads =
                        lookaheads.getOrDefault(item, java.util.Set.of());
                if (production.isAugmented()) {
                    if (itemLookaheads.contains(Terminal.END)) {
                        addAction(actions, state.id(), Terminal.END, ParserAction.accept());
                    }
                } else {
                    for (Terminal lookahead : itemLookaheads) {
                        addAction(actions, state.id(), lookahead, ParserAction.reduce(production.number()));
                    }
                }
            }
            addGotoActions(grammar, state.id(), state.transitions(), gotos);
        }
        return new ParsingTable(ParsingMode.LALR, grammar, lr0.stateCount(), actions, gotos);
    }

    private static ParsingTable buildClr(
            Grammar grammar,
            Lr1Automaton clr) {
        Map<ActionCell, List<ParserAction>> actions = new LinkedHashMap<>();
        Map<GotoCell, Integer> gotos = new LinkedHashMap<>();
        for (Lr1State state : clr.states()) {
            addShiftActions(grammar, state, actions);
            for (Lr1Item item : state.items()) {
                if (!item.isComplete()) {
                    continue;
                }
                Production production = item.core().production();
                if (production.isAugmented()) {
                    if (item.lookahead().equals(Terminal.END)) {
                        addAction(actions, state.id(), Terminal.END, ParserAction.accept());
                    }
                } else {
                    addAction(actions, state.id(), item.lookahead(),
                            ParserAction.reduce(production.number()));
                }
            }
            addGotoActions(grammar, state.id(), state.transitions(), gotos);
        }
        return new ParsingTable(ParsingMode.CLR, grammar, clr.stateCount(), actions, gotos);
    }

    private static void addShiftActions(
            Grammar grammar,
            Lr0State state,
            Map<ActionCell, List<ParserAction>> actions) {
        for (Terminal terminal : grammar.terminals()) {
            Lr0State target = state.transitions().get(terminal);
            if (target != null) {
                addAction(actions, state.id(), terminal, ParserAction.shift(target.id()));
            }
        }
    }

    private static void addShiftActions(
            Grammar grammar,
            Lr1State state,
            Map<ActionCell, List<ParserAction>> actions) {
        for (Terminal terminal : grammar.terminals()) {
            Lr1State target = state.transitions().get(terminal);
            if (target != null) {
                addAction(actions, state.id(), terminal, ParserAction.shift(target.id()));
            }
        }
    }

    private static void addGotoActions(
            Grammar grammar,
            int stateId,
            Map<lalr.core.grammar.Symbol, ? extends Object> transitions,
            Map<GotoCell, Integer> gotos) {
        for (Nonterminal nonterminal : grammar.originalNonterminals()) {
            Object target = transitions.get(nonterminal);
            if (target instanceof Lr0State lr0Target) {
                gotos.put(new GotoCell(stateId, nonterminal), lr0Target.id());
            } else if (target instanceof Lr1State lr1Target) {
                gotos.put(new GotoCell(stateId, nonterminal), lr1Target.id());
            }
        }
    }

    private static void addAction(
            Map<ActionCell, List<ParserAction>> actions,
            int stateId,
            Terminal lookahead,
            ParserAction action) {
        actions.computeIfAbsent(new ActionCell(stateId, lookahead), ignored -> new ArrayList<>()).add(action);
    }
}

