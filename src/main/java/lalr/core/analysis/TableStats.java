package lalr.core.analysis;

public record TableStats(
        int stateCount,
        int shiftReduceConflictCells,
        int reduceReduceConflictCells,
        int totalConflictCells) {
}

