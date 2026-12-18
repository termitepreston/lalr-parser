package lalr.core.grammar;

import java.util.List;

public record GrammarParseResult(Grammar grammar, List<Diagnostic> diagnostics) {
    public GrammarParseResult {
        diagnostics = List.copyOf(diagnostics);
    }

    public boolean isValid() {
        return grammar != null;
    }

    public boolean hasErrors() {
        return diagnostics.stream().anyMatch(Diagnostic::isError);
    }

    public List<Diagnostic> errors() {
        return diagnostics.stream().filter(Diagnostic::isError).toList();
    }

    public List<Diagnostic> warnings() {
        return diagnostics.stream().filter(Diagnostic::isWarning).toList();
    }
}

