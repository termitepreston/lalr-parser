# Required CLR(1) comparison and parser mode

We make canonical LR(1) (CLR(1)) construction and a CLR(1) parser mode required rather than the assignment's optional comparison. Grammar (b) is LR(1) but not LALR(1): its SLR and LALR tables both have the two reduce/reduce cells, so only canonical CLR(1) can parse its valid strings and demonstrate the distinction the assignment asks the slide deck and comparison to show.

**Considered Options:** Keeping CLR(1) optional and showing only the LALR reduce/reduce conflicts. That would satisfy the letter of the assignment but would leave grammar (b) with no successful parse mode, making its valid/invalid test cases and the CLR comparison impossible to exercise.

**Consequences:** The core implements a canonical LR(1) automaton and table in addition to LR(0), SLR(1), and LALR(1), and the Parse phase offers CLR(1) as a selectable mode. Grammar (c) illustrates the extra size: 22 canonical states against 12 LR(0)/SLR/LALR states. The CLR-to-LALR merge grouping is also shown in the Item Sets phase as a display feature under [ADR-0004](0004-lalr-merge-view.md); it is still not the production LALR computation.
