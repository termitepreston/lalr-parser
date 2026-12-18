package lalr.core.analysis;

import java.util.Collections;
import java.util.EnumMap;
import java.util.Map;

public final class Comparison {
    private final Map<ParsingMode, TableStats> stats;

    public Comparison(Map<ParsingMode, ParsingTable> tables) {
        EnumMap<ParsingMode, TableStats> result = new EnumMap<>(ParsingMode.class);
        for (ParsingMode mode : ParsingMode.values()) {
            result.put(mode, tables.get(mode).stats());
        }
        this.stats = Collections.unmodifiableMap(result);
    }

    public TableStats stats(ParsingMode mode) {
        return stats.get(mode);
    }

    public Map<ParsingMode, TableStats> all() {
        return stats;
    }
}

