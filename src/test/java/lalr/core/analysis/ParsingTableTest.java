package lalr.core.analysis;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;

import org.junit.jupiter.api.Test;

import lalr.core.TestSupport;
import lalr.core.grammar.Grammar;
import lalr.core.grammar.GrammarReader;
import lalr.core.grammar.Terminal;

class ParsingTableTest {
    private AnalysisResult analyze(String sample) {
        Grammar grammar = new GrammarReader().read(TestSupport.sample(sample)).grammar();
        return Analyzer.analyze(grammar);
    }

    @Test
    void tablesMatchTheReferenceCountsAndConflicts() {
        AnalysisResult a = analyze("a.bnf");
        assertEquals(10, a.table(ParsingMode.SLR).stateCount());
        assertEquals(new TableStats(10, 1, 0, 1), a.table(ParsingMode.SLR).stats());
        assertEquals(new TableStats(10, 0, 0, 0), a.table(ParsingMode.LALR).stats());
        assertEquals(new TableStats(14, 0, 0, 0), a.table(ParsingMode.CLR).stats());
        assertFalse(a.table(ParsingMode.SLR).isParseable());
        assertTrue(a.table(ParsingMode.LALR).isParseable());
        assertTrue(a.table(ParsingMode.CLR).isParseable());

        AnalysisResult b = analyze("b.bnf");
        assertEquals(new TableStats(13, 0, 2, 2), b.table(ParsingMode.SLR).stats());
        assertEquals(new TableStats(13, 0, 2, 2), b.table(ParsingMode.LALR).stats());
        assertEquals(new TableStats(14, 0, 0, 0), b.table(ParsingMode.CLR).stats());
        assertFalse(b.table(ParsingMode.SLR).isParseable());
        assertFalse(b.table(ParsingMode.LALR).isParseable());
        assertTrue(b.table(ParsingMode.CLR).isParseable());

        AnalysisResult c = analyze("c.bnf");
        assertEquals(12, c.table(ParsingMode.SLR).stateCount());
        assertEquals(22, c.table(ParsingMode.CLR).stateCount());
        assertEquals(new TableStats(12, 0, 0, 0), c.table(ParsingMode.SLR).stats());
        assertEquals(new TableStats(12, 0, 0, 0), c.table(ParsingMode.LALR).stats());
        assertEquals(new TableStats(22, 0, 0, 0), c.table(ParsingMode.CLR).stats());

        AnalysisResult d = analyze("d.bnf");
        assertEquals(new TableStats(6, 0, 0, 0), d.table(ParsingMode.SLR).stats());
        assertEquals(new TableStats(6, 0, 0, 0), d.table(ParsingMode.LALR).stats());
        assertEquals(new TableStats(6, 0, 0, 0), d.table(ParsingMode.CLR).stats());
    }

    @Test
    void conflictCellsMatchTheReference() {
        AnalysisResult a = analyze("a.bnf");
        List<ParserAction> aCell = a.table(ParsingMode.SLR)
                .actionsFor(4, new Terminal("="));
        assertEquals(List.of(ParserAction.shift(8), ParserAction.reduce(5)), aCell);
        assertEquals(1, a.table(ParsingMode.SLR).conflicts().size());
        assertEquals(ConflictType.SHIFT_REDUCE,
                a.table(ParsingMode.SLR).conflicts().get(0).type());

        AnalysisResult b = analyze("b.bnf");
        for (ParsingMode mode : List.of(ParsingMode.SLR, ParsingMode.LALR)) {
            ParsingTable table = b.table(mode);
            for (String lookahead : List.of("d", "e")) {
                List<ParserAction> cell = table.actionsFor(4, new Terminal(lookahead));
                assertEquals(List.of(ParserAction.reduce(5), ParserAction.reduce(6)), cell,
                        mode + " cell for " + lookahead);
            }
            assertEquals(2, table.conflicts().size());
            assertTrue(table.conflicts().stream()
                    .allMatch(conflict -> conflict.type() == ConflictType.REDUCE_REDUCE));
        }
    }

    @Test
    void comparisonUsesAllThreeTables() {
        AnalysisResult b = analyze("b.bnf");
        Comparison comparison = b.comparison();
        assertEquals(new TableStats(13, 0, 2, 2), comparison.stats(ParsingMode.SLR));
        assertEquals(new TableStats(13, 0, 2, 2), comparison.stats(ParsingMode.LALR));
        assertEquals(new TableStats(14, 0, 0, 0), comparison.stats(ParsingMode.CLR));
    }
}
