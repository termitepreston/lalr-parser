package lalr.core.analysis;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;

/**
 * Display-oriented mapping between canonical LR(1) states and the LALR(1)
 * states obtained by grouping canonical states with the same LR(0) core.
 *
 * <p>The LALR(1) lookahead sets themselves are computed by the propagation
 * algorithm in {@link LalrLookaheads}; this mapping exists so the user can see
 * which canonical states contribute to each LALR state and is also useful for
 * checking the merged-CLR invariant.</p>
 */
public final class LalrMergeMap {
    private final Map<Integer, List<Integer>> canonicalStatesByLalrState;
    private final Map<Integer, Integer> lalrStateByCanonicalState;

    public LalrMergeMap(Lr0Automaton lr0, Lr1Automaton clr) {
        Objects.requireNonNull(lr0, "lr0");
        Objects.requireNonNull(clr, "clr");

        Map<Set<Lr0Item>, Integer> lr0ByCore = new HashMap<>();
        for (Lr0State state : lr0.states()) {
            lr0ByCore.put(Set.copyOf(state.items()), state.id());
        }

        Map<Integer, List<Integer>> grouped = new LinkedHashMap<>();
        for (Lr0State state : lr0.states()) {
            grouped.put(state.id(), new ArrayList<>());
        }
        Map<Integer, Integer> canonicalToLalr = new HashMap<>();
        for (Lr1State state : clr.states()) {
            Integer lalrStateId = lr0ByCore.get(Set.copyOf(state.coreItems()));
            if (lalrStateId == null) {
                throw new IllegalStateException(
                        "Canonical state " + state.id() + " has no matching LR(0) core");
            }
            grouped.get(lalrStateId).add(state.id());
            canonicalToLalr.put(state.id(), lalrStateId);
        }

        Map<Integer, List<Integer>> immutable = new LinkedHashMap<>();
        for (Lr0State state : lr0.states()) {
            List<Integer> members = grouped.get(state.id());
            if (members.isEmpty()) {
                throw new IllegalStateException(
                        "LALR state " + state.id() + " has no canonical LR(1) constituent");
            }
            members.sort(Integer::compareTo);
            immutable.put(state.id(), List.copyOf(members));
        }
        canonicalStatesByLalrState = Collections.unmodifiableMap(immutable);
        lalrStateByCanonicalState = Collections.unmodifiableMap(canonicalToLalr);
    }

    /** The canonical LR(1) state ids that merge into the given LALR state. */
    public List<Integer> canonicalStates(int lalrStateId) {
        return canonicalStatesByLalrState.getOrDefault(lalrStateId, List.of());
    }

    /** The LALR state whose LR(0) core contains the given canonical state. */
    public int lalrStateOf(int canonicalStateId) {
        Integer lalrStateId = lalrStateByCanonicalState.get(canonicalStateId);
        if (lalrStateId == null) {
            throw new IllegalArgumentException("Unknown canonical state: " + canonicalStateId);
        }
        return lalrStateId;
    }

    public boolean isMerged(int lalrStateId) {
        return canonicalStates(lalrStateId).size() > 1;
    }

    public Map<Integer, List<Integer>> allGroups() {
        return canonicalStatesByLalrState;
    }
}
