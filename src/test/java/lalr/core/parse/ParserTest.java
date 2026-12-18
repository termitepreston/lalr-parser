package lalr.core.parse;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.Test;

import lalr.core.TestSupport;
import lalr.core.analysis.AnalysisResult;
import lalr.core.analysis.Analyzer;
import lalr.core.analysis.ParsingMode;
import lalr.core.analysis.ParserAction;
import lalr.core.grammar.Grammar;
import lalr.core.grammar.GrammarReader;
import lalr.core.grammar.Nonterminal;
import lalr.core.grammar.Terminal;

class ParserTest {
    private AnalysisResult analyze(String grammar) {
        Grammar parsed = new GrammarReader().read(TestSupport.sample(grammar + ".bnf")).grammar();
        return Analyzer.analyze(parsed);
    }

    @Test
    void allSampleCasesHaveExpectedOutcomesForEveryMode() throws Exception {
        Map<String, AnalysisResult> analyses = new HashMap<>();
        for (TestSupport.Case sampleCase : TestSupport.cases()) {
            AnalysisResult analysis = analyses.computeIfAbsent(
                    sampleCase.grammar(),
                    ignored -> analyze(sampleCase.grammar()));
            for (ParsingMode mode : ParsingMode.values()) {
                ParseResult result = Parser.parse(analysis, mode, sampleCase.input());
                if (!analysis.table(mode).isParseable()) {
                    assertEquals(ParseStatus.BLOCKED, result.status(),
                            sampleCase.id() + " " + mode);
                    assertTrue(result.trace().isEmpty(), sampleCase.id() + " " + mode);
                    assertNull(result.tree(), sampleCase.id() + " " + mode);
                    continue;
                }
                if (sampleCase.valid()) {
                    assertEquals(ParseStatus.ACCEPT, result.status(),
                            sampleCase.id() + " " + mode + ": " + result.message());
                    assertNotNull(result.tree(), sampleCase.id() + " " + mode);
                } else {
                    assertEquals(ParseStatus.ERROR, result.status(),
                            sampleCase.id() + " " + mode);
                    assertNull(result.tree(), sampleCase.id() + " " + mode);
                    assertFalse(result.trace().isEmpty(), sampleCase.id() + " " + mode);
                }
            }
        }
    }

    @Test
    void traceMatchesTheReferenceExample() throws Exception {
        AnalysisResult analysis = analyze("a");
        ParseResult result = Parser.parse(analysis, ParsingMode.LALR, "id = id");
        assertEquals(ParseStatus.ACCEPT, result.status());
        List<TraceRow> trace = result.trace();
        assertEquals(8, trace.size());
        assertRow(trace.get(0), 0, List.of(0), List.of(), List.of("id", "=", "id", "$"),
                ParserAction.shift(2));
        assertRow(trace.get(1), 1, List.of(0, 2), List.of(new Terminal("id")),
                List.of("=", "id", "$"), ParserAction.reduce(4));
        assertEquals(0, trace.get(1).reduceFromState());
        assertEquals(4, trace.get(1).reduceToState());
        assertRow(trace.get(2), 2, List.of(0, 4), List.of(new Nonterminal("L")),
                List.of("=", "id", "$"), ParserAction.shift(8));
        assertRow(trace.get(3), 3, List.of(0, 4, 8),
                List.of(new Nonterminal("L"), new Terminal("=")),
                List.of("id", "$"), ParserAction.shift(2));
        assertRow(trace.get(4), 4, List.of(0, 4, 8, 2),
                List.of(new Nonterminal("L"), new Terminal("="), new Terminal("id")),
                List.of("$"), ParserAction.reduce(4));
        assertRow(trace.get(5), 5, List.of(0, 4, 8, 6),
                List.of(new Nonterminal("L"), new Terminal("="), new Nonterminal("L")),
                List.of("$"), ParserAction.reduce(5));
        assertRow(trace.get(6), 6, List.of(0, 4, 8, 9),
                List.of(new Nonterminal("L"), new Terminal("="), new Nonterminal("R")),
                List.of("$"), ParserAction.reduce(1));
        assertRow(trace.get(7), 7, List.of(0, 3), List.of(new Nonterminal("S")),
                List.of("$"), ParserAction.accept());
    }

    @Test
    void parseTreeForIdEqualsIdHasTheExpectedShape() throws Exception {
        AnalysisResult analysis = analyze("a");
        ParseResult result = Parser.parse(analysis, ParsingMode.CLR, "id = id");
        assertTrue(result.accepted());
        assertNotNull(result.tree());
        ParseTree.Internal root = (ParseTree.Internal) result.tree();
        assertEquals(new Nonterminal("S"), root.symbol());
        assertEquals(1, root.productionNumber());
        assertEquals(3, root.children().size());
        ParseTree.Internal left = (ParseTree.Internal) root.children().get(0);
        assertEquals(new Nonterminal("L"), left.symbol());
        assertEquals(4, left.productionNumber());
        assertEquals(List.of(new ParseTree.Token("id")), left.children());
        assertEquals(new ParseTree.Token("="), root.children().get(1));
        ParseTree.Internal right = (ParseTree.Internal) root.children().get(2);
        assertEquals(new Nonterminal("R"), right.symbol());
        assertEquals(5, right.productionNumber());
        ParseTree.Internal inner = (ParseTree.Internal) right.children().get(0);
        assertEquals(new Nonterminal("L"), inner.symbol());
        assertEquals(4, inner.productionNumber());
        assertEquals(List.of(new ParseTree.Token("id")), inner.children());
    }

    @Test
    void epsilonGrammarTreeContainsExplicitEpsilonLeaves() throws Exception {
        AnalysisResult analysis = analyze("d");
        ParseResult result = Parser.parse(analysis, ParsingMode.LALR, "");
        assertTrue(result.accepted());
        ParseTree.Internal root = (ParseTree.Internal) result.tree();
        assertEquals(new Nonterminal("S"), root.symbol());
        assertEquals(1, root.productionNumber());
        assertEquals(2, root.children().size());
        ParseTree.Internal a = (ParseTree.Internal) root.children().get(0);
        assertEquals(new Nonterminal("A"), a.symbol());
        assertEquals(3, a.productionNumber());
        assertEquals(List.of(new ParseTree.Epsilon()), a.children());
        ParseTree.Internal b = (ParseTree.Internal) root.children().get(1);
        assertEquals(new Nonterminal("B"), b.symbol());
        assertEquals(5, b.productionNumber());
        assertEquals(List.of(new ParseTree.Epsilon()), b.children());
    }

    @Test
    void reservedMarkersAreRejectedBeforeParsing() {
        AnalysisResult analysis = analyze("a");
        assertThrows(InputException.class,
                () -> Parser.parse(analysis, ParsingMode.LALR, "id $"));
        assertThrows(InputException.class,
                () -> Parser.parse(analysis, ParsingMode.LALR, "id #"));
    }

    @Test
    void blockedModesDoNotProduceATrace() throws Exception {
        AnalysisResult analysis = analyze("b");
        ParseResult result = Parser.parse(analysis, ParsingMode.LALR, "a c d");
        assertEquals(ParseStatus.BLOCKED, result.status());
        assertTrue(result.trace().isEmpty());
        assertNull(result.tree());
        assertTrue(result.message().contains("blocked"));
    }

    private void assertRow(
            TraceRow row,
            int step,
            List<Integer> states,
            List<Object> symbols,
            List<String> input,
            ParserAction action) {
        assertEquals(step, row.step());
        assertEquals(states, row.stateStack());
        assertEquals(symbols, row.symbolStack());
        assertEquals(input, row.remainingInput());
        assertEquals(action, row.action());
    }
}
