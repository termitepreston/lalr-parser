/*
 * Precomputed data for the Group 9 LALR(1) slide deck.
 *
 * Everything in this file is verified reference data from docs/SPEC.md
 * (sections 11.2, Appendix A, and Appendix B) plus the sample files in
 * samples/.  The deck is not a parser: the interactive demos replay these
 * fixed arrays.  No values are computed from the grammar at runtime.
 */
(function () {
  "use strict";

  var D = (window.LALR_DECK_DATA = {});

  /* ----------------------------- Grammar (a) propagation ----------------------------- */
  /* Appendix A.2/A.3, walked through in seven precomputed stages (0..6). */
  D.propagation = {
    steps: [
      {
        label: "Seed",
        title: "Seed the state-0 kernel with $",
        caption:
          "State 0's kernel item [S' → • S] starts with $; every other kernel lookahead set starts empty. For the propagation computation the item is closed with the dummy lookahead #."
      },
      {
        label: "S-productions",
        title: "Closure inherits the dummy #",
        caption:
          "Closing [S' → • S, #] adds the S-productions with lookahead #: [S → • L = R, #] and [S → • R, #]."
      },
      {
        label: "Spontaneous =",
        title: "FIRST(= R) supplies a real lookahead",
        caption:
          "The suffix = R is not nullable and FIRST(= R) = {=}. That makes = a spontaneous lookahead on [L → • * R] and [L → • id], reached through S → • L = R."
      },
      {
        label: "Propagated #",
        title: "The same L-items are also reached through R",
        caption:
          "S → • R → R → • L reaches the same L-items with the dummy #. A # here is not a final lookahead: it marks a propagation edge from the state-0 kernel."
      },
      {
        label: "Shift on *",
        title: "Both lanes advance to the same kernel item",
        caption:
          "On *, [L → • * R, =] gives state 1 the spontaneous lookahead =, while [L → • * R, #] creates a propagation edge from the state-0 kernel to [L → * • R] in state 1."
      },
      {
        label: "Fixed point",
        title: "The seed $ arrives; state 1 becomes {=, $}",
        caption:
          "The seed $ in state 0 is copied along the propagation edge. State 1's final lookahead set is {=, $}. No # survives into a final set or a table."
      },
      {
        label: "Context matters",
        title: "States 4 and 6 share an item, not a context",
        caption:
          "State 4 and state 6 both contain [R → L •]. In state 4 its final lookahead set is only {$}; in state 6 it is {=, $}. SLR uses FOLLOW(R) = {=, $} for both and creates a conflict in state 4; LALR does not."
      }
    ]
  };

  /* ----------------------------- Grammar (a) parser trace ----------------------------- */
  /* Appendix A.4, LALR(1), input "id = id". step 0 is the initial configuration. */
  D.trace = {
    mode: "LALR(1)",
    grammar: "a",
    input: "id = id",
    rows: [
      {
        step: 0,
        stack: [["s", "0"]],
        input: ["id", "=", "id", "$"],
        action: "shift 2",
        actionKind: "shift",
        lookup: "ACTION[0, id] = s2",
        goto: ""
      },
      {
        step: 1,
        stack: [["s", "0"], ["t", "id"], ["s", "2"]],
        input: ["=", "id", "$"],
        action: "reduce (4) L → id",
        actionKind: "reduce",
        lookup: "ACTION[2, =] = r4",
        goto: "GOTO[0, L] = 4"
      },
      {
        step: 2,
        stack: [["s", "0"], ["t", "L"], ["s", "4"]],
        input: ["=", "id", "$"],
        action: "shift 8",
        actionKind: "shift",
        lookup: "ACTION[4, =] = s8",
        goto: ""
      },
      {
        step: 3,
        stack: [["s", "0"], ["t", "L"], ["s", "4"], ["t", "="], ["s", "8"]],
        input: ["id", "$"],
        action: "shift 2",
        actionKind: "shift",
        lookup: "ACTION[8, id] = s2",
        goto: ""
      },
      {
        step: 4,
        stack: [["s", "0"], ["t", "L"], ["s", "4"], ["t", "="], ["s", "8"], ["t", "id"], ["s", "2"]],
        input: ["$"],
        action: "reduce (4) L → id",
        actionKind: "reduce",
        lookup: "ACTION[2, $] = r4",
        goto: "GOTO[8, L] = 6"
      },
      {
        step: 5,
        stack: [["s", "0"], ["t", "L"], ["s", "4"], ["t", "="], ["s", "8"], ["t", "L"], ["s", "6"]],
        input: ["$"],
        action: "reduce (5) R → L",
        actionKind: "reduce",
        lookup: "ACTION[6, $] = r5",
        goto: "GOTO[8, R] = 9"
      },
      {
        step: 6,
        stack: [["s", "0"], ["t", "L"], ["s", "4"], ["t", "="], ["s", "8"], ["t", "R"], ["s", "9"]],
        input: ["$"],
        action: "reduce (1) S → L = R",
        actionKind: "reduce",
        lookup: "ACTION[9, $] = r1",
        goto: "GOTO[0, S] = 3"
      },
      {
        step: 7,
        stack: [["s", "0"], ["t", "S"], ["s", "3"]],
        input: ["$"],
        action: "accept",
        actionKind: "accept",
        lookup: "ACTION[3, $] = acc",
        goto: ""
      }
    ],
    tree: [
      "S (1)",
      "├── L (4)",
      "│   └── id",
      "├── =",
      "└── R (5)",
      "    └── L (4)",
      "        └── id"
    ]
  };

  /* ----------------------------- Grammar (b) CLR / LALR merge ----------------------------- */
  /* Verified with the reference core: CLR states 4 and 7 merge into LALR state 4. */
  D.merge = {
    clr: {
      caption:
        "Canonical LR(1) keeps the contexts apart: the c-transition after a leads to state 4, after b to state 7. Each cell has one reduction and there are no conflicts.",
      verdict: "0 conflict cells · 14 states",
      cells: [
        { state: "CLR 4", d: "r5", e: "r6", conflict: false },
        { state: "CLR 7", d: "r6", e: "r5", conflict: false }
      ]
    },
    lalr: {
      caption:
        "The same LR(0) core merges the two contexts. On d and e both reductions now fire: the LALR table has 13 states, two reduce/reduce cells, and cannot parse any grammar (b) input.",
      verdict: "2 reduce/reduce cells · 13 states",
      cells: [
        { state: "LALR 4", d: "r5, r6", e: "r5, r6", conflict: true }
      ]
    }
  };

  /* ----------------------------- Appendix B test matrix ----------------------------- */
  /* 26 cases, expected outcomes for SLR(1), LALR(1), and CLR(1). */
  D.cases = [
    { id: "a1", grammar: "a", input: "id = id", validity: "valid", SLR: "blocked", LALR: "accept", CLR: "accept" },
    { id: "a2", grammar: "a", input: "id = * id", validity: "valid", SLR: "blocked", LALR: "accept", CLR: "accept" },
    { id: "a3", grammar: "a", input: "* id = id", validity: "valid", SLR: "blocked", LALR: "accept", CLR: "accept" },
    { id: "a4", grammar: "a", input: "* id", validity: "valid", SLR: "blocked", LALR: "accept", CLR: "accept" },
    { id: "a5", grammar: "a", input: "id =", validity: "invalid", SLR: "blocked", LALR: "reject", CLR: "reject" },
    { id: "a6", grammar: "a", input: "= id", validity: "invalid", SLR: "blocked", LALR: "reject", CLR: "reject" },
    { id: "a7", grammar: "a", input: "id id", validity: "invalid", SLR: "blocked", LALR: "reject", CLR: "reject" },
    { id: "b1", grammar: "b", input: "a c d", validity: "valid", SLR: "blocked", LALR: "blocked", CLR: "accept" },
    { id: "b2", grammar: "b", input: "b c d", validity: "valid", SLR: "blocked", LALR: "blocked", CLR: "accept" },
    { id: "b3", grammar: "b", input: "a c e", validity: "valid", SLR: "blocked", LALR: "blocked", CLR: "accept" },
    { id: "b4", grammar: "b", input: "b c e", validity: "valid", SLR: "blocked", LALR: "blocked", CLR: "accept" },
    { id: "b5", grammar: "b", input: "a c", validity: "invalid", SLR: "blocked", LALR: "blocked", CLR: "reject" },
    { id: "b6", grammar: "b", input: "a c d e", validity: "invalid", SLR: "blocked", LALR: "blocked", CLR: "reject" },
    { id: "c1", grammar: "c", input: "id + id * id", validity: "valid", SLR: "accept", LALR: "accept", CLR: "accept" },
    { id: "c2", grammar: "c", input: "( id + id ) * id", validity: "valid", SLR: "accept", LALR: "accept", CLR: "accept" },
    { id: "c3", grammar: "c", input: "id", validity: "valid", SLR: "accept", LALR: "accept", CLR: "accept" },
    { id: "c4", grammar: "c", input: "id +", validity: "invalid", SLR: "reject", LALR: "reject", CLR: "reject" },
    { id: "c5", grammar: "c", input: "( id", validity: "invalid", SLR: "reject", LALR: "reject", CLR: "reject" },
    { id: "c6", grammar: "c", input: "id id", validity: "invalid", SLR: "reject", LALR: "reject", CLR: "reject" },
    { id: "d1", grammar: "d", input: "", validity: "valid", SLR: "accept", LALR: "accept", CLR: "accept" },
    { id: "d2", grammar: "d", input: "a", validity: "valid", SLR: "accept", LALR: "accept", CLR: "accept" },
    { id: "d3", grammar: "d", input: "b", validity: "valid", SLR: "accept", LALR: "accept", CLR: "accept" },
    { id: "d4", grammar: "d", input: "a b", validity: "valid", SLR: "accept", LALR: "accept", CLR: "accept" },
    { id: "d5", grammar: "d", input: "a a", validity: "invalid", SLR: "reject", LALR: "reject", CLR: "reject" },
    { id: "d6", grammar: "d", input: "b a", validity: "invalid", SLR: "reject", LALR: "reject", CLR: "reject" },
    { id: "d7", grammar: "d", input: "b b", validity: "invalid", SLR: "reject", LALR: "reject", CLR: "reject" }
  ];

  D.summary = {
    SLR: { accept: 7, reject: 6, blocked: 13 },
    LALR: { accept: 11, reject: 9, blocked: 6 },
    CLR: { accept: 15, reject: 11, blocked: 0 }
  };

  /* ----------------------------- Screenshot gallery ----------------------------- */
  D.gallery = {
    grammar: {
      label: "Grammar",
      caption:
        "Type or open BNF, press Analyze, and read the diagnostics beside the numbered augmented grammar.",
      file: "assets/screenshots/lalr-ui-grammar.png"
    },
    itemsets: {
      label: "Item Sets",
      caption:
        "The LALR(1) view names each merged state by its canonical constituents, for example I1,9, and shows the propagation-final lookaheads.",
      file: "assets/screenshots/lalr-ui-itemsets.png"
    },
    tables: {
      label: "Tables",
      caption:
        "SLR(1), LALR(1), and CLR(1) tables. Conflict cells stay visible and are listed with their actions.",
      file: "assets/screenshots/lalr-ui-tables.png"
    },
    parse: {
      label: "Parse",
      caption:
        "Choose a mode, press Simulate, then step, play, or click a row to inspect the current ACTION/GOTO lookup.",
      file: "assets/screenshots/lalr-ui-parse.png"
    }
  };
})();
