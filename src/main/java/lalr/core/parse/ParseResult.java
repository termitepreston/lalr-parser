package lalr.core.parse;

import java.util.List;
import java.util.Objects;

public record ParseResult(
        ParseStatus status,
        List<TraceRow> trace,
        ParseTree tree,
        String message) {
    public ParseResult {
        Objects.requireNonNull(status, "status");
        trace = List.copyOf(Objects.requireNonNull(trace, "trace"));
    }

    public boolean accepted() {
        return status == ParseStatus.ACCEPT;
    }

    public boolean blocked() {
        return status == ParseStatus.BLOCKED;
    }

    public boolean errored() {
        return status == ParseStatus.ERROR;
    }
}

