package lalr.core.parse;

import java.util.ArrayList;
import java.util.List;

public final class InputTokens {
    private InputTokens() {
    }

    public static List<String> tokenize(String text) {
        List<String> tokens = new ArrayList<>();
        StringBuilder current = new StringBuilder();
        for (int i = 0; i < text.length(); i++) {
            char character = text.charAt(i);
            if (Character.isWhitespace(character)) {
                if (current.length() > 0) {
                    tokens.add(current.toString());
                    current.setLength(0);
                }
            } else {
                current.append(character);
            }
        }
        if (current.length() > 0) {
            tokens.add(current.toString());
        }
        return tokens;
    }

    public static void validateReserved(List<String> tokens) throws InputException {
        for (String token : tokens) {
            if (token.equals("$")) {
                throw new InputException(
                        "The end marker '$' is reserved; it is appended automatically and must not be typed.");
            }
            if (token.equals("#")) {
                throw new InputException(
                        "The dummy lookahead '#' is reserved and must not appear in an input string.");
            }
        }
    }

    public static List<String> tokenizeAndValidate(String text) throws InputException {
        List<String> tokens = tokenize(text);
        validateReserved(tokens);
        return tokens;
    }
}

