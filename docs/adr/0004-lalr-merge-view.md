# Display-only LALR merge view and I-state names

GitHub issues #2 and #3 ask the Item Sets phase to name states `I_n` and to show
which canonical CLR(1) states are merged into each LALR(1) state. The production
LALR(1) lookaheads still come from the dummy-lookahead propagation algorithm of
ADR-0002; the new code only groups canonical states by their LR(0) core and uses
that grouping for display, naming, and the existing merged-CLR test invariant.

**Considered Options:** Renaming only the two existing views to `I_n` and leaving
the merge relationship implicit; or building LALR(1) by merging canonical states.
Renaming alone would not satisfy issue #3's visibility requirement. Using the merge
as the production algorithm would violate the requirement that LALR(1) be computed
by propagation, and would change the core's reference results and tests.

**Consequences:** The core stores a display-oriented `LalrMergeMap` from LR(0) state
IDs to canonical-state IDs. The Item Sets phase has a third **LALR(1) items** view;
LALR state headings list their canonical constituents (for example `I_{1,9}`), and
the CLR view identifies the LALR state a canonical state merges into. The LR(0),
CLR(1), and LALR(1) views use the same state numbering and production numbering as
the reference; the Tables and Parse phases keep numeric state indices, and `I`
notation is presentation only. Tests assert the known merge groups and the existing
propagation/merge equality invariant.
