package lalr.core.analysis;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.TreeSet;

import lalr.core.grammar.Grammar;
import lalr.core.grammar.Nonterminal;
import lalr.core.grammar.Terminal;

public final class ParsingTable {
    private final ParsingMode mode;
    private final Grammar grammar;
    private final int stateCount;
    private final List<Terminal> terminalColumns;
    private final List<Nonterminal> gotoColumns;
    private final Map<ActionCell, List<ParserAction>> actions;
    private final Map<GotoCell, Integer> gotos;
    private final List<Conflict> conflicts;
    private final Set<ActionCell> conflictCells;
    private final TableStats stats;
    private final boolean hasUnmodeledMultipleActions;

    ParsingTable(
            ParsingMode mode,
            Grammar grammar,
            int stateCount,
            Map<ActionCell, ? extends Collection<ParserAction>> actionMap,
            Map<GotoCell, Integer> gotoMap) {
        this.mode = Objects.requireNonNull(mode, "mode");
        this.grammar = Objects.requireNonNull(grammar, "grammar");
        this.stateCount = stateCount;
        this.terminalColumns = grammar.actionTerminals();
        this.gotoColumns = grammar.originalNonterminals();

        Map<ActionCell, List<ParserAction>> copiedActions = new LinkedHashMap<>();
        for (Map.Entry<ActionCell, ? extends Collection<ParserAction>> entry : actionMap.entrySet()) {
            TreeSet<ParserAction> sorted = new TreeSet<>(entry.getValue());
            if (!sorted.isEmpty()) {
                copiedActions.put(entry.getKey(), List.copyOf(sorted));
            }
        }
        this.actions = Collections.unmodifiableMap(copiedActions);
        this.gotos = Collections.unmodifiableMap(new LinkedHashMap<>(gotoMap));

        List<Conflict> found = new ArrayList<>();
        Set<ActionCell> srCells = new LinkedHashSet<>();
        Set<ActionCell> rrCells = new LinkedHashSet<>();
        Set<ActionCell> allConflictCells = new LinkedHashSet<>();
        boolean unmodeled = false;

        Map<Terminal, Integer> terminalIndex = new HashMap<>();
        for (int i = 0; i < terminalColumns.size(); i++) {
            terminalIndex.put(terminalColumns.get(i), i);
        }

        for (Map.Entry<ActionCell, List<ParserAction>> entry : copiedActions.entrySet()) {
            List<ParserAction> cellActions = entry.getValue();
            if (cellActions.size() <= 1) {
                continue;
            }
            boolean hasShift = cellActions.stream().anyMatch(ParserAction::isShift);
            Set<Integer> reduces = new TreeSet<>();
            boolean hasAccept = false;
            for (ParserAction action : cellActions) {
                if (action.isReduce()) {
                    reduces.add(action.target());
                } else if (action.isAccept()) {
                    hasAccept = true;
                }
            }
            boolean hasReduce = !reduces.isEmpty();
            boolean modeled = false;
            if (hasShift && hasReduce) {
                modeled = true;
                srCells.add(entry.getKey());
                allConflictCells.add(entry.getKey());
                found.add(new Conflict(
                        entry.getKey().state(),
                        entry.getKey().lookahead(),
                        cellActions,
                        ConflictType.SHIFT_REDUCE));
            }
            if (reduces.size() >= 2) {
                modeled = true;
                rrCells.add(entry.getKey());
                allConflictCells.add(entry.getKey());
                found.add(new Conflict(
                        entry.getKey().state(),
                        entry.getKey().lookahead(),
                        cellActions,
                        ConflictType.REDUCE_REDUCE));
            }
            if (!modeled || hasAccept) {
                unmodeled = true;
            }
        }

        Comparator<Conflict> conflictComparator = Comparator
                .comparingInt(Conflict::state)
                .thenComparingInt(conflict -> terminalIndex.getOrDefault(conflict.lookahead(), Integer.MAX_VALUE))
                .thenComparing(conflict -> conflict.type().ordinal());
        found.sort(conflictComparator);
        this.conflicts = List.copyOf(found);
        this.conflictCells = Collections.unmodifiableSet(allConflictCells);
        this.hasUnmodeledMultipleActions = unmodeled;
        this.stats = new TableStats(
                stateCount,
                srCells.size(),
                rrCells.size(),
                allConflictCells.size());
    }

    public ParsingMode mode() {
        return mode;
    }

    public Grammar grammar() {
        return grammar;
    }

    public int stateCount() {
        return stateCount;
    }

    public List<Terminal> terminalColumns() {
        return terminalColumns;
    }

    public List<Nonterminal> gotoColumns() {
        return gotoColumns;
    }

    public Map<ActionCell, List<ParserAction>> actionCells() {
        return actions;
    }

    public List<ParserAction> actionsFor(int state, Terminal lookahead) {
        return actions.getOrDefault(new ActionCell(state, lookahead), List.of());
    }

    public Integer gotoFor(int state, Nonterminal nonterminal) {
        return gotos.get(new GotoCell(state, nonterminal));
    }

    public Map<GotoCell, Integer> gotoCells() {
        return gotos;
    }

    public List<Conflict> conflicts() {
        return conflicts;
    }

    public Set<ActionCell> conflictCells() {
        return conflictCells;
    }

    public TableStats stats() {
        return stats;
    }

    public boolean hasConflicts() {
        return !conflicts.isEmpty();
    }

    public boolean hasUnmodeledMultipleActions() {
        return hasUnmodeledMultipleActions;
    }

    /**
     * A mode can be simulated only when the table has no modeled conflicts and
     * no other multi-action cell. The latter is outside the assignment's
     * conflict model and is treated conservatively.
     */
    public boolean isParseable() {
        return !hasConflicts() && !hasUnmodeledMultipleActions;
    }

    public int actionCellCount() {
        return actions.size();
    }

    public int gotoCellCount() {
        return gotos.size();
    }
}

