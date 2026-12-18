package lalr.core.grammar;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.List;

import org.junit.jupiter.api.Test;

class GrammarReaderTest {
    private final GrammarReader reader = new GrammarReader();

    private String sample(String name) {
        try (InputStream stream = getClass().getResourceAsStream("/samples/" + name)) {
            assertNotNull(stream, "sample resource " + name);
            return new String(stream.readAllBytes(), StandardCharsets.UTF_8);
        } catch (IOException exception) {
            throw new AssertionError(exception);
        }
    }

    private void assertHardError(String source, String messageFragment) {
        GrammarParseResult result = reader.read(source);
        assertFalse(result.isValid(), "grammar should be invalid");
        assertTrue(result.hasErrors(), "grammar should have errors");
        assertNull(result.grammar());
        assertTrue(
                result.errors().stream().anyMatch(d -> d.message().contains(messageFragment)),
                "expected an error containing '" + messageFragment + "', got " + result.diagnostics());
    }

    @Test
    void readsTheFourSampleGrammars() {
        Grammar a = reader.read(sample("a.bnf")).grammar();
        assertNotNull(a);
        assertEquals("S", a.startSymbol().name());
        assertEquals("S'", a.augmentedStartSymbol().name());
        assertEquals(6, a.productions().size());
        assertEquals(5, a.sourceProductions().size());
        assertEquals("S → L = R", a.production(1).display());
        assertEquals("S' → S", a.production(0).display());
        assertEquals(List.of("S", "L", "R"),
                a.originalNonterminals().stream().map(Nonterminal::name).toList());
        assertEquals(List.of("*", "=", "id"),
                a.terminals().stream().map(Terminal::name).toList());

        Grammar b = reader.read(sample("b.bnf")).grammar();
        assertNotNull(b);
        assertEquals(7, b.productions().size());
        assertEquals(6, b.sourceProductions().size());
        assertEquals(List.of("S", "A", "B"),
                b.originalNonterminals().stream().map(Nonterminal::name).toList());
        assertEquals(List.of("a", "b", "c", "d", "e"),
                b.terminals().stream().map(Terminal::name).toList());

        Grammar c = reader.read(sample("c.bnf")).grammar();
        assertNotNull(c);
        assertEquals("E", c.startSymbol().name());
        assertEquals("S'", c.augmentedStartSymbol().name());
        assertEquals("S' → E", c.production(0).display());
        assertEquals(7, c.productions().size());
        assertEquals(List.of("E", "T", "F"),
                c.originalNonterminals().stream().map(Nonterminal::name).toList());
        assertEquals(List.of("(", ")", "*", "+", "id"),
                c.terminals().stream().map(Terminal::name).toList());

        Grammar d = reader.read(sample("d.bnf")).grammar();
        assertNotNull(d);
        assertEquals(6, d.productions().size());
        assertEquals(5, d.sourceProductions().size());
        assertTrue(d.sourceProductions().stream().anyMatch(Production::isEpsilon));
    }

    @Test
    void supportsCommentsQuotedTerminalsAndBothArrows() {
        String source = """
                # leading comment
                S -> "if" | "|" | "eps"  # trailing comment
                S → "while"
                """;
        GrammarParseResult result = reader.read(source);
        assertTrue(result.isValid(), result.diagnostics().toString());
        Grammar grammar = result.grammar();
        assertNotNull(grammar);
        assertEquals(4, grammar.sourceProductions().size());
        assertEquals(List.of("eps", "if", "while", "|"),
                grammar.terminals().stream().map(Terminal::name).toList());
        assertTrue(grammar.sourceProductions().stream()
                .flatMap(production -> production.rhs().stream())
                .anyMatch(symbol -> symbol instanceof Terminal terminal && terminal.name().equals("eps")));
        assertTrue(grammar.sourceProductions().stream()
                .flatMap(production -> production.rhs().stream())
                .anyMatch(symbol -> symbol instanceof Terminal terminal && terminal.name().equals("|")));
    }

    @Test
    void supportsRepeatedLeftHandSidesAndExplicitEpsilonForms() {
        String source = """
                S -> A
                S -> B
                S -> C
                A -> a | ε
                B -> b | eps
                C -> c | epsilon
                """;
        GrammarParseResult result = reader.read(source);
        assertTrue(result.isValid(), result.diagnostics().toString());
        Grammar grammar = result.grammar();
        assertNotNull(grammar);
        assertEquals(9, grammar.sourceProductions().size());
        assertEquals(List.of("S", "A", "B", "C"),
                grammar.originalNonterminals().stream().map(Nonterminal::name).toList());
        assertFalse(result.hasErrors());
        assertTrue(grammar.sourceProductions().stream().filter(Production::isEpsilon).count() == 3);
    }

    @Test
    void reportsUnreachableAndNonProductiveWarningsWithoutBlocking() {
        String unreachable = """
                S -> a
                U -> b
                """;
        GrammarParseResult unreachableResult = reader.read(unreachable);
        assertTrue(unreachableResult.isValid());
        assertTrue(unreachableResult.warnings().stream()
                .anyMatch(d -> d.message().contains("not reachable")));

        String nonProductive = """
                S -> S
                """;
        GrammarParseResult nonProductiveResult = reader.read(nonProductive);
        assertTrue(nonProductiveResult.isValid());
        assertTrue(nonProductiveResult.warnings().stream()
                .anyMatch(d -> d.message().contains("not productive")));
    }

    @Test
    void rejectsEachSemanticHardErrorCategory() {
        assertHardError("", "contains no productions");
        assertHardError("# only a comment\n", "contains no productions");
        assertHardError("s -> a", "left-hand side");
        assertHardError("S -> A", "Undefined nonterminal");
        assertHardError("S -> a |", "Empty alternative");
        assertHardError("S -> a eps b", "Epsilon must be the only symbol");
        assertHardError("S -> a | a", "Duplicate production");
        assertHardError("S -> eps | ε", "Duplicate production");
        assertHardError("S -> $", "reserved");
        assertHardError("S -> \"#\"", "reserved");
        assertHardError("S -> \"S\"", "Spelling");
    }

    @Test
    void rejectsMalformedSyntax() {
        assertHardError("S a", "Expected '->'");
        assertHardError("S -> E+T", "Invalid nonterminal");
        assertHardError("S -> a -> b", "Unexpected arrow");
        assertHardError("S -> \"a b\"", "Whitespace is not allowed");
        assertHardError("S -> \"abc", "Unterminated quoted terminal");
        assertHardError("S -> \"\"", "must not be empty");
        assertHardError("S -> \"a\"B", "must be separated");
    }

    @Test
    void recordsSyntaxErrorLocations() {
        GrammarParseResult result = reader.read("S -> a\nB c\n");
        assertFalse(result.isValid());
        Diagnostic diagnostic = result.errors().get(0);
        assertEquals(2, diagnostic.location().line());
        assertTrue(diagnostic.location().column() > 0);
    }
}
