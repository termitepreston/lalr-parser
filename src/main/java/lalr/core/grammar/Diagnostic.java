package lalr.core.grammar;

import java.util.Objects;

public record Diagnostic(Severity severity, SourceLocation location, String message) {
    public Diagnostic {
        Objects.requireNonNull(severity, "severity");
        Objects.requireNonNull(location, "location");
        Objects.requireNonNull(message, "message");
    }

    public boolean isError() {
        return severity == Severity.ERROR;
    }

    public boolean isWarning() {
        return severity == Severity.WARNING;
    }

    public static Diagnostic error(String message) {
        return new Diagnostic(Severity.ERROR, SourceLocation.NONE, message);
    }

    public static Diagnostic error(SourceLocation location, String message) {
        return new Diagnostic(Severity.ERROR, location == null ? SourceLocation.NONE : location, message);
    }

    public static Diagnostic warning(SourceLocation location, String message) {
        return new Diagnostic(Severity.WARNING, location == null ? SourceLocation.NONE : location, message);
    }

    public String display() {
        if (location.isPresent()) {
            return location.line() + ":" + location.column() + " " + message;
        }
        return message;
    }

    @Override
    public String toString() {
        return severity + ": " + display();
    }
}

