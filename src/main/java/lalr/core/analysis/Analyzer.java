package lalr.core.analysis;

import java.util.EnumMap;
import java.util.Map;
import java.util.Objects;

import lalr.core.grammar.Grammar;

public final class Analyzer {
    private Analyzer() {
    }

    public static AnalysisResult analyze(Grammar grammar) {
        Objects.requireNonNull(grammar, "grammar");
        FirstFollow firstFollow = new FirstFollow(grammar);
        Lr0Automaton lr0 = new Lr0Automaton(grammar);
        Lr1Automaton clr = new Lr1Automaton(grammar, firstFollow);
        LalrLookaheads lalr = new LalrLookaheads(grammar, lr0, firstFollow);
        LalrMergeMap lalrMergeMap = new LalrMergeMap(lr0, clr);

        Map<ParsingMode, ParsingTable> tables = new EnumMap<>(ParsingMode.class);
        for (ParsingMode mode : ParsingMode.values()) {
            tables.put(mode, ParsingTableBuilder.build(mode, grammar, firstFollow, lr0, clr, lalr));
        }
        return new AnalysisResult(
                grammar,
                firstFollow,
                lr0,
                clr,
                lalr,
                lalrMergeMap,
                tables,
                new Comparison(tables));
    }
}
