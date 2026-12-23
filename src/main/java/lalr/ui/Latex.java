package lalr.ui;

import java.awt.Color;
import java.util.ArrayList;
import java.util.Collection;
import java.util.List;

import org.scilab.forge.jlatexmath.TeXConstants;
import org.scilab.forge.jlatexmath.TeXFormula;
import org.scilab.forge.jlatexmath.TeXIcon;

import lalr.core.analysis.Lr0Item;
import lalr.core.analysis.Lr1Item;
import lalr.core.grammar.Nonterminal;
import lalr.core.grammar.Production;
import lalr.core.grammar.Symbol;
import lalr.core.grammar.SymbolOrder;
import lalr.core.grammar.Terminal;
import lalr.core.parse.ParseTree;

public final class Latex {
    public static final float DEFAULT_SIZE = 15f;
    public static final String DEFAULT_MATH_FONT = "STIX Two Math";

    private static float mathScale = 1f;
    private static String mathFontFamily = DEFAULT_MATH_FONT;

    private Latex() {
    }

    public static TeXIcon icon(String tex, float size) {
        return icon(tex, size, null);
    }

    public static TeXIcon icon(String tex, float size, Color foreground) {
        try {
            TeXFormula formula = new TeXFormula(tex);
            TeXIcon icon = formula.createTeXIcon(
                    TeXConstants.STYLE_DISPLAY, size * mathScale);
            icon.setInsets(new java.awt.Insets(1, 1, 1, 1));
            if (foreground != null) {
                icon.setForeground(foreground);
            }
            return icon;
        } catch (Throwable failure) {
            return null;
        }
    }

    /**
     * Selects the external font used for the Unicode ranges that make up the
     * application's formulas and changes the rendered math size.
     */
    public static void setMathStyle(String family, float size) {
        mathFontFamily = family == null || family.isBlank() ? DEFAULT_MATH_FONT : family;
        mathScale = Math.max(0.5f, Math.min(3f, size / DEFAULT_SIZE));
        registerExternalFonts();
    }

    public static String mathFontFamily() {
        return mathFontFamily;
    }

    public static float mathSize() {
        return DEFAULT_SIZE * mathScale;
    }

    public static float scaleFactor() {
        return mathScale;
    }

    public static float scaled(float baseSize) {
        return baseSize * mathScale;
    }

    /** Renders one formula with a candidate style without changing the active one. */
    public static TeXIcon previewIcon(
            String tex,
            float baseSize,
            String family,
            float pointSize,
            Color foreground) {
        String previousFamily = mathFontFamily;
        float previousScale = mathScale;
        try {
            mathFontFamily = family == null || family.isBlank() ? DEFAULT_MATH_FONT : family;
            mathScale = Math.max(0.5f, Math.min(3f, pointSize / DEFAULT_SIZE));
            registerExternalFonts();
            return icon(tex, baseSize, foreground);
        } finally {
            mathFontFamily = previousFamily;
            mathScale = previousScale;
            registerExternalFonts();
        }
    }

    private static void registerExternalFonts() {
        Character.UnicodeBlock[] blocks = {
                Character.UnicodeBlock.BASIC_LATIN,
                Character.UnicodeBlock.LATIN_1_SUPPLEMENT,
                Character.UnicodeBlock.LATIN_EXTENDED_A,
                Character.UnicodeBlock.GENERAL_PUNCTUATION,
                Character.UnicodeBlock.SUPPLEMENTAL_PUNCTUATION,
                Character.UnicodeBlock.ARROWS,
                Character.UnicodeBlock.MATHEMATICAL_OPERATORS,
                Character.UnicodeBlock.MISCELLANEOUS_TECHNICAL,
                Character.UnicodeBlock.CONTROL_PICTURES,
                Character.UnicodeBlock.GREEK,
                Character.UnicodeBlock.LETTERLIKE_SYMBOLS,
                Character.UnicodeBlock.NUMBER_FORMS,
                Character.UnicodeBlock.MATHEMATICAL_ALPHANUMERIC_SYMBOLS,
                Character.UnicodeBlock.SUPPLEMENTAL_ARROWS_A,
                Character.UnicodeBlock.SUPPLEMENTAL_ARROWS_B,
                Character.UnicodeBlock.MISCELLANEOUS_MATHEMATICAL_SYMBOLS_A,
                Character.UnicodeBlock.MISCELLANEOUS_MATHEMATICAL_SYMBOLS_B,
                Character.UnicodeBlock.SUPPLEMENTAL_MATHEMATICAL_OPERATORS,
                Character.UnicodeBlock.MISCELLANEOUS_SYMBOLS_AND_ARROWS
        };
        for (Character.UnicodeBlock block : blocks) {
            TeXFormula.registerExternalFont(block, mathFontFamily);
        }
    }

    public static String symbol(Symbol symbol) {
        if (symbol instanceof Nonterminal nonterminal) {
            return "\\textit{" + escapeIdentifier(nonterminal.name()) + "}";
        }
        Terminal terminal = (Terminal) symbol;
        if (terminal.equals(Terminal.END)) {
            return "\\text{\\$}";
        }
        if (terminal.equals(Terminal.DUMMY)) {
            return "\\text{\\#}";
        }
        return "\\text{" + escapeText(terminal.name()) + "}";
    }

    public static String production(Production production, boolean withNumber) {
        StringBuilder builder = new StringBuilder();
        if (withNumber) {
            builder.append("\\text{(").append(production.number()).append(")}\\;");
        }
        builder.append(rule(production, -1));
        return builder.toString();
    }

    public static String item(Lr0Item item) {
        return "\\text{[}" + rule(item.production(), item.dot()) + "\\text{]}";
    }

    public static String item(Lr1Item item) {
        return "\\text{[}" + rule(item.core().production(), item.core().dot())
                + "\\text{,}\\; " + symbol(item.lookahead()) + "\\text{]}";
    }

    public static String firstSetLine(
            String label,
            Nonterminal nonterminal,
            Collection<Terminal> terminals,
            boolean nullable) {
        return "\\text{" + label + "(}" + symbol(nonterminal) + "\\text{)} = "
                + terminalSet(terminals, nullable);
    }

    public static String followSetLine(
            Nonterminal nonterminal,
            Collection<Terminal> terminals) {
        return "\\text{FOLLOW(}" + symbol(nonterminal) + "\\text{)} = "
                + terminalSet(terminals, false);
    }

    public static String lookaheadSet(Collection<Terminal> terminals) {
        return terminalSet(terminals, false);
    }

    public static String parseTreeLabel(ParseTree.Internal node) {
        return symbol(node.symbol()) + "\\;\\text{(" + node.productionNumber() + ")}";
    }

    public static String parseTreeToken(ParseTree.Token token) {
        return "\\text{" + escapeText(token.text()) + "}";
    }

    public static String parseTreeEpsilon() {
        return "\\text{ε}";
    }

    public static String transition(Symbol symbol, int targetState) {
        return transition(symbol, stateName(targetState));
    }

    public static String transition(Symbol symbol, String targetTex) {
        return "\\text{on }" + symbol(symbol) + "\\;\\text{→}\\;" + targetTex;
    }

    public static String stateName(int stateId) {
        return stateName(List.of(stateId));
    }

    public static String stateName(List<Integer> stateIds) {
        StringBuilder builder = new StringBuilder("\\textit{I}_{\\text{");
        for (int i = 0; i < stateIds.size(); i++) {
            if (i > 0) {
                builder.append(',');
            }
            builder.append(stateIds.get(i));
        }
        return builder.append("}}").toString();
    }

    public static String stateNameBold(int stateId) {
        return stateNameBold(List.of(stateId));
    }

    public static String stateNameBold(List<Integer> stateIds) {
        StringBuilder builder = new StringBuilder("\\textbf{\\textit{I}}_{\\text{");
        for (int i = 0; i < stateIds.size(); i++) {
            if (i > 0) {
                builder.append(',');
            }
            builder.append(stateIds.get(i));
        }
        return builder.append("}}").toString();
    }

    public static String stateNamePlain(int stateId) {
        return stateNamePlain(List.of(stateId));
    }

    public static String stateNamePlain(List<Integer> stateIds) {
        StringBuilder builder = new StringBuilder("I");
        for (int i = 0; i < stateIds.size(); i++) {
            if (i > 0) {
                builder.append(',');
            }
            builder.append(stateIds.get(i));
        }
        return builder.toString();
    }

    public static String text(String value) {
        return "\\text{" + escapeText(value) + "}";
    }

    private static String terminalSet(Collection<Terminal> terminals, boolean epsilon) {
        List<Terminal> sorted = new ArrayList<>(terminals);
        sorted.sort(SymbolOrder.lookaheadComparator());
        List<String> entries = new ArrayList<>();
        for (Terminal terminal : sorted) {
            entries.add(symbol(terminal));
        }
        if (epsilon) {
            entries.add("\\text{ε}");
        }
        if (entries.isEmpty()) {
            return "\\text{∅}";
        }
        return "\\text{\\{} " + String.join("\\text{,}\\; ", entries) + " \\text{\\}}";
    }

    private static String rule(Production production, int dot) {
        StringBuilder builder = new StringBuilder(symbol(production.lhs())).append(" \\text{→} ");
        if (production.rhs().isEmpty()) {
            builder.append(dot >= 0 ? "\\text{•}" : "\\text{ε}");
            return builder.toString();
        }
        for (int i = 0; i <= production.rhs().size(); i++) {
            if (i == dot) {
                builder.append(" \\text{•} ");
            }
            if (i < production.rhs().size()) {
                if (i > 0 && i != dot) {
                    builder.append(' ');
                }
                builder.append(symbol(production.rhs().get(i)));
            }
        }
        return builder.toString();
    }

    private static String escapeIdentifier(String value) {
        return value.replace("_", "\\_");
    }

    private static String escapeText(String value) {
        StringBuilder builder = new StringBuilder();
        for (int i = 0; i < value.length(); i++) {
            char character = value.charAt(i);
            switch (character) {
                case '\\' -> builder.append("\\backslash ");
                case '{' -> builder.append("\\{");
                case '}' -> builder.append("\\}");
                case '$' -> builder.append("\\$");
                case '&' -> builder.append("\\&");
                case '#' -> builder.append("\\#");
                case '%' -> builder.append("\\%");
                case '_' -> builder.append("\\_");
                case '^' -> builder.append("\\^");
                case '~' -> builder.append("\\sim ");
                default -> builder.append(character);
            }
        }
        return builder.toString();
    }
}
