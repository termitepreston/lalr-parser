package lalr.core.analysis;

import java.util.List;
import java.util.Objects;

import lalr.core.grammar.Terminal;

public record Conflict(
        int state,
        Terminal lookahead,
        List<ParserAction> actions,
        ConflictType type) {
    public Conflict {
        Objects.requireNonNull(lookahead, "lookahead");
        Objects.requireNonNull(actions, "actions");
        Objects.requireNonNull(type, "type");
        actions = List.copyOf(actions);
    }
}

