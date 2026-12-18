package lalr.core.parse;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Deque;
import java.util.List;
import java.util.Objects;

import lalr.core.analysis.ActionType;
import lalr.core.analysis.AnalysisResult;
import lalr.core.analysis.ParsingMode;
import lalr.core.analysis.ParsingTable;
import lalr.core.analysis.ParserAction;
import lalr.core.grammar.Grammar;
import lalr.core.grammar.Nonterminal;
import lalr.core.grammar.Production;
import lalr.core.grammar.Symbol;
import lalr.core.grammar.Terminal;

public final class Parser {
    private Parser() {
    }

    public static ParseResult parse(AnalysisResult analysis, ParsingMode mode, String inputText)
            throws InputException {
        Objects.requireNonNull(analysis, "analysis");
        Objects.requireNonNull(mode, "mode");
        ParsingTable table = analysis.table(mode);
        if (table == null) {
            throw new IllegalArgumentException("The analysis has no " + mode + " table");
        }
        List<String> tokens = InputTokens.tokenizeAndValidate(inputText);
        return parseTokens(analysis.grammar(), table, tokens);
    }

    public static ParseResult parse(Grammar grammar, ParsingTable table, String inputText)
            throws InputException {
        Objects.requireNonNull(grammar, "grammar");
        Objects.requireNonNull(table, "table");
        List<String> tokens = InputTokens.tokenizeAndValidate(inputText);
        return parseTokens(grammar, table, tokens);
    }

    public static ParseResult parseTokens(
            Grammar grammar,
            ParsingTable table,
            List<String> tokens) throws InputException {
        Objects.requireNonNull(grammar, "grammar");
        Objects.requireNonNull(table, "table");
        Objects.requireNonNull(tokens, "tokens");
        InputTokens.validateReserved(tokens);

        if (!table.isParseable()) {
            String reason = table.hasConflicts()
                    ? "the table has shift/reduce or reduce/reduce conflicts"
                    : "the table has an unmodeled multiple-action cell";
            return new ParseResult(
                    ParseStatus.BLOCKED,
                    List.of(),
                    null,
                    "The selected " + table.mode().label() + " table is blocked: " + reason + ".");
        }

        List<String> input = new ArrayList<>(tokens);
        input.add("$");

        List<Integer> stateStack = new ArrayList<>();
        stateStack.add(0);
        List<Symbol> symbolStack = new ArrayList<>();
        Deque<ParseTree> nodeStack = new ArrayDeque<>();
        List<TraceRow> trace = new ArrayList<>();
        int inputIndex = 0;
        int step = 0;

        while (true) {
            int state = stateStack.get(stateStack.size() - 1);
            String token = input.get(inputIndex);
            Terminal lookahead = token.equals("$") ? Terminal.END : grammar.terminal(token);
            List<ParserAction> available = lookahead == null
                    ? List.of()
                    : table.actionsFor(state, lookahead);
            ParserAction action;
            String message = null;
            if (lookahead == null) {
                action = ParserAction.error();
                message = "Unknown token '" + token + "' at position " + (inputIndex + 1)
                        + " in state " + state + ".";
            } else if (available.isEmpty()) {
                action = ParserAction.error();
                message = "Syntax error at token '" + token + "' (position " + (inputIndex + 1)
                        + ") in state " + state + ": no action.";
            } else if (available.size() > 1) {
                action = ParserAction.error();
                message = "The table has multiple actions for token '" + token
                        + "' in state " + state + ".";
            } else {
                action = available.get(0);
            }

            Integer reduceFrom = null;
            Integer reduceTo = null;
            if (action.isReduce()) {
                Production production = grammar.production(action.target());
                int fromIndex = stateStack.size() - 1 - production.rhs().size();
                int fromState = stateStack.get(fromIndex);
                reduceFrom = fromState;
                reduceTo = table.gotoFor(fromState, production.lhs());
            }

            trace.add(new TraceRow(
                    step,
                    List.copyOf(stateStack),
                    List.copyOf(symbolStack),
                    List.copyOf(input.subList(inputIndex, input.size())),
                    action,
                    lookahead,
                    reduceFrom,
                    reduceTo));
            step++;

            if (action.isAccept()) {
                ParseTree tree = nodeStack.size() == 1 ? nodeStack.peek() : null;
                return new ParseResult(ParseStatus.ACCEPT, trace, tree, "Accepted.");
            }
            if (action.isError()) {
                return new ParseResult(ParseStatus.ERROR, trace, null, message);
            }
            if (action.isShift()) {
                symbolStack.add(lookahead);
                stateStack.add(action.target());
                nodeStack.push(new ParseTree.Token(token));
                inputIndex++;
            } else if (action.isReduce()) {
                Production production = grammar.production(action.target());
                int rhsSize = production.rhs().size();
                for (int i = 0; i < rhsSize; i++) {
                    stateStack.remove(stateStack.size() - 1);
                    symbolStack.remove(symbolStack.size() - 1);
                }
                if (reduceTo == null) {
                    return new ParseResult(
                            ParseStatus.ERROR,
                            trace,
                            null,
                            "Internal table error: no GOTO for " + production.lhs().name() + ".");
                }
                symbolStack.add(production.lhs());
                stateStack.add(reduceTo);

                List<ParseTree> children = new ArrayList<>(rhsSize);
                for (int i = 0; i < rhsSize; i++) {
                    children.add(nodeStack.pop());
                }
                Collections.reverse(children);
                if (rhsSize == 0) {
                    children.add(new ParseTree.Epsilon());
                }
                nodeStack.push(new ParseTree.Internal(
                        production.lhs(),
                        production.number(),
                        children));
            }
        }
    }
}
