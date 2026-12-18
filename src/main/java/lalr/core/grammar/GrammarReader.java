package lalr.core.grammar;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.TreeSet;
import java.util.regex.Pattern;

/**
 * Hand-written recursive-descent reader for the line-oriented grammar source
 * language defined in the specification. This reader is only concerned with
 * the grammar-description language; object-language input is tokenized
 * separately.
 */
public final class GrammarReader {
    private static final Pattern NONTERMINAL_PATTERN = Pattern.compile("[A-Z][A-Za-z0-9_']*");

    private enum TokenType {
        NONTERMINAL,
        TERMINAL,
        EPSILON,
        ARROW,
        ALT
    }

    private record Token(TokenType type, String text, SourceLocation location) {
    }

    private record SymbolOccurrence(Symbol symbol, SourceLocation location) {
    }

    private record RawProduction(Nonterminal lhs, List<SymbolOccurrence> rhs, SourceLocation location) {
    }

    private record ProductionSignature(String lhs, List<String> rhs) {
    }

    private static final class SyntaxProblem extends RuntimeException {
        private final SourceLocation location;

        private SyntaxProblem(SourceLocation location, String message) {
            super(message);
            this.location = location;
        }
    }

    public GrammarParseResult read(String source) {
        Objects.requireNonNull(source, "source");
        String text = source;
        if (text.startsWith("\uFEFF")) {
            text = text.substring(1);
        }

        List<Diagnostic> diagnostics = new ArrayList<>();
        List<RawProduction> rawProductions = new ArrayList<>();
        boolean syntaxErrors = false;

        String[] lines = text.split("\\r\\n|\\n|\\r", -1);
        for (int lineIndex = 0; lineIndex < lines.length; lineIndex++) {
            int lineNumber = lineIndex + 1;
            try {
                List<Token> tokens = tokenize(lines[lineIndex], lineNumber);
                if (tokens.isEmpty()) {
                    continue;
                }
                rawProductions.addAll(parseProduction(tokens));
            } catch (SyntaxProblem problem) {
                diagnostics.add(Diagnostic.error(problem.location, problem.getMessage()));
                syntaxErrors = true;
            }
        }

        if (syntaxErrors) {
            return new GrammarParseResult(null, diagnostics);
        }
        if (rawProductions.isEmpty()) {
            diagnostics.add(Diagnostic.error("The grammar contains no productions."));
            return new GrammarParseResult(null, diagnostics);
        }

        return validateAndBuild(rawProductions, diagnostics);
    }

    private List<Token> tokenize(String line, int lineNumber) {
        List<Token> tokens = new ArrayList<>();
        int i = 0;
        int n = line.length();

        while (i < n) {
            char c = line.charAt(i);
            if (Character.isWhitespace(c)) {
                i++;
                continue;
            }
            if (c == '#') {
                break;
            }
            if (c == '|') {
                tokens.add(new Token(TokenType.ALT, "|", SourceLocation.at(lineNumber, i + 1)));
                i++;
                continue;
            }
            if (c == '→') {
                tokens.add(new Token(TokenType.ARROW, "→", SourceLocation.at(lineNumber, i + 1)));
                i++;
                continue;
            }
            if (c == '-' && i + 1 < n && line.charAt(i + 1) == '>') {
                tokens.add(new Token(TokenType.ARROW, "->", SourceLocation.at(lineNumber, i + 1)));
                i += 2;
                continue;
            }
            if (c == '"') {
                int opening = i;
                i++;
                int contentStart = i;
                while (i < n && line.charAt(i) != '"') {
                    if (Character.isWhitespace(line.charAt(i))) {
                        throw new SyntaxProblem(
                                SourceLocation.at(lineNumber, i + 1),
                                "Whitespace is not allowed inside a quoted terminal.");
                    }
                    i++;
                }
                if (i >= n) {
                    throw new SyntaxProblem(
                            SourceLocation.at(lineNumber, opening + 1),
                            "Unterminated quoted terminal.");
                }
                String literal = line.substring(contentStart, i);
                i++;
                if (literal.isEmpty()) {
                    throw new SyntaxProblem(
                            SourceLocation.at(lineNumber, opening + 1),
                            "A quoted terminal must not be empty.");
                }
                if (i < n) {
                    char next = line.charAt(i);
                    boolean arrowStart = next == '-' && i + 1 < n && line.charAt(i + 1) == '>';
                    if (!Character.isWhitespace(next) && next != '|' && next != '#' && next != '→' && !arrowStart) {
                        throw new SyntaxProblem(
                                SourceLocation.at(lineNumber, i + 1),
                                "A quoted terminal must be separated from neighboring symbols by whitespace.");
                    }
                }
                tokens.add(new Token(TokenType.TERMINAL, literal, SourceLocation.at(lineNumber, opening + 1)));
                continue;
            }

            int start = i;
            while (i < n) {
                char d = line.charAt(i);
                if (Character.isWhitespace(d) || d == '|' || d == '#' || d == '"' || d == '→') {
                    break;
                }
                if (d == '-' && i + 1 < n && line.charAt(i + 1) == '>') {
                    break;
                }
                i++;
            }
            if (i == start) {
                throw new SyntaxProblem(
                        SourceLocation.at(lineNumber, i + 1),
                        "Unexpected character '" + line.charAt(i) + "'.");
            }
            String word = line.substring(start, i);
            if (i < n && line.charAt(i) == '"') {
                throw new SyntaxProblem(
                        SourceLocation.at(lineNumber, i + 1),
                        "A quoted terminal must be separated from neighboring symbols by whitespace.");
            }

            TokenType type;
            if (word.equals("eps") || word.equals("epsilon") || word.equals("ε")) {
                type = TokenType.EPSILON;
            } else if (isAsciiUppercase(word.charAt(0))) {
                if (!NONTERMINAL_PATTERN.matcher(word).matches()) {
                    throw new SyntaxProblem(
                            SourceLocation.at(lineNumber, start + 1),
                            "Invalid nonterminal name '" + word
                                    + "'; separate neighboring symbols with whitespace.");
                }
                type = TokenType.NONTERMINAL;
            } else {
                type = TokenType.TERMINAL;
            }
            tokens.add(new Token(type, word, SourceLocation.at(lineNumber, start + 1)));
        }
        return tokens;
    }

    private List<RawProduction> parseProduction(List<Token> tokens) {
        Token lhsToken = tokens.get(0);
        if (lhsToken.type != TokenType.NONTERMINAL) {
            throw new SyntaxProblem(lhsToken.location,
                    "A production must begin with a nonterminal left-hand side.");
        }
        if (tokens.size() < 2 || tokens.get(1).type != TokenType.ARROW) {
            SourceLocation location = tokens.size() < 2 ? lhsToken.location : tokens.get(1).location;
            throw new SyntaxProblem(location, "Expected '->' after the left-hand side.");
        }

        List<List<Token>> alternatives = new ArrayList<>();
        parseAlternatives(tokens, 2, alternatives);
        return buildRawProductions(lhsToken, alternatives);
    }

    /**
     * Recursive-descent rule for the alternative list:
     * {@code alternative ( '|' alternative )*}.
     */
    private int parseAlternatives(List<Token> tokens, int index, List<List<Token>> alternatives) {
        int next = parseAlternative(tokens, index, alternatives);
        if (next < tokens.size()) {
            Token separator = tokens.get(next);
            if (separator.type == TokenType.ALT) {
                return parseAlternatives(tokens, next + 1, alternatives);
            }
            throw new SyntaxProblem(separator.location,
                    "Unexpected symbol '" + separator.text + "' in a production.");
        }
        return next;
    }

    private int parseAlternative(List<Token> tokens, int index, List<List<Token>> alternatives) {
        List<Token> symbols = new ArrayList<>();
        int i = index;
        while (i < tokens.size() && tokens.get(i).type != TokenType.ALT) {
            Token token = tokens.get(i);
            if (token.type == TokenType.ARROW) {
                throw new SyntaxProblem(token.location, "Unexpected arrow in a right-hand side.");
            }
            symbols.add(token);
            i++;
        }
        if (symbols.isEmpty()) {
            SourceLocation location = i == 0
                    ? SourceLocation.NONE
                    : tokens.get(i - 1).location;
            throw new SyntaxProblem(location,
                    "Empty alternative; write eps (or epsilon/ε) explicitly.");
        }
        alternatives.add(symbols);
        return i;
    }

    private List<RawProduction> buildRawProductions(Token lhsToken, List<List<Token>> alternatives) {
        List<RawProduction> result = new ArrayList<>();
        for (List<Token> alternative : alternatives) {
            List<SymbolOccurrence> rhs = new ArrayList<>();
            boolean epsilon = false;
            for (Token token : alternative) {
                if (token.type == TokenType.EPSILON) {
                    if (alternative.size() != 1) {
                        throw new SyntaxProblem(token.location,
                                "Epsilon must be the only symbol in its alternative.");
                    }
                    epsilon = true;
                } else if (token.type == TokenType.NONTERMINAL) {
                    rhs.add(new SymbolOccurrence(new Nonterminal(token.text), token.location));
                } else if (token.type == TokenType.TERMINAL) {
                    rhs.add(new SymbolOccurrence(new Terminal(token.text), token.location));
                } else {
                    throw new SyntaxProblem(token.location, "Unexpected token '" + token.text + "'.");
                }
            }
            if (epsilon) {
                rhs.clear();
            }
            result.add(new RawProduction(
                    new Nonterminal(lhsToken.text),
                    List.copyOf(rhs),
                    lhsToken.location));
        }
        return result;
    }

    private GrammarParseResult validateAndBuild(List<RawProduction> raw, List<Diagnostic> diagnostics) {
        Set<String> lhsNames = new LinkedHashSet<>();
        Map<String, SourceLocation> lhsLocations = new LinkedHashMap<>();
        for (RawProduction production : raw) {
            String name = production.lhs.name();
            if (lhsNames.add(name)) {
                lhsLocations.put(name, production.location);
            }
        }

        Map<ProductionSignature, SourceLocation> seen = new HashMap<>();
        for (RawProduction production : raw) {
            ProductionSignature signature = signature(production);
            if (seen.containsKey(signature)) {
                diagnostics.add(Diagnostic.error(production.location,
                        "Duplicate production: " + displayRaw(production) + "."));
            } else {
                seen.put(signature, production.location);
            }
        }

        for (RawProduction production : raw) {
            for (SymbolOccurrence occurrence : production.rhs) {
                if (occurrence.symbol instanceof Nonterminal nonterminal
                        && !lhsNames.contains(nonterminal.name())) {
                    diagnostics.add(Diagnostic.error(occurrence.location,
                            "Undefined nonterminal '" + nonterminal.name()
                                    + "': it has no production of its own."));
                }
            }
        }

        for (RawProduction production : raw) {
            for (SymbolOccurrence occurrence : production.rhs) {
                if (occurrence.symbol instanceof Terminal terminal) {
                    if (terminal.name().equals("$") || terminal.name().equals("#")) {
                        diagnostics.add(Diagnostic.error(occurrence.location,
                                "Terminal '" + terminal.name() + "' is reserved and cannot be a grammar terminal."));
                    }
                }
            }
        }

        Set<String> nonterminalNames = new HashSet<>(lhsNames);
        for (RawProduction production : raw) {
            for (SymbolOccurrence occurrence : production.rhs) {
                if (occurrence.symbol instanceof Nonterminal nonterminal) {
                    nonterminalNames.add(nonterminal.name());
                }
            }
        }
        for (RawProduction production : raw) {
            for (SymbolOccurrence occurrence : production.rhs) {
                if (occurrence.symbol instanceof Terminal terminal
                        && nonterminalNames.contains(terminal.name())) {
                    diagnostics.add(Diagnostic.error(occurrence.location,
                            "Spelling '" + terminal.name()
                                    + "' is used for both a terminal and a nonterminal."));
                }
            }
        }

        if (!diagnostics.isEmpty()) {
            return new GrammarParseResult(null, diagnostics);
        }

        Nonterminal startSymbol = new Nonterminal(raw.get(0).lhs.name());
        List<Nonterminal> originalNonterminals = new ArrayList<>();
        for (String name : lhsNames) {
            originalNonterminals.add(new Nonterminal(name));
        }

        Set<String> usedNames = new HashSet<>(nonterminalNames);
        for (RawProduction production : raw) {
            for (SymbolOccurrence occurrence : production.rhs) {
                if (occurrence.symbol instanceof Terminal terminal) {
                    usedNames.add(terminal.name());
                }
            }
        }
        String augmentedName = "S'";
        while (usedNames.contains(augmentedName)) {
            augmentedName = augmentedName + "'";
        }
        Nonterminal augmentedStartSymbol = new Nonterminal(augmentedName);

        Set<Terminal> terminalSet = new TreeSet<>(SymbolOrder.terminalComparator());
        for (RawProduction production : raw) {
            for (SymbolOccurrence occurrence : production.rhs) {
                if (occurrence.symbol instanceof Terminal terminal) {
                    terminalSet.add(terminal);
                }
            }
        }

        List<Production> productions = new ArrayList<>();
        productions.add(new Production(
                0,
                augmentedStartSymbol,
                List.of(startSymbol),
                raw.get(0).location));
        int number = 1;
        for (RawProduction production : raw) {
            List<Symbol> rhs = production.rhs.stream().map(SymbolOccurrence::symbol).toList();
            productions.add(new Production(number++, production.lhs, rhs, production.location));
        }

        Grammar grammar = new Grammar(
                startSymbol,
                augmentedStartSymbol,
                productions,
                originalNonterminals,
                new ArrayList<>(terminalSet));

        addWarnings(raw, lhsLocations, startSymbol, diagnostics);
        return new GrammarParseResult(grammar, diagnostics);
    }

    private void addWarnings(
            List<RawProduction> raw,
            Map<String, SourceLocation> lhsLocations,
            Nonterminal startSymbol,
            List<Diagnostic> diagnostics) {
        Set<Nonterminal> reachable = new HashSet<>();
        Deque<Nonterminal> queue = new ArrayDeque<>();
        reachable.add(startSymbol);
        queue.add(startSymbol);
        while (!queue.isEmpty()) {
            Nonterminal current = queue.removeFirst();
            for (RawProduction production : raw) {
                if (!production.lhs.equals(current)) {
                    continue;
                }
                for (SymbolOccurrence occurrence : production.rhs) {
                    if (occurrence.symbol instanceof Nonterminal child && reachable.add(child)) {
                        queue.addLast(child);
                    }
                }
            }
        }

        Set<Nonterminal> productive = new HashSet<>();
        boolean changed = true;
        while (changed) {
            changed = false;
            for (RawProduction production : raw) {
                if (productive.contains(production.lhs)) {
                    continue;
                }
                boolean allProductive = true;
                for (SymbolOccurrence occurrence : production.rhs) {
                    if (occurrence.symbol instanceof Nonterminal child && !productive.contains(child)) {
                        allProductive = false;
                        break;
                    }
                }
                if (allProductive) {
                    productive.add(production.lhs);
                    changed = true;
                }
            }
        }

        Set<String> reported = new LinkedHashSet<>();
        for (RawProduction production : raw) {
            String name = production.lhs.name();
            if (!reported.add(name)) {
                continue;
            }
            Nonterminal nonterminal = production.lhs;
            SourceLocation location = lhsLocations.get(name);
            if (!reachable.contains(nonterminal)) {
                diagnostics.add(Diagnostic.warning(location,
                        "Nonterminal '" + name + "' is not reachable from the start symbol."));
            }
            if (!productive.contains(nonterminal)) {
                diagnostics.add(Diagnostic.warning(location,
                        "Nonterminal '" + name + "' is not productive."));
            }
        }
    }

    private ProductionSignature signature(RawProduction production) {
        List<String> rhs = new ArrayList<>();
        for (SymbolOccurrence occurrence : production.rhs) {
            String kind = occurrence.symbol instanceof Terminal ? "T:" : "N:";
            rhs.add(kind + occurrence.symbol.name());
        }
        return new ProductionSignature(production.lhs.name(), List.copyOf(rhs));
    }

    private String displayRaw(RawProduction production) {
        if (production.rhs.isEmpty()) {
            return production.lhs.name() + " → ε";
        }
        StringBuilder builder = new StringBuilder(production.lhs.name()).append(" → ");
        for (int i = 0; i < production.rhs.size(); i++) {
            if (i > 0) {
                builder.append(' ');
            }
            builder.append(production.rhs.get(i).symbol.name());
        }
        return builder.toString();
    }

    private boolean isAsciiUppercase(char c) {
        return c >= 'A' && c <= 'Z';
    }
}
