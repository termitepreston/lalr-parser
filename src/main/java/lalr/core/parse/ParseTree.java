package lalr.core.parse;

import java.util.List;
import java.util.Objects;

import lalr.core.grammar.Nonterminal;

public sealed interface ParseTree permits ParseTree.Internal, ParseTree.Token, ParseTree.Epsilon {
    record Internal(Nonterminal symbol, int productionNumber, List<ParseTree> children) implements ParseTree {
        public Internal {
            Objects.requireNonNull(symbol, "symbol");
            if (productionNumber < 0) {
                throw new IllegalArgumentException("Production number must not be negative");
            }
            children = List.copyOf(Objects.requireNonNull(children, "children"));
        }
    }

    record Token(String text) implements ParseTree {
        public Token {
            Objects.requireNonNull(text, "text");
        }
    }

    record Epsilon() implements ParseTree {
    }
}

