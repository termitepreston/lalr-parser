package lalr.core.analysis;

import java.util.Objects;

import lalr.core.grammar.Grammar;

public record ParserAction(ActionType type, int target) implements Comparable<ParserAction> {
    public ParserAction {
        Objects.requireNonNull(type, "type");
    }

    public static ParserAction shift(int state) {
        return new ParserAction(ActionType.SHIFT, state);
    }

    public static ParserAction reduce(int production) {
        return new ParserAction(ActionType.REDUCE, production);
    }

    public static ParserAction accept() {
        return new ParserAction(ActionType.ACCEPT, -1);
    }

    public static ParserAction error() {
        return new ParserAction(ActionType.ERROR, -1);
    }

    public boolean isShift() {
        return type == ActionType.SHIFT;
    }

    public boolean isReduce() {
        return type == ActionType.REDUCE;
    }

    public boolean isAccept() {
        return type == ActionType.ACCEPT;
    }

    public boolean isError() {
        return type == ActionType.ERROR;
    }

    /** Table notation: sN, rP, acc, or error. */
    public String simple() {
        return switch (type) {
            case SHIFT -> "s" + target;
            case REDUCE -> "r" + target;
            case ACCEPT -> "acc";
            case ERROR -> "error";
        };
    }

    /** Trace notation: shift N, reduce (P) A → α, accept, or error. */
    public String traceLabel(Grammar grammar) {
        return switch (type) {
            case SHIFT -> "shift " + target;
            case REDUCE -> "reduce (" + target + ") " + grammar.production(target).display();
            case ACCEPT -> "accept";
            case ERROR -> "error";
        };
    }

    private int typeOrder() {
        return switch (type) {
            case ACCEPT -> 0;
            case SHIFT -> 1;
            case REDUCE -> 2;
            case ERROR -> 3;
        };
    }

    @Override
    public int compareTo(ParserAction other) {
        int byType = Integer.compare(typeOrder(), other.typeOrder());
        if (byType != 0) {
            return byType;
        }
        return Integer.compare(target, other.target);
    }
}

