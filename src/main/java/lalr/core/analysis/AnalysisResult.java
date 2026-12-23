package lalr.core.analysis;

import java.util.Collections;
import java.util.EnumMap;
import java.util.Map;

import lalr.core.grammar.Grammar;

public record AnalysisResult(
        Grammar grammar,
        FirstFollow firstFollow,
        Lr0Automaton lr0,
        Lr1Automaton clr,
        LalrLookaheads lalr,
        LalrMergeMap lalrMergeMap,
        Map<ParsingMode, ParsingTable> tables,
        Comparison comparison) {
    public AnalysisResult {
        tables = Collections.unmodifiableMap(new EnumMap<>(tables));
    }

    public ParsingTable table(ParsingMode mode) {
        return tables.get(mode);
    }
}
