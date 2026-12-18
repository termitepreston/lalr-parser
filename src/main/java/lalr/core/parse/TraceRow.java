package lalr.core.parse;

import java.util.List;
import java.util.Objects;

import lalr.core.analysis.ParserAction;
import lalr.core.grammar.Symbol;
import lalr.core.grammar.Terminal;

public record TraceRow(
        int step,
        List<Integer> stateStack,
        List<Symbol> symbolStack,
        List<String> remainingInput,
        ParserAction action,
        Terminal lookahead,
        Integer reduceFromState,
        Integer reduceToState) {
    public TraceRow {
        if (step < 0) {
            throw new IllegalArgumentException("Step must not be negative");
        }
        stateStack = List.copyOf(Objects.requireNonNull(stateStack, "stateStack"));
        symbolStack = List.copyOf(Objects.requireNonNull(symbolStack, "symbolStack"));
        remainingInput = List.copyOf(Objects.requireNonNull(remainingInput, "remainingInput"));
        Objects.requireNonNull(action, "action");
        if (stateStack.isEmpty()) {
            throw new IllegalArgumentException("A trace configuration must contain a state");
        }
    }

    public int currentState() {
        return stateStack.get(stateStack.size() - 1);
    }

    public String currentInputToken() {
        return remainingInput.get(0);
    }
}

