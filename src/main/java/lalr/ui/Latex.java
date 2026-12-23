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

    private Latex() {
    }

    public static TeXIcon icon(String tex, float size) {
        return icon(tex, size, null);
    }

    public static TeXIcon icon(String tex, float size, Color foreground) {
        try {
            TeXFormula formula = new TeXFormula(tex);
            TeXIcon icon = formula.createTeXIcon(TeXConstants.STYLE_DISPLAY, size);
            icon.setInsets(new java.awt.Insets(1, 1, 1, 1));
            if (foreground != null) {
                icon.setForeground(foreground);
            }
            return icon;
        } catch (Throwable failure) {
            return null;
        }
    }

    public static String symbol(Symbol symbol) {
        if (symbol instanceof Nonterminal nonterminal) {
            return "\\mathit{" + escapeIdentifier(nonterminal.name()) + "}";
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
        return "\\left[" + rule(item.production(), item.dot()) + "\\right]";
    }

    public static String item(Lr1Item item) {
        return "\\left[" + rule(item.core().production(), item.core().dot())
                + ", " + symbol(item.lookahead()) + "\\right]";
    }

    public static String firstSetLine(
            String label,
            Nonterminal nonterminal,
            Collection<Terminal> terminals,
            boolean nullable) {
        return "\\mathrm{" + label + "}(" + symbol(nonterminal) + ") = "
                + terminalSet(terminals, nullable);
    }

    public static String followSetLine(
            Nonterminal nonterminal,
            Collection<Terminal> terminals) {
        return "\\mathrm{FOLLOW}(" + symbol(nonterminal) + ") = " + terminalSet(terminals, false);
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
        return "\\varepsilon";
    }

    public static String transition(Symbol symbol, int targetState) {
        return transition(symbol, stateName(targetState));
    }

    public static String transition(Symbol symbol, String targetTex) {
        return "\\text{on }" + symbol(symbol) + "\\;\\rightarrow\\;" + targetTex;
    }

    public static String stateName(int stateId) {
        return stateName(List.of(stateId));
    }

    public static String stateName(List<Integer> stateIds) {
        StringBuilder builder = new StringBuilder("I_{");
        for (int i = 0; i < stateIds.size(); i++) {
            if (i > 0) {
                builder.append(',');
            }
            builder.append(stateIds.get(i));
        }
        return builder.append('}').toString();
    }

    public static String stateNameBold(int stateId) {
        return stateNameBold(List.of(stateId));
    }

    public static String stateNameBold(List<Integer> stateIds) {
        StringBuilder builder = new StringBuilder("\\boldsymbol{I}_{");
        for (int i = 0; i < stateIds.size(); i++) {
            if (i > 0) {
                builder.append(',');
            }
            builder.append(stateIds.get(i));
        }
        return builder.append('}').toString();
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
            entries.add("\\varepsilon");
        }
        if (entries.isEmpty()) {
            return "\\varnothing";
        }
        return "\\left\\{ " + String.join(",\\; ", entries) + " \\right\\}";
    }

    private static String rule(Production production, int dot) {
        StringBuilder builder = new StringBuilder(symbol(production.lhs())).append(" \\rightarrow ");
        if (production.rhs().isEmpty()) {
            builder.append(dot >= 0 ? "\\bullet" : "\\varepsilon");
            return builder.toString();
        }
        for (int i = 0; i <= production.rhs().size(); i++) {
            if (i == dot) {
                builder.append(" \\bullet ");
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
