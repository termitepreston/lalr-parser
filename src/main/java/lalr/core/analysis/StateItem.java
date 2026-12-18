package lalr.core.analysis;

import java.util.Objects;

public record StateItem(int stateId, Lr0Item item) implements Comparable<StateItem> {
    public StateItem {
        if (stateId < 0) {
            throw new IllegalArgumentException("State id must not be negative");
        }
        Objects.requireNonNull(item, "item");
    }

    @Override
    public int compareTo(StateItem other) {
        int byState = Integer.compare(stateId, other.stateId);
        if (byState != 0) {
            return byState;
        }
        return item.compareTo(other.item);
    }
}

