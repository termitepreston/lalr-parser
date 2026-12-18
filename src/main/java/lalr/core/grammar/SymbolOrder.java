package lalr.core.grammar;

import java.util.Comparator;

/**
 * Deterministic symbol ordering used by the analysis and display.
 *
 * <p>Terminals are ordered by Unicode code point. The end marker is last;
 * the internal dummy lookahead is ordered after the end marker.</p>
 */
public final class SymbolOrder {
    private SymbolOrder() {
    }

    public static int compareCodePoints(String a, String b) {
        int i = 0;
        int j = 0;
        while (i < a.length() && j < b.length()) {
            int ca = a.codePointAt(i);
            int cb = b.codePointAt(j);
            if (ca != cb) {
                return Integer.compare(ca, cb);
            }
            i += Character.charCount(ca);
            j += Character.charCount(cb);
        }
        if (i < a.length()) {
            return 1;
        }
        if (j < b.length()) {
            return -1;
        }
        return 0;
    }

    public static Comparator<Terminal> terminalComparator() {
        return (a, b) -> compareCodePoints(a.name(), b.name());
    }

    private static int lookaheadRank(Terminal terminal) {
        if (terminal.equals(Terminal.END)) {
            return 1;
        }
        if (terminal.equals(Terminal.DUMMY)) {
            return 2;
        }
        return 0;
    }

    public static int compareLookahead(Terminal a, Terminal b) {
        int rankA = lookaheadRank(a);
        int rankB = lookaheadRank(b);
        if (rankA != rankB) {
            return Integer.compare(rankA, rankB);
        }
        return compareCodePoints(a.name(), b.name());
    }

    public static Comparator<Terminal> lookaheadComparator() {
        return SymbolOrder::compareLookahead;
    }
}

