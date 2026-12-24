# Group 9 — LALR(1) Parser: Software Specification

**Version:** 1.3  
**Date:** 2026-12-24  
**Status:** Approved for implementation; incorporates the issue-driven amendments for issues #1–#9

**Requirement source:** [Compiler Design - Initial Requirements.pdf](<Compiler Design - Initial Requirements.pdf>), plus the project owner's GitHub issues #1–#9 (2026-12-23–24)

**Companion documents:** [GLOSSARY.md](../GLOSSARY.md), [ADR-0001](adr/0001-java-swing-flatlaf-stack.md), [ADR-0002](adr/0002-required-clr-comparison.md), [ADR-0003](adr/0003-appearance-and-fonts.md), [ADR-0004](adr/0004-lalr-merge-view.md)

This specification is the agreed elaboration of the Group 9 assignment. It is normative for implementation and acceptance. It resolves the open details of the assignment; where a course-supplied "General Rules" document later defines a different grammar input format, that document takes precedence for the grammar format, and this specification must be updated accordingly. The project owner approved the consolidated design summary on 2026-12-18 and the issue-driven amendments on 2026-12-23 and 2026-12-24; this document is its detailed elaboration.

The specification is a design document. It does not itself deliver the application source code, automated tests, user guide, test report, or slide deck.

## Contents

1. [Purpose and scope](#1-purpose-and-scope)
2. [Conventions](#2-conventions)
3. [Product overview and workflow](#3-product-overview-and-workflow)
4. [Grammar source language and Grammar Reader](#4-grammar-source-language-and-grammar-reader)
5. [Input strings and markers](#5-input-strings-and-markers)
6. [Analysis semantics and algorithms](#6-analysis-semantics-and-algorithms)
7. [User interface](#7-user-interface)
8. [Files, editors, samples, and tab behavior](#8-files-editors-samples-and-tab-behavior)
9. [Architecture, build, and dependencies](#9-architecture-build-and-dependencies)
10. [Non-functional requirements](#10-non-functional-requirements)
11. [Verification and acceptance](#11-verification-and-acceptance)
12. [Deliverables and delivery constraints](#12-deliverables-and-delivery-constraints)
13. [Out of scope and limitations](#13-out-of-scope-and-limitations)
14. [Decisions, glossary, and references](#14-decisions-glossary-and-references)
15. [Appendix A — Reference results and worked examples](#appendix-a-reference-results-and-worked-examples)
16. [Appendix B — Grammar and test-case matrix](#appendix-b-grammar-and-test-case-matrix)

## 1. Purpose and scope

### 1.1 Purpose

Build one desktop application that:

- reads a context-free grammar in the defined common grammar format;
- augments the grammar and computes its FIRST and FOLLOW sets;
- constructs the LR(0) automaton and exposes each state's kernel items;
- computes LALR(1) lookaheads by the dummy-lookahead propagation algorithm;
- constructs SLR(1), LALR(1), and canonical LR(1) (CLR(1)) parsing tables and detects conflicts;
- parses token strings with a stack-driven LR parser, records every configuration, and supports interactive playback;
- constructs and displays a parse tree after a successful parse; and
- compares state counts and conflicts across SLR(1), LALR(1), and CLR(1), with an emphasis on LALR(1).

The application is a single-user desktop program. It does not use a parser generator and does not generate code for its input grammar.

### 1.2 Scope

The specification covers:

- the grammar source language and the hand-written recursive-descent reader;
- input-string tokenization and the reserved markers;
- the analysis pipeline and the algorithms used by the application;
- the graphical user interface, rendering, and interactive parse simulation;
- bundled fonts, the light/dark appearance system, the icon set, progress
  indicators, and the settings surface introduced by issues #4 and #7;
- the I-state naming and CLR-to-LALR merge display introduced by issues #2 and #3;
- portable Windows and Linux builds and their GitHub Releases distribution
  introduced by issue #9;
- file and editor behavior;
- the architecture, dependencies, and non-functional requirements;
- automated and manual verification;
- the remaining assignment deliverables: user guide, test report, an
  implementation-focused interactive slide deck, the developer-level
  Typst/Fletcher workflow poster, and the project license; and
- the explicit exclusions and limitations.

### 1.3 Precedence and interpretation

The assignment PDF is the source of the requirements. This specification is the agreed interpretation of those requirements. The glossary in [GLOSSARY.md](../GLOSSARY.md) is normative for domain terminology. The two architecture decision records listed above explain the two non-obvious choices that are hard to reverse. If the course's "General Rules" become available and differ from §4, §4 is replaced by the course format; all other requirements remain.

### 1.4 Delimitation

No source code, automated tests, grammar/input sample files, user-guide prose, test-report prose, or slide deck is written in the session that produced this specification. Their required content and acceptance criteria are specified here. The assignment's team role assignments and calendar schedule are also outside this specification, although the assignment's presentation and participation constraints are retained in §12.

## 2. Conventions

### 2.1 Normative language

The key words **MUST**, **MUST NOT**, **REQUIRED**, **SHALL**, **SHALL NOT**, **SHOULD**, **SHOULD NOT**, **RECOMMENDED**, **MAY**, and **OPTIONAL** are to be interpreted as described in RFC 2119.

### 2.2 Notational conventions

- `$` is the end-of-input marker. It is formal, reserved, and is not a terminal of the grammar.
- `#` is the dummy lookahead used only by the LALR lookahead-propagation computation. It is not a terminal, is not in final lookahead sets, and is not in the input string.
- `ε` denotes the empty string.
- Nonterminals are written with capitals and primes, e.g. `S`, `S'`, `E`.
- `[A → α • β]` is an LR(0) item. `[A → α • β, a]` is a canonical LR(1) item. The dot marks the parse position.
- `S'` is the augmented start symbol; §4.4 defines how it is chosen if the spelling is already in use. Production 0 is `S' → <original start symbol>`. The original start symbol is the left-hand side of the first production in the grammar source.
- In the notation of this document, `S'` denotes the chosen augmented start symbol; if a fresh name such as `S''` is required, substitute it in this and all other item/state notation.
- Production numbers start at 0 for the augmented production and run 1..n for the source productions, in source order. The exact numbering rule is in §4.7.
- State numbers and all display orders follow the reference ordering in §6.9.
- A **grammar analysis** is one grammar, its current input string and parser mode, and all results computed for it. It is the unit represented by one horizontal top-level tab.

### 2.3 Whitespace and encoding

Unless explicitly stated otherwise, whitespace means Unicode whitespace. Grammar and input files are UTF-8 text. An optional UTF-8 byte-order mark at the start of a grammar file is ignored. LF and CRLF line endings are accepted. Tokens are compared literally and case-sensitively.

## 3. Product overview and workflow

### 3.1 Product surfaces

The product is one Swing application with:

- a menu bar with **File**, **Samples**, **Settings**, and **Help** menus;
- a top row of **horizontal analysis tabs**, one per grammar analysis;
- within each analysis, a **vertical phase strip** with the eight phases listed in §3.1;
- plain-text editors for the grammar and the input string;
- read-only analysis views, the DFA canvases, the parse-tree canvas, the trace table, and the comparison summary; and
- a status area with operation messages, an analysis progress indicator, and the
  appearance switch.

The vertical phases are, in order:

1. **Grammar**
2. **FIRST**
3. **Item Sets**
4. **Lookaheads**
5. **Tables**
6. **Parse**
7. **Parse Tree**
8. **Compare**

### 3.2 Primary workflow

1. The application opens with one blank Untitled analysis tab. No sample is opened automatically.
2. The user types or loads a grammar in the Grammar phase and presses **Analyze**.
3. If the grammar has hard errors, they are shown in the Grammar phase (syntax errors with line and column); all result phases are empty placeholders and Parse is disabled. If the grammar is valid, warnings may be shown and the complete grammar analysis is computed.
4. The user inspects FIRST, Item Sets, Lookaheads, Tables, and Compare. Every displayed production is LaTeX-typeset; the editors remain plain text.
5. In the Parse phase the user enters or loads an input string, selects LALR(1), CLR(1), or SLR(1), and presses **Simulate**.
6. A conflicted selected table blocks parsing. Otherwise the deterministic parse is computed and the interactive replay starts paused at step 0.
7. When the replay reaches **accept**, the Parse Tree phase is populated and a **View parse tree** action is offered.
8. Examples and test inputs are available from the Samples menu and the Parse-phase test-input selector. Loading them does not run Analyze or Simulate automatically.
9. Grammar and input buffers may be saved back to files; analysis results, traces, and parse trees are not exported.

The **Settings** menu and the status-bar switch change typography and the light/dark
theme without changing the grammar, input, tables, trace, or tree. Appearance
preferences are independent of analysis state.

### 3.3 User-facing invariants

- Each top-level tab is independent. Results and input never leak between analyses.
- The grammar analysis is explicit: no analysis is triggered by typing, loading a file, or switching tabs.
- A grammar edit invalidates every result in that analysis. An input-string or parser-mode change invalidates only the current simulation/trace and the parse tree.
- Conflicts are reported and highlighted; they are never resolved by precedence declarations or by an implicit choice.
- The application always displays the grammar analysis computed for the current grammar buffer. Stale results are never shown as current.

## 4. Grammar source language and Grammar Reader

### 4.1 Source structure

The grammar source is line-oriented.

- A grammar consists of one or more **production lines**. A line containing only whitespace or only a comment is ignored.
- Each remaining physical line contains exactly one production declaration. There are no line continuations and the semicolon is not syntax.
- Comments begin with `#` outside a quoted terminal and extend to the end of the line.
- The first production line's left-hand side is the **start symbol**.
- The source is UTF-8. The nonterminal identifier pattern uses ASCII letters; terminal spellings may contain Unicode characters.

### 4.2 Lexical classes

| Class | Rule |
|---|---|
| **Nonterminal** | An unquoted token matching `[A-Z][A-Za-z0-9_']*`. This pattern is the complete definition of a nonterminal token in the source language. |
| **Arrow** | The two-character sequence `->` or the single character `→`. Structural, not a terminal. |
| **Alternative separator** | `\|`, structural, not a terminal. |
| **Quoted terminal** | A double-quoted token: `"` followed by one or more characters that are not whitespace, not a newline, and not `"`, then `"`. The delimiters are not part of the terminal name. No escape sequences are recognized. The exact names `$` and `#` are reserved even in quoted form. |
| **Epsilon marker** | An unquoted token exactly `eps`, `epsilon`, or `ε`. Valid only as the sole symbol of an alternative. |
| **Unquoted terminal** | Any other unquoted token that is not an arrow, not `\|`, not a comment, not an epsilon marker, and not an exact reserved marker. It must not start with an uppercase ASCII letter unless it is a valid nonterminal. |
| **Comment** | `#` outside a quoted terminal, through the end of the physical line. A `#` inside a quoted terminal is part of the terminal. |
| **Reserved marker** | The exact terminal spellings `$` and `#`. They may not be terminals in any form. Longer quoted spellings that contain these characters are not markers. |

Additional lexical rules:

- The arrow and `|` are structural wherever they occur outside a quoted terminal. A terminal whose spelling contains `->`, `→`, `|`, or an unquoted `#` must be written in quotes.
- A quote character begins a quoted terminal only at the start of a token; quoted terminals must be separated from neighboring RHS symbols by whitespace. A malformed quote is a syntax error.
- Except for the structural `|` and the arrow, RHS symbols are separated by whitespace. In particular, an expression must be written `E -> E + T`, not `E->E+T`; the latter's RHS token begins with an uppercase letter and is not a valid nonterminal.
- Terminal and nonterminal names are case-sensitive.
- No spelling may be used for both a terminal and a nonterminal. This is a validation error, not a syntax error. Terminal identity is the token spelling; quoting is only a source delimiter.
- The augmented start symbol is chosen so that its spelling is used by neither a terminal nor a nonterminal.

### 4.3 Production declarations

A production declaration has the form:

```text
LHS arrow alternative ( "|" alternative )*
```

The left-hand side MUST be a single nonterminal. An alternative is either the epsilon marker alone or one or more RHS symbols.

- An empty alternative (for example `A ->` or `A -> a |`) is a hard error.
- The epsilon marker MUST be the only symbol in its alternative. `A -> a eps B` and `A -> eps eps` are hard errors.
- Multiple lines may define the same left-hand side. An exact duplicate production, after expanding alternatives and normalizing epsilon, is a hard error.
- The grammar is not required to be unambiguous or reduced. Unreachable and non-productive nonterminals are warnings; see §4.6.

### 4.4 Start symbol and augmentation

- The original start symbol is the left-hand side of the first production.
- The augmented start symbol is literally `S'`, unless `S'` is already used by a nonterminal or terminal in the grammar. In that case use the first unused name in the sequence `S''`, `S'''`, ... . The augmented start symbol is never one of the original symbols.
- The augmented grammar adds production 0: `S' -> <original start symbol>`.
- The augmented start symbol is a normal nonterminal to the analysis, but it is not a parse-tree root. The parse-tree root is the original start symbol.
- The augmented start symbol has no left-hand-side productions other than production 0 and is never printed in the GOTO table (see §6.6).

### 4.5 Grammar Reader implementation

The Grammar Reader MUST be a **hand-written recursive-descent parser** for the grammar-definition language described in §§4.1–4.4. It MUST NOT be generated by a parser generator, and it MUST NOT rely on an external grammar-reading library. It MUST report syntax errors with line and column.

The reader performs two stages:

1. **Syntactic reading.** It scans each physical line, recognizes comments, quoted terminals, arrows, and alternatives, and builds the production structure. The recursive-descent parser is used for this grammar-definition language; this is the only use of recursive descent in the product.
2. **Semantic validation.** It resolves terminals and nonterminals, checks name collisions, verifies that each RHS nonterminal has at least one production, rejects duplicate productions, and computes the reachability/productive warnings.

The Grammar Reader MUST NOT parse the object-language input string. The input string is tokenized by whitespace and parsed only by the selected LR parser (§6.7).

### 4.6 Validation, errors, and warnings

All hard errors prevent grammar analysis: no augmented grammar, automata, tables, comparison, parser, trace, or parse tree is produced from an erroneous grammar. The application MUST show the errors with line and column where applicable and MUST present the results phases as empty placeholders.

| Class | Condition | Severity |
|---|---|---|
| Syntax error | Malformed production, missing or repeated arrow, malformed quote, invalid uppercase-initial token, misused structural character, or another violation of §§4.1–4.3 | Hard error |
| Empty grammar | No production lines | Hard error |
| Invalid left-hand side | A left-hand side that is not a nonterminal | Hard error |
| Undefined nonterminal | A nonterminal used in a right-hand side has no production of its own | Hard error |
| Empty alternative | An alternative with no symbols | Hard error |
| Mixed epsilon | An epsilon marker is combined with another symbol or another epsilon marker | Hard error |
| Duplicate production | Two productions with the same left-hand side and the same right-hand side after epsilon normalization | Hard error |
| Reserved terminal | A terminal whose exact spelling is `$` or `#`, quoted or unquoted | Hard error |
| Spelling collision | One spelling is used for both a terminal and a nonterminal | Hard error |
| Unreachable nonterminal | A nonterminal that is not reachable from the start symbol | Warning only |
| Non-productive nonterminal | A nonterminal that cannot derive any terminal string | Warning only |

Warnings MUST NOT block analysis. They MUST be displayed in the Grammar phase and must not prevent any result from being computed. A nonterminal is productive when it can derive a string containing only terminals (possibly the empty string). A nonterminal is reachable when it occurs in a sentential form derivable from the start symbol. The augmented start symbol is not reported as unreachable or non-productive merely because of its synthetic nature; warnings are evaluated on the original grammar plus its augmentation in the natural way.

### 4.7 Production numbering and display

- Production 0 is the augmented production.
- Source productions are numbered 1..n in source order. Each `|` alternative is a separate production, in left-to-right order. Repeated left-hand-side lines keep their source order.
- Every displayed production has its number, including production 0. Production numbers are referenced by reduce actions and by item labels.
- The Grammar phase's Augmented grammar view MUST show `(0) <augmented start> -> <start>`, followed by the numbered source productions. Every displayed production is LaTeX-typeset (§7.11). An alternative containing epsilon is shown with `ε`.
- Terminals and nonterminals are displayed with their spelling; quoted terminals are displayed without their source quotes. A terminal whose spelling is visually ambiguous must be readable in context through its use in productions or through the table's column headers.

### 4.8 Grammar files

Grammar files are plain text with a recommended extension `.bnf`. The file chooser accepts any text file, not only `.bnf`. The file's entire text is the grammar buffer. Saving writes the buffer exactly as text. A grammar file with syntax errors can still be opened, edited, and saved; it simply cannot be analyzed until corrected.

## 5. Input strings and markers

### 5.1 Input string

An input string is a sequence of **tokens** supplied by the user in the Parse phase's input editor or loaded from an input file. Input files are plain text with a recommended extension `.txt`.

- Tokens are separated by any whitespace. Blank lines and multiple spaces do not create tokens.
- An empty input string (or whitespace-only input) is valid input; it represents the empty token sequence.
- There is no lexical analysis. Each token is matched literally and case-sensitively against a grammar terminal spelling after the source quotes are removed from that spelling.
- The input string may be empty even when the grammar does not derive the empty string; the parser then reports a parse error.
- The input string MUST be tokenized when the simulation starts, not at text-entry time. This permits intermediate invalid text while editing.

### 5.2 End marker and reserved markers

- The parser automatically appends the end marker `$` to the token sequence before parsing. The user does not type `$`.
- The exact token `$` and the exact token `#` are reserved. If either appears in the input string, the application MUST reject the input before parsing with a clear message. They are never ordinary tokens.
- A token that merely contains `$` or `#` as part of a longer spelling is not a marker; it is matched against terminal spellings normally if the grammar uses such a terminal (for example, a quoted terminal `"a#b"`).
- `#` is never part of final lookahead sets or the ACTION table. It appears only in lookahead-propagation computation and display.

### 5.3 Input behavior

- Changing the input string invalidates the current simulation, trace, and parse tree, but not the grammar analysis, its tables, or the comparison.
- Selecting a different parser mode also invalidates the current simulation, trace, and parse tree.
- The application MUST be able to show a parse error for a token that matches no grammar terminal. The error identifies the token, its position in the token sequence, the current parser state, and the fact that no action exists. A parse error is a normal parser outcome, not a crash.
- If the selected table has any conflict, the input string is not parsed at all; the Parse phase reports that the mode is blocked. This applies even if the particular input might have followed only conflict-free cells.

## 6. Analysis semantics and algorithms

### 6.1 Pipeline and stored results

For a grammar that passes validation, **Analyze** computes and stores, for the analysis:

1. the augmented grammar and its numbered productions;
2. nullable status, FIRST sets, and FOLLOW sets;
3. the LR(0) automaton, including each state's kernel items and all transition edges;
4. the canonical CLR(1) automaton and its item sets and transitions;
5. the LALR(1) final lookahead sets for kernel items and the propagation relationships;
6. the SLR(1), LALR(1), and CLR(1) parsing tables and their conflicts;
7. the comparison summary; and
8. the display-only grouping of canonical CLR(1) states by shared LR(0) core, used
   to name and explain LALR(1) states in the Item Sets phase.

All three tables MUST be built even when one or more of them has conflicts. Conflicts are results, not analysis failures. A grammar with warnings is analyzed normally.

The parser, trace, parse tree, and simulation are computed only when the user presses **Simulate** in the Parse phase; they are not part of Analyze. The comparison is computed from the tables at Analyze time and does not depend on the input string.

The LALR(1) lookaheads MUST be computed by the propagation algorithm in §6.5, not by building canonical LR(1) states and merging their lookaheads. Merged-CLR lookaheads are used only as an automated-test invariant (§11.3).

A grammar edit invalidates and clears all stored results for the analysis. An input-string or parser-mode change clears only the simulation, trace, and parse tree.

### 6.2 FIRST, nullable, and FOLLOW

**Nullable and FIRST.** A terminal `a` has FIRST set `{a}`. For a nonterminal `A`, FIRST(A) is the least fixed point of:

- for every production `A → X1 X2 ... Xk`, add `FIRST(Xi)` for each `i` up to and including the first non-nullable `Xi`, stopping after that symbol; and
- if every symbol of a right-hand side is nullable, or the right-hand side is `ε`, include `ε` in FIRST(A).

For a sequence `α`, FIRST(α) is similar: take the FIRST sets of its symbols in order, stopping at the first non-nullable symbol; if the entire sequence is nullable, include `ε`. `ε` is not a lookahead. `$` is treated as a terminal for the purposes of FIRST sets of LR(1) lookahead expressions.

The FIRST phase MUST display FIRST(A) for every nonterminal in the reference nonterminal order, including the augmented start symbol. A nonterminal's set shows `ε` exactly when that nonterminal is nullable. A terminal's FIRST set is itself and is not shown as a separate row.

**FOLLOW.** FOLLOW(A) for original nonterminals is the least fixed point of:

- `$` is in FOLLOW(original start symbol);
- for every production `A → α B β`, every terminal in `FIRST(β)` except `ε` is in FOLLOW(B), and if `β` is nullable, FOLLOW(A) is a subset of FOLLOW(B).

FOLLOW sets are computed for the SLR(1) comparison and are displayed in the Tables phase's SLR view for the original nonterminals, in reference nonterminal order. The augmented start symbol does not receive a FOLLOW row; production 0 produces the accept action rather than a reduce action.

### 6.3 LR(0) automaton and kernels

An LR(0) item is `[A → α • β]`. The initial LR(0) item is `[S' → • S]`, where `S` is the original start symbol and `S'` is the chosen augmented start symbol.

Closure and GOTO are the standard operations:

```text
closure(I):
  repeat until no change:
    for each [A -> α • B β] in I and each production B -> γ:
      add [B -> • γ] to I

goto(I, X):
  return closure({ [A -> α X • β] : [A -> α • X β] in I })
```

The LR(0) automaton is the set of states closed under GOTO, starting from `closure({[S' → • S]})`. Transitions are labeled by grammar symbols.

The **kernel** of a state is:

- for state 0, `{[S' → • S]}`;
- for every other state, the set of items produced by any GOTO transition into the state.

The kernel items are therefore the state-0 augmented item plus all items whose dot is not at the left end of the right-hand side. The remaining items are **closure items**. The Item Sets phase shows the kernel items as the primary list and may show closure items through the **Show closure** toggle. The full item set (kernel plus closure) is the **state core** used when comparing with CLR states and when presenting the state's complete contents.

An epsilon production `A → ε` is represented by the LR(0) item `[A → •]`. It is a closure item and is completed; it reduces on its lookahead set.

The LR(0) states are the states used by SLR(1) and LALR(1). The LR(0) automaton is not merged or rebuilt for LALR(1).

### 6.4 Canonical CLR(1) automaton

A canonical LR(1) item is `[A → α • β, a]`, where `a` is one lookahead terminal or `$`. Its closure rule is:

```text
for each [A -> α • B β, a] in I and each production B -> γ:
  for each b in FIRST(β a):
    add [B -> • γ, b] to I
```

Here `FIRST(β a)` treats `a` as a terminal and applies the nullable rule to the sequence `β a`: if `β` is nullable, `a` is included. The initial item is `[S' → • S, $]`.

The canonical LR(1) automaton uses the same GOTO operation and fixed-point closure, with its own state set and its own BFS state numbering. It is displayed in the Item Sets phase as full LR(1) item sets under the `I_n` state naming of §7.4. The canonical CLR(1) states are not the LALR(1) states; CLR(1) may split states that LALR(1) merges.

### 6.5 LALR(1) lookahead propagation

This section defines the required computation of LALR(1) lookaheads.

**Seed and final sets.** The final lookahead set of a kernel item is stored per `(LR(0) state, kernel item)`. Initialize all such sets to empty. Seed the state-0 kernel item `[S' → • S]` with `$`. The final sets will contain only terminals and `$`; `#` is never a final lookahead.

**Spontaneous and propagated lookaheads.** For every LR(0) state `I` and every kernel item `K = [A → α • β]` in `I`, compute the canonical LR(1) closure of the single item `[K, #]`, using the closure rule of §6.4 with `#` as the lookahead symbol. For every item `[B → γ • X δ, c]` in that closure, let `J = GOTO(I, X)` and let `K' = [B → γ X • δ]` be the resulting kernel item of `J`. Then:

- if `c` is not `#`, `c` is a **spontaneous lookahead** supplied to `K'` along this transition edge;
- if `c` is `#`, the edge is a **propagation edge** from `K` in `I` to `K'` in `J`.

Multiple closure derivations may produce the same edge; aggregate the spontaneous lookaheads and record the edge once. For every target kernel item, initialize its final lookahead set with all spontaneous lookaheads and with its seed if it is the state-0 start item.

**Fixed-point propagation.** Copy lookahead sets along propagation edges until no set changes:

```text
repeat until no final set changes:
  for each propagation edge (source kernel item, target kernel item):
    if source's final lookahead set is not a subset of target's:
      add source's final lookahead set to target's
```

The final lookahead sets of all kernel items are the result. The repeated-copy loop MUST be implemented; the state of the sets at intermediate rounds is not a separate required output.

**Using the lookaheads in the LALR(1) table.** To construct the LALR(1) table, take each LR(0) state; start from its kernel items with their final lookahead sets and compute the canonical LR(1) closure. Every completed item in that closure supplies a reduce action on each of its lookaheads. The state's transitions on terminals and nonterminals are the LR(0) transitions. This supplies the reduce actions for epsilon and other closure items that are not kernel items. Acceptance is supplied by the completed augmented start item on `$`, not by a reduce action for production 0.

**Display.** The Lookaheads phase displays:

- a propagation table with one row per edge: source state and kernel item, transition symbol, target state and kernel item, the spontaneous lookaheads supplied along that edge, and whether `#` propagation occurs along it; and
- a final lookahead table with one row per kernel item: state, kernel item, and final lookahead set. The **Show closure** option may add rows for non-kernel items with their closure-derived lookahead sets.

Rows and sets are ordered by §6.9. The dummy symbol `#` appears only in the propagation computation and, as an indicator, in the propagation table. It is not shown as a member of a final lookahead set.

**Cross-check invariant.** For every grammar, the final LALR(1) lookahead sets MUST equal the sets obtained by constructing the canonical LR(1) automaton, merging CLR states that have the same LR(0) state core, and taking the union of the lookaheads of the merged items. This is an automated-test invariant only; the production computation MUST remain the propagation algorithm above. The worked example for grammar (a) is in Appendix A.

**Item-set display.** The Item Sets phase also presents a LALR(1) view. For display,
each LALR(1) state is named by the canonical CLR(1) state IDs that share its LR(0)
core, e.g. `I_{1,9}` for the canonical states 1 and 9. The view shows the final
lookaheads computed by the propagation algorithm, together with the constituent
canonical state list. This grouping is not used to compute the LALR(1) lookaheads,
table, parser, or trace; it only makes the merge relationship visible.

### 6.6 Parsing table construction

All tables have rows numbered by parser state. Each has an ACTION part keyed by terminals and `$`, and a GOTO part keyed by original nonterminals. The augmented start symbol is not a GOTO column.

For every mode, a state has a transition on a terminal `a` to the `goto(state, a)` state when that transition exists. A completed item supplies the mode-specific reduce actions:

- **SLR(1):** use the LR(0) automaton. For every completed item `[A → α •]` in state `I`, add `reduce p` for each `a` in `FOLLOW(A)` for the production `A → α` numbered `p`. The action is added for each original production, not for production 0.
- **CLR(1):** use the canonical LR(1) states. For every completed item `[A → α •, a]`, add `reduce p` for lookahead `a`.
- **LALR(1):** use the LR(0) states and the final lookahead sets from §6.5. Compute the LR(1) closure as described there and add the reduce actions from its completed items.

For every mode:

- `ACCEPT` is added on `$` in the state containing `[S' → S •]` (or the corresponding LR(1) item with lookahead `$`). Production 0 is never a reduce action.
- The shift target is the state reached by the terminal transition. The GOTO entry for a nonterminal is the state reached by that nonterminal transition.
- If multiple actions are produced for the same ACTION cell, they are all stored. The cell is a conflict.
- `#` is never a column, entry, or lookahead in a parsing table.

The display notation is `sN` for shift to state `N`, `rP` for reduce by production `P`, `acc` for accept, and a blank cell for error/no action. Multiple actions in a cell are separated by commas. Every production number and state number in a table is the reference numbering.

### 6.7 Stack parser, trace, and parse tree

The parser is stack-driven and works against any one of the three tables. It is used in the mode selected in the Parse phase.

**Configuration.** The parser starts with state stack `[0]` and the token sequence followed by `$`. The current state is the top of the state stack. The stack is the alternating sequence of parser states and grammar symbols, with the bottom state at the left and the top at the right.

**Action loop.**

```text
repeat:
  s = top state
  a = current input token (possibly $)
  entry = ACTION[s, a]
  if entry is shift t:
    push a and then state t onto the stack
    advance input
  if entry is reduce p:
    let A -> α be production p
    pop |α| grammar symbols and their states from the stack
    push A and then GOTO[top state, A]
  if entry is accept:
    stop with accept
  if there is no action:
    stop with error
```

Pushing a shift or applying a reduction is a single parser action. The parser stops on accept or on the first error. A conflicted table never runs.

**Trace.** The trace table has the columns `Step`, `Stack`, `Input`, and `Action`. For each configuration before an action, record the stack, the remaining input, and that action. Action entries MUST use `shift N`, `reduce (p) A → α`, `accept`, or `error`, where `p` is the production number and `A → α` is that production. Step 0 is the initial configuration with the first pending action. The final recorded row is the one whose action is `accept` or `error`; there is no row after accept or error. The input column always includes the automatically appended `$`. The stack column shows states and grammar symbols in their stack order. States must be visually distinguishable from grammar symbols even if a terminal spelling resembles a state number.

The trace is computed in full when the user presses Simulate. The interactive controls in §7.8 replay it; they do not recompute the parser. Each step applies exactly the action shown in the current row and moves to the next row. Clicking a row jumps to that row. A blocked mode has no trace.

**Parse tree.** A parallel node stack is maintained. On a shift, push a leaf for the shifted token. On a reduce of production `p: A → X1 ... Xk`, pop `k` nodes, create an internal node labeled `A` with production number `p` and those children in order, and push it. If `k = 0` (an epsilon production), create the internal node with one explicit ε leaf child. On accept, the node stack contains the node for the original start symbol; that node is the parse tree rooted at the original start symbol. The augmented production 0 and `$` do not appear in the tree. Production numbers MUST label internal nodes. The tree is available only after accept; an error or a blocked mode yields no tree.

### 6.8 Conflicts and comparison

A **conflict cell** is an ACTION cell that contains a shift/reduce conflict or a reduce/reduce conflict. It is impossible for GOTO to be a conflict. The assignment's two conflict types are:

- **shift/reduce:** the cell contains at least one shift and at least one reduce;
- **reduce/reduce:** the cell contains at least two distinct reduce actions (distinct production numbers).

**Counting rules.** For each mode, count:

- the number of ACTION cells with a shift/reduce conflict;
- the number of ACTION cells with a reduce/reduce conflict;
- the number of distinct ACTION cells that contain either conflict type.

A cell with both a shift and two or more reduces counts in both the shift/reduce count and the reduce/reduce count, but only once in the total distinct count. The comparison does not count GOTO cells.

**Blocking.** A mode is parseable only when its table has zero conflict cells. The Parse phase MUST not produce a trace or tree for a mode with any conflict. This policy is independent of the particular input string.

**Compare phase.** The comparison MUST show one column per mode, SLR(1), LALR(1), and CLR(1), with:

- number of states;
- shift/reduce conflict cells;
- reduce/reduce conflict cells;
- total distinct conflict cells.

The SLR(1) and LALR(1) state counts are equal to the LR(0) state count; the CLR(1) state count is its canonical automaton's state count. The Compare phase does not show per-input accept/reject outcomes; those belong to the Parse mode selector. Conflict details (state, lookahead, actions, type) are shown in the Tables phase for each mode.

### 6.9 Deterministic reference ordering

The following ordering is normative for displayed results, tests, and the reference data in Appendix A:

- **State numbering.** States are numbered 0, 1, 2, ... in FIFO breadth-first order. State 0 is `closure({[S' → • S]})` for LR(0) and `closure({[S' → • S, $]})` for CLR(1). When a state is dequeued, examine terminals in ascending Unicode code-point order, then nonterminals in the nonterminal display order, and for each symbol with a GOTO target that has not yet been numbered, assign the next number and enqueue it. Existing GOTO targets keep their numbers; every state gets one number.
- **Nonterminal display order.** The augmented start symbol first, then the original nonterminals in order of the first appearance of their spelling as a left-hand side in the source. (A source nonterminal that appears only on right-hand sides is a hard error, so every original nonterminal has a left-hand-side occurrence.)
- **Terminal order.** Terminal spellings sorted by Unicode code point; `$` is appended last when a column or set includes the end marker. `$` is last in ACTION columns and lookahead sets. `#` is not ordered with final symbols.
- **Production order.** Production 0, then production 1..n in source order, with alternatives expanded. Within a state's item list, sort by production number, dot position, and — for LR(1) items — lookahead (terminal order, with `$` last).
- **Transition order.** The symbol order used for BFS discovery is the terminal spellings in terminal order (without `$`), followed by the nonterminal display order. (The augmented start symbol has no transitions and no GOTO column.)
- **ACTION columns.** `$` is the final ACTION column; terminal columns precede it in terminal order.
- **GOTO columns.** Original nonterminals in nonterminal display order, excluding the augmented start symbol.
- **Lookahead sets.** Terminal symbols in terminal order, then `$` last; no `#` in final sets.
- **Propagation table.** Rows sorted by source state number, source kernel item (production number, then dot position), transition symbol (terminal order, then nonterminal display order), target state number, then target kernel item.
- **Conflict details.** Sorted by state number, then ACTION column order, then actions in the order accept, shift, reduce; shifts by target state and reduces by production number.
- **Action cell notation.** Multiple actions are listed as `acc`, then shifts, then reduces, each group ascending numerically.

These conventions match the reference computation used for Appendix A. They are required so state IDs, table layouts, screenshots, and automated assertions are reproducible.

### 6.10 Analysis invariants

The following invariants MUST hold for every analyzed grammar:

- Every LR(0) state's full item set equals the closure of its kernel.
- Every LR(0) transition is a GOTO defined by the item set; every state other than state 0 is reachable by at least one transition.
- The LALR(1) final lookahead sets for kernel items agree with the merged-CLR invariant of §6.5.
- The SLR, LALR, and CLR tables each have the same start state and the same accept condition; they differ only in the reduce lookahead sets and, for CLR, in state splitting.
- The parser's actions for a mode with no conflicts always terminate in accept or error and never loop. (On accept, the parser stops; on error, it stops.)

These invariants are tested by the automated suite in §11.3.

## 7. User interface

### 7.1 Overall layout

The application is one resizable desktop window titled **“LALR(1) Parser — Group 9”** (the analysis name may also appear). It has a menu bar, a horizontal grammar-analysis tab row, a vertical phase strip inside the active analysis, the active phase content, and a status area with an analysis progress indicator and the appearance switch.

```text
+------------------------------------------------------------------+
| File   Samples   Settings   Help                                |
+------------------------------------------------------------------+
| [Untitled *] [expression.bnf] [sample-a.bnf] ...                |
+----------------+-------------------------------------------------+
| Grammar        |                                                 |
| FIRST          |            active phase content                 |
| Item Sets      |                                                 |
| Lookaheads     |                                                 |
| Tables         |                                                 |
| Parse          |                                                 |
| Parse Tree     |                                                 |
| Compare        |                                                 |
+----------------+-------------------------------------------------+
| status / analysis / simulation message      [progress] [theme]  |
+------------------------------------------------------------------+
```

- The horizontal tabs are classic top tabs and the vertical phases are tabs on the left side of the active analysis. Analysis and phase tabs carry icons. The user can click any analysis tab and any phase tab.
- A tab title is the loaded grammar file's name, or `Untitled`, plus `*` when the analysis has unsaved changes. The title does not change when a test input is selected; the input's file association is tracked independently.
- Each analysis tab keeps its grammar, input, selected mode, analysis results, trace, and tree independently. Switching tabs preserves all of them.
- The initial phase of a newly created analysis is **Grammar**. On startup the application opens one blank Untitled analysis tab and selects Grammar.
- Until a successful Analyze has computed results for the current grammar, the results phases show a neutral placeholder such as “Analyze the grammar to populate this phase”; the Parse Tree phase shows “Run a successful parse to build the parse tree.” Placeholders are not errors.
- The status area reports the latest message. While Analyze is running it shows an
  indeterminate progress bar; the Parse phase separately shows a step progress bar
  (§7.8). The theme switch at the right edge toggles the macOS Light and macOS Dark
  themes.
- The **Settings** menu provides **Fonts…**, **Reset fonts to defaults**, and a
  **Dark mode** check item that is synchronized with the status-bar switch.

### 7.2 Grammar phase

The Grammar phase contains:

- a multiline plain-text grammar editor with monospace text, line numbers, undo/redo, and the normal cut/copy/paste operations;
- Open Grammar, Save Grammar, Save Grammar As, and **Analyze** actions;
- a diagnostic area showing hard errors and warnings; and
- after a successful Analyze, the read-only LaTeX-typeset **Augmented grammar** output containing numbered productions.

The editor's buffer is the source of truth. Analyze reads the buffer, not the last saved file. A syntax error shows its line and column; a semantic hard error shows the relevant diagnostic, with a source location when one applies. Selecting a diagnostic moves the caret to the offending line where possible. All grammar validation rules of §4.6 are enforced. Hard errors leave all results empty; warnings are displayed but do not block analysis.

Analyze runs the complete grammar pipeline of §6.1. The application MUST keep the UI responsive while analyzing (for example, by running long work off the UI event thread); it MUST NOT freeze.

Any edit to the grammar buffer invalidates all grammar-analysis results. If the grammar is edited after a successful analysis, the result phases revert to their placeholders and the simulation and parse tree are cleared. No live parse or live typeset preview is performed while typing.

### 7.3 FIRST phase

The FIRST phase displays, in reference nonterminal order, `FIRST(A)` for every nonterminal, including the augmented start symbol. Each row is LaTeX-typeset and contains `ε` exactly when the nonterminal is nullable. No terminal rows are required; `FIRST(a) = {a}` is implicit.

### 7.4 Item Sets phase

The Item Sets phase has a type selector with three views:

- **LR(0) kernels** — the LR(0) automaton, used by both SLR(1) and LALR(1);
- **CLR(1) items** — the canonical LR(1) automaton; and
- **LALR(1) items** — the LR(0) states with their propagation-final lookaheads and
  their canonical CLR(1) constituent states.

All three views use the same three-part layout: a state list, a DFA canvas, and a
state-detail pane. The state list and the canvas are synchronized. Selecting a node
in the canvas selects its row in the list; selecting a row selects and highlights
its node.

**State naming.** Item-set states are named `I_n`, where `n` is the underlying LR(0)
or canonical CLR(1) state index. A LALR(1) state that represents a merge of
canonical states is named by its constituent CLR(1) indices, e.g. `I_{1,9}`. Commas
separate multi-digit constituents so the name stays unambiguous. The `I` notation is
a display convention layered over the existing numeric state indices; it does not
renumber the automata.

**LR(0) view.** The state list is the primary display of each state's kernel items.
A **Show closure** toggle expands each state to its full LR(0) item set (kernel plus
closure). Each state shows its `I_n` name, kernel items (or closure when toggled),
and outgoing transitions. The DFA canvas shows the same transitions. The
state-detail pane shows the complete selected item set, its transitions, and the
corresponding LALR(1) state name.

**CLR(1) view.** The state list shows each canonical state's `I_n` name and full
LR(1) item set. The DFA canvas nodes show the `I_n` name and a compact core summary;
selecting a node opens the complete LR(1) item set in the detail pane. A Show
closure toggle is unnecessary for CLR(1) because the full LR(1) item set is already
shown. When a canonical state shares its LR(0) core with other canonical states, the
state row and detail pane identify the LALR(1) state it belongs to, for example
**Merges into LALR(1) state I_{1,9}**.

**LALR(1) view.** Each row is one LR(0) state. Its heading lists the canonical
CLR(1) states grouped by that state's LR(0) core, for example `I_{1,9}`. The row
shows the kernel items with the propagation-final LALR(1) lookahead sets; the
**Show closure** toggle expands the rows to the complete LALR(1) item set. The
detail pane shows the complete set and the constituent list (for example **Merged
from CLR(1) states I1, I9**). The DFA canvas uses the merged names and the LR(0)
transitions. The LALR(1) view is a presentation of the same propagation-final
lookaheads; it does not add a second lookahead computation.

**DFA canvas.** The DFA canvas is a custom Swing canvas with an infinite content plane, not a fixed-size graph and not JGraphX.

- Mouse-wheel zoom is centered on the pointer.
- Dragging on empty canvas pans the view.
- **Fit** scales and centers the graph so all reachable states are visible. **Reset view** returns to the initial placement.
- Nodes are labeled with the `I_n` state name and its kernel/core items; transitions
  are labeled with grammar symbols. State names are visually distinct from grammar
  symbols.
- Clicking a node selects it; the detail pane updates. There are no editable nodes and the layout is deterministic rather than user-maintained.
- The graph MAY include a self-loop component for a transition back to the same state and MAY route multiple edges between the same pair of states so each label remains readable.
- The layout is layered by shortest BFS distance from state 0, with state order within a layer, so that the two automata have deterministic, reproducible graphs.

The underlying LR(0) and CLR(1) state numbering is the same as the tables and
Appendix A; the visible `I_n` names add a prefix and subscript. The LALR(1) view
orders its rows by LR(0) state and uses the canonical constituents only for naming
and explanation. The Tables and Parse phases retain numeric state indices.

### 7.5 Lookaheads phase

The Lookaheads phase contains two read-only, scrollable tables and a short legend:

1. **Propagation table.** One row per propagation edge: source state and kernel item, transition symbol, target state and kernel item, the spontaneous lookaheads supplied along that edge, and a boolean/`#` indicator that the edge propagates the source lookahead set.
2. **Final lookahead table.** One row per kernel item: state, kernel item, and final lookahead set. A Show closure option adds rows for non-kernel items with their closure-derived lookahead sets.

The state-0 kernel item `[S' → • S]` is identified as the item seeded with `$`. The dummy `#` is shown in the propagation computation/indicator but MUST NOT appear in a final lookahead set. All lookahead sets are ordered by §6.9. The production/symbol labels are LaTeX-typeset.

### 7.6 Tables phase

The Tables phase contains an inner selector for **SLR(1)**, **LALR(1)**, and **CLR(1)**. Each view shows:

- a read-only ACTION/GOTO table with state rows and the columns of §6.9;
- conflict cells highlighted in the table; and
- a conflict detail list below or beside the table, giving state, lookahead, actions, and conflict type.

The notes and details apply to all three tables:

- Shift entries use `sN`, reduce entries use `rP`, accept uses `acc`, and no action is blank.
- Multiple actions in a cell are listed deterministically and the cell is highlighted; the details list is the authoritative list of conflicts.
- The mode's table remains visible even when it has conflicts. No conflict resolution or precedence information is shown.
- The **SLR(1)** view also shows the FOLLOW sets used to build its reduce actions, in reference nonterminal order. FOLLOW sets are computed for original nonterminals only.
- The LALR(1) view is the required LALR(1) table; it is built from the propagation-final lookaheads, not by merging CLR states.
- `#` never appears in a table. `$` is the final ACTION column.

### 7.7 Parse phase

The Parse phase contains:

- a multiline input-string editor with Open Input, Save Input, and Save Input As actions;
- a parser-mode selector with **LALR(1)** (default), **CLR(1)**, and **SLR(1)**;
- a **Simulate** button;
- a test-input selector for the four bundled samples (§8.4) when the active analysis was opened from a bundled sample;
- the interaction controls of §7.8, the trace table, the current-configuration detail panel, and the status line.

The input editor's buffer is the source of truth. The test-input selector loads a bundled case into that buffer; it does not run Analyze or Simulate. The mode selector selects the parsing table used for the next simulation. Changing the buffer, mode, or grammar clears the current trace and parse tree; changing the grammar also invalidates the analysis itself.

If the selected table has any conflict, Simulate is disabled and the phase reports which mode is blocked and where the conflicts are. If the analysis is absent or stale, Simulate is disabled. If the input contains `$` or `#` as an exact token, Simulate reports the reserved-token error before parsing. Otherwise Simulate computes the full trace as in §6.7 and starts the replay paused at step 0.

The input editor is not modified by Simulate. The trace table has the `Step | Stack | Input | Action` columns and action labels of §6.7. It shows all rows; the current row is highlighted and scrolled into view. The current-configuration panel shows the highlighted row's stack, remaining input, action, current state, and table lookup; when the action is a reduce, it also shows the GOTO lookup that produces the next state after the popped symbols. The status area reports `accept`, `error`, or `blocked` and the reason.

### 7.8 Interactive simulation controls

The Parse phase MUST provide:

- **First**, **Previous**, **Next**, and **Last** controls;
- **Play/Pause**;
- an adjustable playback speed;
- a **Step X of Y** progress bar above the trace that reflects the current row;
- clicking a trace row to jump to that row;
- keyboard operation of the same controls (at minimum: Home/End, Left/Right, Space, and a way to change speed);
- automatic stop at the final `accept` or `error` row; and
- a clear **View parse tree** action when the current row/status is `accept`.

The replay starts at step 0 and is paused. Each Next applies the current row's action and highlights the next configuration; Previous reverses that move without re-running the parser. Play advances at the selected speed until the end or until paused. The current row's action is the pending action; the next row shows the resulting configuration. Editing the input, changing the mode, or editing/analyzing the grammar resets the replay and clears/rebuilds the trace as specified in §6.7.

### 7.9 Parse Tree phase

The Parse Tree phase shows a neutral placeholder until the active simulation reaches `accept`, and is populated with the tree when it does. It displays the tree for the most recent accepted simulation and the currently associated grammar/input/mode. Its primary view is a graphical tree on the same kind of infinite zoom/pan/fit canvas; an indented textual outline view is available as an alternative.

The tree is conventional:

- root: the original start symbol;
- internal nodes: nonterminals, labeled with the applied production number and the nonterminal;
- leaves: the input tokens;
- explicit `ε` leaves for epsilon productions;
- no `$` leaf and no augmented-production root.

The tree is not built progressively during playback; it appears after accept. It clears when the grammar, input, or mode changes, when a new simulation fails/blocks, or when the analysis is invalidated. It is never available for an error or a blocked mode. The tree uses LaTeX-typeset labels and the same visual distinction between states/symbols as the rest of the application.

### 7.10 Compare phase

The Compare phase displays the counts-only summary of §6.8: one column per mode (SLR(1), LALR(1), CLR(1)) and rows for state count, shift/reduce conflict cells, reduce/reduce conflict cells, and total distinct conflict cells. It does not show per-input accept/reject outcomes and does not duplicate the detailed per-table conflict lists.

### 7.11 Rendering, typography, and look and feel

- The application MUST use **FlatLaf** 3.8 with the **FlatMacLightLaf** and
  **FlatMacDarkLaf** themes. macOS Light is the default; the status-bar switch and
  the **Settings → Dark mode** check item toggle between them and stay synchronized.
  Switching themes MUST update controls, LaTeX labels, the custom DFA and parse-tree
  canvases, tables, trace, and status colours without changing analysis data.
- The appearance MUST use the bundled **Inter** family for the interface and
  **Geist Mono** for monospaced text, with **STIX Two Math** as the default LaTeX
  family. These families are loaded from application resources, registered with
  Java's graphics environment, and require no system font installation. The default
  sizes are 13 pt for interface and monospace text and 15 pt for the LaTeX base.
- **Settings → Fonts…** MUST provide a family and point-size control for each of
  interface, monospace, and LaTeX math. The selectors offer the bundled default and
  the installed families, with a 9–30 pt range. The math size controls the base
  LaTeX size and scales all LaTeX output proportionally; the interface size controls
  standard UI text and relative titles; the monospace size controls the grammar and
  input editors, line numbers, diagnostics, conflict details, configuration area,
  and other monospaced trace text. Changes MUST apply live to open windows. Cancel
  discards, Defaults restores the bundled values before applying, and **Reset fonts
  to defaults** restores them directly. Appearance choices MAY be stored locally
  with Java Preferences; they are not analysis state.
- **JLaTeXMath** 1.0.7 renders every displayed production: the augmented grammar,
  item labels, lookahead entries, DFA node labels, parse-tree node labels, and the
  current parse action. The selected math family (STIX Two Math by default) applies
  to the displayed letters, digits, punctuation, Greek letters, arrows, and
  mathematical symbols. The source editors remain plain text and are not
  WYSIWYG.
- Rendering happens after Analyze, not live during typing. A rendering failure for an
  unusual quoted terminal MUST fall back to plain text for that label rather than
  crash or hide the result.
- The UI MUST use the bundled **Lucide** 1.94.0 icon set (ISC) for meaningful
  actions and navigation, including menu commands, analysis and phase tabs, file
  and parser controls, graph controls, the theme switch, and the settings dialog.
  Icons are local SVG assets rendered with FlatLaf extras' `FlatSVGIcon`; their
  colour follows the hosting component's foreground in both themes. The icon
  license and attribution MUST be retained.
- Custom canvases and LaTeX label colours MUST follow the active theme. There is no
  fixed light-only palette.
- While Analyze is running, the status area MUST show an indeterminate progress bar
  and a status message. The Parse phase MUST also show the step progress of §7.8.
  The status area reports the most recent operation, analysis, simulation, or parse
  result.
- State identifiers and grammar symbols are visually distinguishable. The item-set
  display uses the I naming of §7.4; the example stack notation `0 id 5` is an
  ordering example. Implementations SHOULD render state identifiers in a distinct
  style so a terminal spelling resembling a number is not ambiguous.
- The application MUST be usable without network access. No remote fonts, resources,
  or analysis services are used by the application.

### 7.12 Required output coverage

| Assignment output | Required location |
|---|---|
| I. Augmented grammar with numbered productions | Grammar phase, after Analyze |
| II. FIRST sets | FIRST phase |
| III. LR(0) states with kernel items | Item Sets phase, LR(0) view |
| IV. Spontaneous/propagated lookaheads and final lookahead sets | Lookaheads phase |
| V. LALR(1) table with conflicts highlighted | Tables phase, LALR(1) view |
| VI. Step-by-step parsing trace | Parse phase |
| VII. Comparison with SLR(1) | Compare phase |
| CLR(1) item sets with DFA graph | Item Sets phase, CLR(1) view, in addition to the required outputs |
| LALR(1) item sets with canonical constituents | Item Sets phase, LALR(1) view; propagation-final lookaheads |
| Parse tree | Parse Tree phase, after accept |

## 8. Files, editors, samples, and tab behavior

### 8.1 Commands

The application MUST provide these commands through the File menu; the Grammar and Parse phases MUST expose the grammar and input editor actions equivalently in their toolbars.

- **New Analysis** — create a new blank Untitled analysis tab and select Grammar.
- **Open Grammar…** — open a grammar file. If the active analysis is an untouched Untitled tab, load the file into that tab; otherwise create a new tab. A file load never truncates an existing analysis's grammar.
- **Open Input…** — load an input file into the active analysis's input editor. This replaces that editor's buffer.
- **Save Grammar** — save the active analysis's grammar buffer to its associated grammar file; if there is no association, behave as Save Grammar As.
- **Save Grammar As…** — choose a file and write the grammar buffer.
- **Save Input** — save the active analysis's input buffer to its associated input file; if there is no association, behave as Save Input As.
- **Save Input As…** — choose a file and write the input buffer.
- **Close Analysis** — close the active analysis tab, subject to the dirty prompt in §8.3.
- **Exit** — close the application, applying the same prompt to each modified analysis.
- A **Samples** menu listing the four bundled sample grammars (§8.4).
- A **Settings** menu with **Fonts…**, **Reset fonts to defaults**, and a **Dark
  mode** check item, as specified in §7.11; it is synchronized with the status-bar
  appearance switch.
- A **Help** menu with an About entry identifying the application and group. Other standard menus/actions MAY be added, but they MUST NOT change the behavior specified here.

Grammar and input file choosers accept any text file. Recommended save extensions are `.bnf` and `.txt`; the application does not require these extensions and does not inspect the extension to decide how to parse a file. There is no combined grammar+input file format.

The File/editor actions are disabled when they do not apply to the active tab. Opening a grammar or input file does not run Analyze or Simulate. All file errors (unreadable file, failed save, and so on) are reported to the user without being treated as grammar-analysis errors and without corrupting the in-memory buffer.

### 8.2 Editors

- Both editors are multiline plain-text editors. The grammar editor has line numbers; the input editor need not.
- Both support undo/redo and the standard text editing operations. They are never LaTeX-typeset; their contents are the literal source text.
- The grammar editor is the source of truth for Analyze. The input editor is the source of truth for parsing. Saving writes the current buffer, including edits not yet analyzed.
- The grammar and input editors have independent file associations and independent dirty state. The tab's dirty indicator is set when either buffer differs from its last saved file, or when an unsaved buffer has content that has never been saved.
- Editing the input buffer does not clear grammar-analysis results. Editing the grammar buffer does, and also clears the simulation, trace, and tree.

### 8.3 Tab lifecycle and dirty prompts

- "Untouched Untitled" means a fresh analysis tab with no grammar or input content, no associated file, no analysis, and no simulation. Opening a grammar into such a tab reuses it; otherwise a new tab is created.
- Closing a modified analysis prompts **Save / Discard / Cancel**. Save saves the modified buffers with their existing associations, using Save As for a buffer without one; a cancelled Save As cancels the close. Discard closes without saving. Cancel leaves the analysis open.
- Opening an input file into an input buffer that is modified prompts Save / Discard / Cancel for that input buffer before replacing it. The grammar buffer is unaffected.
- The same prompt applies when the application exits with modified analyses; cancelling after choosing Exit leaves the application open. The application MUST NOT silently discard modified content.
- Analysis state (results, selected modes, traces, trees) is in memory only. It is not restored after restart, and there is no auto-save of analysis results.
- Tab titles are the grammar file name, or `Untitled`; add `*` while dirty. Multiple Untitled tabs are allowed and are distinguishable by order. Selecting tabs preserves each tab's phase and view state.
- The application opens with exactly one blank Untitled analysis tab. It does not prompt at startup.

### 8.4 Samples and bundled test inputs

The application MUST bundle the four grammars in Appendix B and the test inputs for each. They MUST be available without the user locating files on disk.

- The **Samples** menu has one entry per grammar, labelled by letter and description: A — LALR(1) not SLR(1); B — LR(1) not LALR(1); C — Expression grammar; D — Epsilon grammar.
- Choosing a sample opens it in a new analysis tab (reusing an untouched Untitled tab) and loads the sample's first valid input from Appendix B into the input editor. The grammar editor contains the sample grammar. The default input is selected but not parsed.
- For an analysis opened from a sample, the Parse phase's **test-input selector** lists all Appendix B cases for that sample. Each entry displays its case ID, validity tag, and token text; the empty input is displayed as `(empty)`. Choosing an entry and pressing **Load** replaces the input editor with that case. The selector does not run Analyze or Simulate.
- The selector lists the input cases only; expected mode-specific outcomes are specified in this document and in the test report, not enforced as pass/fail by the application.
- The test inputs are strings of tokens; the same test input may be valid for one grammar and invalid for another. The validity tag is the one in Appendix B.

### 8.5 Persistence and export

The application does not persist analysis state across restarts and does not export
analysis results, tables, traces, or parse trees to files. Grammar and input text
are the only document files it writes. Appearance choices (theme and font families
and sizes) are separate local UI preferences and may be stored with Java
Preferences. There is no combined grammar-and-input file and no CLI.

## 9. Architecture, build, and dependencies

### 9.1 Project shape

- The repository is a single Maven project at the repository root. The artifact name is `lalr-parser`; the Java language level is 21.
- The build MUST work with JDK 21 or later. The development machine used for this specification has JDK 27 and Maven 3.10, so those are known-good build tools.
- `mvn test` runs the automated test suite. `mvn package` MUST produce an executable JAR that includes the application's runtime dependencies (for example through the Maven Shade plugin). Running the JAR opens the GUI. No Gradle build is required.
- The deliverables use these repository paths: `README.md`, `LICENSE`,
  `docs/SPEC.md` (this document), `docs/USER-GUIDE.md`, `docs/TEST-REPORT.md`,
  `docs/lalr-workflow.typ`/`.pdf`/`.md`/preview/vendor assets, the bundled font and
  icon resources, and `slides/`. Sample grammars and inputs are bundled application
  resources, not external downloads.

### 9.2 Core/UI boundary

The implementation MUST separate the product into:

- a **headless core** containing the grammar model, the hand-written RDP grammar reader, validation, FIRST/FOLLOW, LR(0), canonical LR(1), LALR propagation, parsing tables, conflict detection/counting, the stack parser, the trace, the parse tree, and comparison; and
- a **Swing UI** containing windows, tabs, editors, file dialogs, phase panels, the LaTeX renderer, the DFA/parse-tree canvases, and the simulation controls.

The core:

- MUST NOT import `java.awt`, `javax.swing`, JLaTeXMath, or any other GUI/rendering package;
- MUST be directly testable through JUnit without a display;
- MUST expose the computed objects needed by the UI: productions, item sets, states, tables, lookahead sets, trace, tree, and comparison counts.

The UI:

- MUST NOT reimplement parsing or grammar algorithms;
- MUST consume core results and perform only presentation, input, and interaction logic;
- MUST own all JLaTeXMath usage and custom painting.

The package root SHOULD be `lalr`, with `lalr.core` and `lalr.ui` subpackages. Exact Java class/package names are implementation-defined; the dependency direction and the no-Swing core rule are normative.

### 9.3 Dependencies

| Dependency | Version | Purpose | License |
|---|---|---|---|
| `com.formdev:flatlaf` | 3.8 | Swing look and feel; macOS light/dark themes | Apache License 2.0 |
| `com.formdev:flatlaf-extras` | 3.8 | Local SVG icon rendering (`FlatSVGIcon`) | Apache License 2.0 |
| `com.github.weisj:jsvg` | 2.2.0 | Transitive SVG renderer for FlatLaf extras | MIT |
| `org.scilab.forge:jlatexmath` | 1.0.7 | LaTeX-typeset grammar labels in the UI | GPLv2 with Classpath Exception |
| `org.junit.jupiter:junit-jupiter` | 5.14.5 | JUnit 5 tests | EPL 2.0 |
| Bundled fonts | Inter 4.1, Geist Mono 1.10.0, STIX Two Math | Interface, monospace, and math typography | SIL Open Font License 1.1 |
| Lucide icons | 1.94.0 | Application and slide-deck icon assets | ISC |

- These are the only third-party libraries used by the project. The fonts and icons
  are assets, not libraries. No parser generator, automata library, or graph library
  (such as JGraphX) is used.
- Versions MUST be pinned in the Maven POM. Runtime dependencies MUST be included in the executable JAR.
- The application MUST NOT require network access at runtime. Maven may download dependencies during the build; that is a build-time activity.
- License notices shipped with the dependencies MUST be preserved. The application's
  bundled font and Lucide icon licenses/attribution MUST be present in the repository
  and packaged with the application; the project's LICENSE MUST also be packaged.
  The slide deck's vendored icon set and bundled STIX and Geist Mono fonts are local
  assets, not JavaScript libraries, and must carry their open licenses and
  attribution with the deck.

### 9.4 Background work and thread safety

- Grammar analysis, canonical LR(1) construction, table construction, and trace computation MUST NOT freeze the UI event thread for the bundled grammars or for reasonably sized course grammars. Long work is to be performed off the UI thread and the result delivered safely to the UI.
- Analysis results belong to their grammar analysis tab. Switching tabs MUST NOT mix results between analyses.

## 10. Non-functional requirements

### 10.1 Determinism

All analysis outputs, tables, graphs, traces, and comparisons MUST be deterministic and follow §6.9. Given the same grammar and input, the same results MUST be produced on repeated runs. No hash-code or iteration-order randomness may affect display order or test data.

### 10.2 Reliability

- Malformed grammars, invalid input strings, unknown tokens, reserved markers, blocked modes, and parse errors MUST be handled without uncaught exceptions or crashes.
- A failed file read or write MUST be reported to the user and MUST NOT corrupt the in-memory buffer.
- The parser MUST terminate in accept or error for every grammar and input in the verification corpus when the selected table is conflict-free. A conflicted table never runs. The parser MUST still be defensive about pathological grammars; an implementation may impose a documented safety limit and report it as an error rather than hang.
- LaTeX rendering failures must fall back to plain text for the affected label; they must not prevent the underlying result from being shown.

### 10.3 Usability and portability

- The application is a desktop GUI and runs on a Java 21+ runtime with Swing. It should work on Linux, macOS, and Windows; the project's development/test environment is Linux.
- The window is resizable. Editors and tables scroll as needed. Text is readable on a projector-friendly display.
- The UI provides standard keyboard/menu access to file operations and the interactive simulation controls in §7.8.
- Grammar and input files are read and written as UTF-8. Saving preserves the buffer text; no automatic implicit line-ending conversion is required beyond normal text I/O.
- The application defaults to the FlatLaf macOS light theme and provides a synchronized
  status-bar/menu switch to the macOS dark theme. It provides bundled fonts, an icon
  set, and the font settings described in §7.11.
- The application does not collect or transmit user data, has no telemetry, and has
  no runtime network dependency. Appearance preferences may be stored locally as
  described in §8.5.

### 10.4 Performance

No formal asymptotic bound is imposed beyond the algorithms' definitions. The four bundled grammars must analyze and simulate responsively. Canonical LR(1) construction may be much larger than LR(0)/LALR (grammar (c) has 22 canonical states versus 12 LR(0) states); no state minimization or optimization is required. The UI MUST remain responsive while the work is in progress.

### 10.5 Persistence and offline operation

Analysis state, selected tabs, traces, and trees are session-only. Grammar and input
text are saved only to the user's chosen files upon request. The application MAY
store the appearance preferences of §8.5 in local Java Preferences. The application
MUST work with no network, no database, and no external service. There is no
auto-analysis, no auto-save of analysis results, and no restore-on-start of analysis
state.

## 11. Verification and acceptance

### 11.1 Build and test gates

- `mvn test` MUST pass all automated tests.
- `mvn package` MUST produce the runnable JAR.
- The executable JAR MUST start the application and open the initial blank analysis tab.
- All reference values in §11.2 and Appendix A MUST be reproduced. All cases in Appendix B MUST produce their expected outcomes.
- The manual GUI checklist in §11.5 MUST be completed and recorded. The core is tested through JUnit; the UI is not required to have automated GUI tests.

### 11.2 Reference state and conflict counts

The following tables are the expected results for the four sample grammars under the conventions of §6.9. They were independently computed and cross-checked; the implementation MUST reproduce them.

| Grammar | LR(0) = SLR = LALR states | CLR(1) states | SLR conflicts | LALR conflicts | CLR conflicts |
|---|---:|---:|---|---|---|
| (a) LALR, not SLR | 10 | 14 | 1 shift/reduce | none | none |
| (b) LR(1), not LALR | 13 | 14 | 2 reduce/reduce | 2 reduce/reduce | none |
| (c) expression | 12 | 22 | none | none | none |
| (d) epsilon | 6 | 6 | none | none | none |

The conflict cells are:

| Grammar | Mode | State | Lookahead | Actions | Type |
|---|---|---:|---|---|---|
| (a) | SLR(1) | 4 | `=` | `s8, r5` | shift/reduce |
| (b) | SLR(1) | 4 | `d` | `r5, r6` | reduce/reduce |
| (b) | SLR(1) | 4 | `e` | `r5, r6` | reduce/reduce |
| (b) | LALR(1) | 4 | `d` | `r5, r6` | reduce/reduce |
| (b) | LALR(1) | 4 | `e` | `r5, r6` | reduce/reduce |

There are no other conflict cells and no cell that is both shift/reduce and reduce/reduce in these four grammars. Production numbers for grammar (a) are `0: S' → S`, `1: S → L = R`, `2: S → R`, `3: L → * R`, `4: L → id`, `5: R → L`; for grammar (b) they are `0: S' → S`, `1: S → a A d`, `2: S → b B d`, `3: S → a B e`, `4: S → b A e`, `5: A → c`, `6: B → c`.

### 11.3 Automated test coverage

The JUnit 5 suite MUST run against the headless core and MUST cover at least:

1. **Grammar Reader / RDP**: the four sample grammars parse with the expected production counts, start symbol, and augmented production; comments, both arrows, quoted terminals, repeated LHS lines, and multiple alternatives are recognized; every hard-error category in §4.6 is rejected (syntax errors report line/column; semantic errors report the applicable diagnostic); warnings are reported without blocking; malformed quotes, invalid uppercase tokens, and compact `E->E+T` are rejected.
2. **FIRST/FOLLOW**: expected nullable status, FIRST sets, and FOLLOW sets for the four grammars, including epsilon grammars and `$` in FOLLOW(start).
3. **LR(0)**: state counts; kernel and closure membership; transitions; the LR(0) automaton is the shared automaton for SLR and LALR.
4. **CLR(1)**: canonical state counts and item sets; grammar (b) distinguishes the two contexts of `A → c` and `B → c`; the canonical state count for grammar (c) is 22.
5. **LALR propagation**: final kernel lookahead sets for grammar (a) match Appendix A; grammar (b) kernel lookahead sets produce the two reduce/reduce cells; for all four grammars the propagation result equals the merged-CLR invariant in §6.5; `#` never appears in final sets. The display-only grouping of canonical states by LR(0) core is tested, including the known merged groups of the bundled grammars.
6. **Parsing tables**: state counts, ACTION entries, GOTO entries, the exact conflict cells above, and the absence of conflicts in grammars (c) and (d), for all three modes.
7. **Parser/trace**: the Appendix B outcomes under each mode; blocked modes produce no trace; invalid tokens produce an error at the correct token; accept/error termination; step-0 and before-action row semantics; stack/input/action contents; the current-configuration table-lookup behavior is a UI check, while trace content is a core test.
8. **Parse tree**: accepted grammars produce the correct root, children, token leaves, trailing production numbers, and explicit `ε` leaves; epsilon grammar (d) is covered; no tree is produced for error/blocked modes.
9. **Comparison**: the state/conflict counts of §11.2.
10. **Architecture**: the core compiles and tests without a display; a dependency check confirms no Swing imports in the core. Headless Swing smoke tests and the implementation of the requested appearance features are recommended; the final implementation adds tests for bundled fonts/icons, I-state naming, and math scaling. Automated GUI-interaction tests remain out of scope.

The exact test filenames and assertion style are implementation-defined. Tests MUST fail if any reference count, conflict cell, or expected outcome changes.

### 11.4 Acceptance test matrix

Appendix B is the authoritative test-case matrix: four grammars, the listed valid and invalid token strings, the expected validity, and the expected outcome under SLR(1), LALR(1), and CLR(1) for each case. An outcome of `blocked` means the selected mode's table has a conflict; it is not a parse error. The reference algorithm and parser are to be checked against every row.

### 11.5 Manual GUI acceptance checklist

The following manual checks MUST be performed against the final application:

- Start with one blank Untitled analysis; no sample is loaded automatically. The Grammar phase is active; result phases show placeholders.
- Open a grammar file into an untouched Untitled tab (reused) and into a non-empty tab (new tab). Open an input file into the active tab. Save Grammar, Save Grammar As, Save Input, and Save Input As work, with Save As when unassociated.
- A modified tab shows `*`, closing prompts Save/Discard/Cancel, Cancel keeps the tab, Discard closes, Save persists; Exit prompts for modified tabs; opening an input over modified input prompts.
- Samples menu opens each sample grammar and its default first valid input; the test-input selector lists the Appendix B cases and loads them without auto-running Analyze/Simulate.
- Analyze on each hard-error category shows the diagnostic (line and column for syntax errors) and leaves all result phases empty. Valid grammars show warnings without blocking. Editing the grammar clears/invalidates results and disables Parse.
- FIRST phase shows FIRST for all nonterminals, including `ε` for nullable ones. The FIRST and every other grammar display is LaTeX-typeset, not plain-text in the output.
- Item Sets phase shows LR(0) kernels with closure toggle, the full CLR(1) item sets, and the LALR(1) merge view for the same grammar. Item-set states use `I_n` names; LALR names list their canonical CLR constituents and the propagation-final lookaheads; CLR rows/detail identify their LALR destination. All DFA views support wheel zoom, drag pan, fit/reset, node selection, list/graph synchronization, and level layout. The CLR graph is the canonical LR(1) automaton; the LALR view uses the LR(0) transitions.
- Lookaheads phase shows the propagation table and final lookahead table; `#` is visible only as a propagation indicator; final sets contain only terminals/`$`; the closure option adds non-kernel lookahead rows.
- Tables phase shows SLR/LALR/CLR tables with correct notation; conflict cells are highlighted; conflict detail and SLR FOLLOW sets are visible; LALR uses propagation lookaheads.
- Parse phase mode selector and Simulate behavior: blocked modes show conflict blocking and no trace; conflict-free modes show a trace; First/Previous/Next/Last and Play/Pause work; speed changes; rows jump; keyboard controls work; the current table lookup shows the used ACTION and reduce GOTO; the Step X of Y progress tracks the current row; input/mode changes clear the trace and tree; no trace is produced on `$`/`#` in input.
- On accept, the View parse tree action is available; the Parse Tree phase shows a tree rooted at the original start symbol, with nonterminal production labels, token leaves, `ε` leaves where applicable, and no `$` or augmented root. The outline view is available. The tree clears on input/mode change and is absent after error or blocked parse.
- Compare shows the state and conflict counts for all three modes, with no per-input outcomes.
- With default appearance preferences, FlatLaf macOS Light is active. The status-bar switch and the Settings menu toggle macOS Dark and stay synchronized; custom canvases, LaTeX labels, tables, trace, and the parse tree repaint. Settings → Fonts defaults to Inter (interface), Geist Mono (monospace), and STIX Two Math; Apply, Cancel, and Defaults work, and changes apply live. Menus, tabs, and toolbar actions use the bundled Lucide icon set. An analysis progress indicator appears while Analyze runs; the Parse progress bar appears after Simulate. No result export, combined grammar/input file, or in-app test runner is present.
- Empty input for grammar (d) accepts under all three modes; valid inputs for (a)/(b) show the expected mode blocking; all invalid inputs reject in non-conflicted modes; (c) and (d) accept/reject correctly in all modes.

### 11.6 Test report and definition of done

The implementation is done when:

- `mvn test` passes all automated tests;
- the manual GUI checklist has been completed and recorded;
- the four grammars and all Appendix B cases have actual results recorded in `docs/TEST-REPORT.md`;
- the reference counts, conflict cells, and outcomes in §§11.2–11.4 match actual results;
- the user guide, test report, interactive slide deck, workflow poster, and license
  defined in §12 are complete; and
- the build artifact is runnable and uses the specified dependencies, fonts, icons,
  and themes.

## 12. Deliverables and delivery constraints

### 12.1 Source code

The implementation deliverable is the Maven project described in §9: headless core, Swing UI, JUnit tests, sample resources, and the supporting docs. The source must be buildable from a clean checkout with the stated Maven/JDK requirements.

### 12.2 User guide

A short user guide at `docs/USER-GUIDE.md` (and a concise quick start in `README.md`) MUST cover:

1. the GitHub Releases portable downloads (Windows x64 and Linux x86_64), their
   bundled runtime, and the source prerequisites (Java 21+), build command
   (`mvn package`), and launch command (`java -jar ...`);
2. the horizontal analysis tabs and vertical phases;
3. entering/loading a grammar and the grammar quick-reference rules;
4. Analyze, diagnostics, and what each result phase shows;
5. entering/loading an input string and selecting SLR(1)/LALR(1)/CLR(1);
6. the interactive simulation controls and how to read the trace;
7. the Parse Tree phase;
8. Samples and bundled test inputs;
9. saving, loading, dirty prompts, and tab behavior;
10. conflicts, blocked modes, and parse errors;
11. the comparison summary; and
12. running the automated tests and known limitations;
13. the I-state naming and the LR(0)/CLR(1)/LALR(1) Item Sets views; and
14. the appearance settings, bundled fonts/icons, light/dark switch, analysis
    progress, and Parse step progress.

The guide must describe the final UI accurately, including the names of the commands and phases.

### 12.3 Test report

`docs/TEST-REPORT.md` MUST record the environment, build/test commands,
automated-test results, the actual results for every Appendix B case compared with
expected, the manual GUI checklist, the appearance/font/theme verification, and any
known limitations. Expected/actual results are required by the assignment. The report
is not produced by this specification session.

### 12.4 Slide deck

The slide deck lives in `slides/` and is an **interactive, motion-based, vanilla
HTML/CSS/JavaScript** implementation presentation for a developer audience. It
MUST:

- be a static local folder that runs offline from the file system, without a build step or server;
- use no frameworks, no third-party JavaScript/CSS libraries, no CDNs, and no runtime network requests;
- use locally bundled font assets: STIX Two Text and STIX Two Math for prose and
  mathematical text, and Geist Mono for pseudo-code and Java identifiers, all with
  their OFL license; no web fonts or remote font services;
- if icons are used, use an open-license icon set whose assets are vendored locally
  with the license/attribution; icons are assets, not libraries;
- provide custom keyboard/click navigation and a 16:9 presentation layout;
- use motion for algorithmic explanation rather than decoration, with pseudo code
  and stepwise animations for the lookahead-propagation algorithm and at least one
  other core algorithm; provide interactive demos using the verified precomputed data
  of Appendix A for the lookahead-propagation example, LR parser configurations, and
  CLR-state merging/reduce-reduce conflicts; it is not a second parser
  implementation;
- include GUI screenshots as image assets;
- typeset mathematical notation with local HTML/CSS/SVG rather than a third-party math library; and
- maintain the required content and timing for a 15–20 minute presentation.

The deck MUST be an implementation talk for developers, not a conceptual overview
alone. Its narrative MUST follow the implementation from user input to the displayed
parse tree. It MUST use the actual Java classes, methods, fields and data structures,
and it MUST explain the key algorithms with pseudo code and animated execution
(the LALR lookahead propagation algorithm is required). The prose MUST be formal
technical exposition in the register of a professor's lecture; promotional,
conversational, and generic "AI-style" phrasing is not acceptable.

The visual language MUST be a white, minimalist Beamer-like presentation: white slide
background, dark text, thin rules, and a clear type hierarchy. Colored slide
backgrounds, paper textures, decorative title art, gradients, glows, shadows, and
colored title bands are not acceptable. All rectangular containers, controls,
screenshot frames, and rectangular diagram boxes MUST have sharp corners (no rounded
corners); circles may remain circular. The muted pastel palette is reserved for
diagrams and algorithm visualizations. STIX Two Text and STIX Two Math MUST remain
the prose/math typography, and Geist Mono MUST be used for pseudo-code and Java
identifiers. Text MUST be legible at 1600×900 and 1366×768; the deck MUST avoid tiny
labels and dense paragraphs.

The deck MUST include a link to the developer workflow poster of §12.7. The
application's I-state naming and LALR(1) merge view MUST appear in the GUI walkthrough
or application-design material.

The deck MUST cover the assignment's presentation topics:

1. the idea of LALR(1) and its position between SLR(1) and CLR(1) (with the state/lookahead distinction);
2. lookahead propagation, including the worked spontaneous/propagated example for grammar (a);
3. why merging canonical states can create reduce/reduce conflicts, using grammar (b);
4. the use of LALR in parser generators such as Yacc and Bison;
5. the application design, GUI screenshots, test results, and limitations; and
6. the implementation's data flow, data structures, and key algorithms at the Java
   function level.

A suitable slide sequence is: title/team; data flow from UI input through
GrammarReader, Analyzer, tables, parser, and tree; GrammarReader internals; FIRST and
FOLLOW; LR(0) closure/GOTO; LALR lookahead propagation with pseudo code and worked
animation; CLR(1) and the display-only merge map with conflict explanation; table
construction; parser loop and tree construction; UI event/render flow and screenshots;
verification; Yacc/Bison context; limitations; conclusion/Q&A. The deck does not
replace the live demo; it should cue the presenter to demonstrate the actual
application.

### 12.5 Presentation, team, and deadline

The assignment requires a 15–20 minute presentation with a live demo of the application followed by individual questions to each member. All group members must participate and must be able to explain any part of the work. The assignment deadline is two weeks after the assignment is given. This specification does not set team-role assignments, a calendar schedule, or the exact presentation date.

### 12.6 Documentation set

At implementation completion the repository MUST contain:

- `docs/SPEC.md` (this document);
- `GLOSSARY.md` (the domain language);
- `docs/adr/` with the architecture decision records;
- `docs/USER-GUIDE.md`;
- `docs/TEST-REPORT.md`;
- `docs/PORTABLE-BUILDS.md`, the portable-build scripts under `packaging/`, and
  `.github/workflows/portable-builds.yml`;
- `LICENSE` (MIT + NO CLAUDE, MITNC-1.0);
- `docs/lalr-workflow.typ`, `docs/lalr-workflow.pdf`, `docs/lalr-workflow.md`,
  the preview, and the vendored Typst package tree under `docs/lalr-workflow-vendor/`;
- the bundled font, icon, and application-icon assets and their license notices
  under `src/main/resources/`; and
- `slides/` with the interactive deck and its local assets.

`README.md` MUST contain a portable-downloads/GitHub Releases section, a short
source quick start, and links to the user guide, specification, workflow poster,
portable-build notes, and license. The implementation must keep these documents in
sync with the final commands and UI labels.

### 12.7 Workflow poster and license

The repository MUST include a single-page, large-format, all-vector PDF
implementation diagram generated from Typst source using the Fletcher diagram
package. It is a developer reference, not a conceptual poster of LR parsing. It
MUST show data-flow dependencies from the user's inputs (grammar text/file/sample,
input-string text/file/sample case, parser-mode selection, Analyze and Simulate
actions) through the actual Java UI and core classes to the final parse tree
displayed by the parse-tree canvas. Nodes and arrows MUST identify the real Java
classes, method names and data types, and the key algorithm internals MUST be shown
with pseudo code or code-like blocks. The LALR(1) lookahead-propagation path is the
primary emphasized path; canonical CLR(1), the display-only merge map, SLR/LALR/CLR
table construction, the parser loop, trace/tree construction, and UI render paths
MUST also be represented. The source, compiled PDF, regeneration notes, preview, and
the pinned Typst package files required for offline regeneration MUST be present
under `docs/`.

The poster MUST use STIX Two Text and STIX Two Math for prose and mathematical text
and Geist Mono for Java identifiers and pseudo code, with the bundled OFL fonts.
The page MAY be enlarged to accommodate the function-level detail; it MUST remain a
single all-vector page intended for pan and zoom.

The repository MUST also include `LICENSE` with the project's MIT + NO CLAUDE
(MITNC-1.0) terms and the appropriate project copyright holder.

### 12.8 Portable builds and GitHub Releases

The project MUST publish self-contained Windows x64 and Linux x86_64 builds through
GitHub Releases, driven by a tag-triggered continuous-integration workflow:

- the Windows artifact MUST be a single self-contained `.exe` for x86_64 that
  requires no installed Java and no installer;
- the Linux artifact MUST be a single `.AppImage` for x86_64 that requires no
  installed Java;
- both artifacts MUST include the application JAR, a minimal Java 21 runtime, and
  the project license and third-party notices;
- the release tag MUST match the Maven project version, and both platform jobs MUST
  run the automated test suite before the artifacts are published;
- the release MUST attach `SHA256SUMS`, `LICENSE`, and `THIRD-PARTY-NOTICES.md`;
  and
- the README and user guide MUST provide a GitHub Releases/download section
  describing the required runtime, the Windows first-run extraction behavior, the
  AppImage FUSE fallback, and the unsigned status of the builds.

The Windows single-file executable MAY use a self-extracting launcher. Its first-run
extraction location MUST be documented and MUST NOT require an installer. The
AppImage SHOULD use the standard type-2 runtime and MUST support the
`APPIMAGE_EXTRACT_AND_RUN=1` fallback when FUSE is unavailable.

Building locally MUST be possible with the documented scripts and JDK 21, without
editing application source. The packaging tools MAY be downloaded by those scripts
or CI, but their versions and digests MUST be pinned in the repository. The release
workflow MUST be tag-triggered; manual dispatch MAY build artifacts without
publishing.

## 13. Out of scope and limitations

### 13.1 Explicit exclusions

The following are out of scope for the application and this specification:

- parse-tree/AST building for semantic purposes beyond the required parse tree; semantic actions; type checking; code generation or interpretation;
- lexical analysis, regular expressions, user-defined keywords, token patterns, or a lexer generator; tokens are supplied literally;
- precedence/associativity declarations, conflict resolution, or automatic disambiguation; all conflicts are reported and block parsing;
- computing LALR(1) by building canonical LR(1) states and merging them as the
  production method; propagation is required, and the merge grouping is used only for
  display and as a test oracle;
- exporting analysis results, tables, traces, or parse trees; only grammar/input
  document files and local appearance preferences can be saved;
- combined grammar-and-input files; project files; recent-file history; auto-save of
  analysis results; persistence of analysis state across restarts;
- a command-line interface, an in-app test runner, automated GUI tests, or auto-analysis/auto-simulation on load;
- JavaFX or any graph library (JGraphX and similar);
- a user-defined start-symbol declaration, grammar imports/includes, EBNF grouping or repetition operators, or multiple grammars in one file;
- team scheduling and role assignment; and
- producing source code, tests, the user guide, the test report, or the slide deck in the specification session.

### 13.2 Limitations

- The grammar input language is deliberately small: line-oriented BNF, uppercase-initial ASCII nonterminals, whitespace-separated RHS symbols, no grouping/repetition, no escape sequences in quoted terminals, and no start-symbol declaration. The first production's LHS is the start symbol.
- The exact terminal spellings `$` and `#` are reserved. A grammar that needs one of those exact token names cannot be represented. A terminal whose spelling duplicates a nonterminal name is rejected.
- The augmented start symbol is literally `S'`, with a fresh prime-added variant if that spelling is already used. It is not derived from the original start symbol's name.
- The analysis accepts grammars with unreachable or non-productive nonterminals after warnings. Such grammars may produce confusing tables and may not accept any input; they are not rejected.
- A grammar with any conflict in a selected table cannot be parsed in that mode; the table and conflict details remain visible. There is no conflict resolution.
- The conflict model is limited to the assignment's shift/reduce and reduce/reduce conflicts. Other multi-action ACTION-cell combinations are outside the model and do not occur in the test grammars.
- Canonical LR(1) construction can produce many more states than LR(0); no minimization or state-sharing optimization is required. Grammar (c) illustrates 22 CLR states against 12 LR(0) states.
- The parse tree is available only after a successful parse. There is no partial tree for an error and no progressive tree build during playback.
- The Compare phase is counts-only and does not compute accept/reject for the current input under all modes.
- The application's UI is verified manually and with headless construction smoke
  tests; Swing rendering and real X11 interaction are not automated in the Maven
  suite. The application and slide deck bundle their fonts, so the local system's
  installed fonts do not determine their appearance.
- The slide deck's interactive demos use precomputed example data, not a full
  JavaScript parser implementation.
- Manual interactive GUI verification is performed on Linux with Xvfb. The Windows
  x64 portable build is smoke-tested in CI, but full interactive Windows GUI testing
  and other platforms or window managers are not automated.
- The portable builds are unsigned. Windows SmartScreen and Linux desktop
  integration can warn or require confirmation. Code signing and notarization are
  outside this repository's credentials and release pipeline.
- The assignment's "General Rules" grammar-format document was not available during specification. The format in §4 is the agreed fallback and applies unless the course supplies a different one.

## 14. Decisions, glossary, and references

### 14.1 Architecture decisions

- [ADR-0001 — Java 21, Swing, and FlatLaf application stack](adr/0001-java-swing-flatlaf-stack.md) records the choice of Java 21 + Swing + FlatLaf + JLaTeXMath + custom canvases.
- [ADR-0002 — Required CLR(1) comparison](adr/0002-required-clr-comparison.md) records why canonical LR(1) is required rather than "if available."
- [ADR-0003 — Appearance, bundled fonts, and icon set](adr/0003-appearance-and-fonts.md)
  records the issue-driven move to FlatLaf macOS light/dark themes, bundled
  Inter/Geist Mono/STIX fonts, Lucide icons, settings, and progress indicators.
- [ADR-0004 — Display-only LALR merge view and I-state names](adr/0004-lalr-merge-view.md)
  records the presentation-only merge grouping and the separate numeric state
  numbering still used by the tables and trace.

### 14.2 Glossary

The normative domain vocabulary is in [GLOSSARY.md](../GLOSSARY.md). It covers grammar, input, LR-item, kernel, state-core, lookahead, propagation, parser-state/configuration, parse-trace, parse-tree, automaton, parser-action, parsing-table, parser classes, conflict terms, I-state names, and LALR merge groups. The specification uses those terms with the glossary's meanings; where this document defines a display convention (for example `#` as a UI indicator), that convention is in addition to the glossary definition.

### 14.3 References

- Group 9 assignment, [Compiler Design - Initial Requirements.pdf](<Compiler Design - Initial Requirements.pdf>).
- Alfred V. Aho, Monica S. Lam, Ravi Sethi, and Jeffrey D. Ullman, *Compilers: Principles, Techniques, and Tools*, 2nd edition, §4.7 (LR parsing, SLR/LALR/CLR construction, lookahead propagation).
- The JLaTeXMath project documentation for TeX rendering in Swing.
- The FlatLaf documentation for the macOS Light/Dark themes, typography, and Swing
  integration; the FlatLaf extras documentation for `FlatSVGIcon`.
- Lucide (https://lucide.dev) version 1.94.0, ISC License.
- STIX Two Text and STIX Two Math (https://github.com/stipub/stixfonts), SIL Open Font
  License 1.1.
- Typst and Fletcher (https://typst.app/universe/package/fletcher) for the workflow
  poster.
- Eclipse Temurin/OpenJDK 21, the AppImage type-2 runtime, and Warp for the portable
  builds; their notices are reproduced or referenced in
  `packaging/THIRD-PARTY-NOTICES.md`.
- The project owner's GitHub issues #1–#9 in this repository.

No design questions from the specification session remain open. Any future change to a decision in this document should be reflected in the relevant ADR and in the tests that depend on the reference data.

## Appendix A. Reference results and worked examples

### A.1 Reference state and conflict counts

The expected state and conflict counts and the exact conflict cells are in §11.2. They assume the reference ordering of §6.9. Grammar (a) has 10 LR(0)/SLR/LALR states and 14 canonical states; grammar (b) has 13 and 14; grammar (c) has 12 and 22; grammar (d) has 6 and 6.

### A.2 Grammar (a) final LALR kernel lookahead sets

| State | Kernel item(s) | Final lookahead set(s) |
|---:|---|---|
| 0 | `[S' → • S]` | `{$}` |
| 1 | `[L → * • R]` | `{=, $}` |
| 2 | `[L → id •]` | `{=, $}` |
| 3 | `[S' → S •]` | `{$}` |
| 4 | `[S → L • = R]`; `[R → L •]` | `{$}`; `{$}` |
| 5 | `[S → R •]` | `{$}` |
| 6 | `[R → L •]` | `{=, $}` |
| 7 | `[L → * R •]` | `{=, $}` |
| 8 | `[S → L = • R]` | `{$}` |
| 9 | `[S → L = R •]` | `{$}` |

Production numbering for grammar (a) is given in §11.2. The state-4 `[R → L •]` has only `$`, which is why LALR avoids the SLR shift/reduce conflict on `=`; state 4's SLR conflict is the `[S → L • = R]` shift versus the `[R → L •]` reduce (state 8, production 5).

### A.3 Worked lookahead-propagation example for grammar (a)

Interpret the initial kernel item `[S' → • S]` as the source with the dummy `#` and seed it with `$`. The LR(1) closure of `[S' → • S, #]` contains, among others:

- `[L → • * R, =]`, generated spontaneously from the FIRST set of the suffix `= R`;
- `[L → • * R, #]`, reached through the closure chain `S → • R` and `R → • L`, and therefore propagated.

On the `*` transition, both items advance to the state-1 kernel `[L → * • R]`: the first supplies `=` as a spontaneous lookahead, while the second creates a propagation edge from the state-0 kernel, which carries the seed `$`. Thus state 1's kernel item has final lookahead set `{=, $}`. State 4's `[R → L •]` is reached in the context where only `$` follows, so it has only `$`; state 6's `[R → L •]` has `{=, $}`. This is the concrete distinction between SLR's FOLLOW-based reduction and LALR's propagated lookahead.

This example, the full kernel sets in A.2, and the grammar (b) CLR/LALR distinction are the verified data for the slide demos and for the JUnit tests.

### A.4 Trace and tree example for grammar (a), input `id = id`

Under LALR(1), with the reference ordering:

| Step | Stack | Input | Action |
|---:|---|---|---|
| 0 | `0` | `id = id $` | shift 2 |
| 1 | `0 id 2` | `= id $` | reduce (4) `L → id` |
| 2 | `0 L 4` | `= id $` | shift 8 |
| 3 | `0 L 4 = 8` | `id $` | shift 2 |
| 4 | `0 L 4 = 8 id 2` | `$` | reduce (4) `L → id` |
| 5 | `0 L 4 = 8 L 6` | `$` | reduce (5) `R → L` |
| 6 | `0 L 4 = 8 R 9` | `$` | reduce (1) `S → L = R` |
| 7 | `0 S 3` | `$` | accept |

Each row shows the configuration before the action in the Action column; the next row is the resulting configuration. The parse tree after step 7 is:

```text
S (1)
├── L (4)
│   └── id
├── =
└── R (5)
    └── L (4)
        └── id
```

The root is the original start symbol `S`, not the augmented start symbol. Leaves are the input tokens; production numbers are shown on internal nodes.

## Appendix B. Grammar and test-case matrix

### B.1 Bundled grammars

The four grammars are exactly:

```text
(a)  S -> L = R | R
     L -> * R | id
     R -> L

(b)  S -> a A d | b B d | a B e | b A e
     A -> c
     B -> c

(c)  E -> E + T | T
     T -> T * F | F
     F -> ( E ) | id

(d)  S -> A B
     A -> a | eps
     B -> b | eps
```

For each grammar, production 0 is `S' -> <first LHS>`: for (a), (b), and (d) that is `S' -> S`; for (c) it is `S' -> E`. Each `|` alternative is a separate numbered production, and the augmented start symbol is `S'` under the reference ordering. The expression grammar (c) is the unambiguous E/T/F grammar, not the ambiguous `E -> E + E | ...` form.

The sample menu's default inputs are the first valid case for each grammar in B.2: (a) `id = id`, (b) `a c d`, (c) `id + id * id`, and (d) the empty input (`(empty)`).

### B.2 Test matrix

`blocked` means the selected mode's table has a conflict, so parsing is refused for that mode; it is not a rejection by the parser. `accept` and `reject` are outcomes for a conflict-free mode.

| ID | Grammar | Input tokens | Validity | SLR(1) | LALR(1) | CLR(1) |
|---|---|---|---|---|---|---|
| a1 | (a) | `id = id` | valid | blocked | accept | accept |
| a2 | (a) | `id = * id` | valid | blocked | accept | accept |
| a3 | (a) | `* id = id` | valid | blocked | accept | accept |
| a4 | (a) | `* id` | valid | blocked | accept | accept |
| a5 | (a) | `id =` | invalid | blocked | reject | reject |
| a6 | (a) | `= id` | invalid | blocked | reject | reject |
| a7 | (a) | `id id` | invalid | blocked | reject | reject |
| b1 | (b) | `a c d` | valid | blocked | blocked | accept |
| b2 | (b) | `b c d` | valid | blocked | blocked | accept |
| b3 | (b) | `a c e` | valid | blocked | blocked | accept |
| b4 | (b) | `b c e` | valid | blocked | blocked | accept |
| b5 | (b) | `a c` | invalid | blocked | blocked | reject |
| b6 | (b) | `a c d e` | invalid | blocked | blocked | reject |
| c1 | (c) | `id + id * id` | valid | accept | accept | accept |
| c2 | (c) | `( id + id ) * id` | valid | accept | accept | accept |
| c3 | (c) | `id` | valid | accept | accept | accept |
| c4 | (c) | `id +` | invalid | reject | reject | reject |
| c5 | (c) | `( id` | invalid | reject | reject | reject |
| c6 | (c) | `id id` | invalid | reject | reject | reject |
| d1 | (d) | empty | valid | accept | accept | accept |
| d2 | (d) | `a` | valid | accept | accept | accept |
| d3 | (d) | `b` | valid | accept | accept | accept |
| d4 | (d) | `a b` | valid | accept | accept | accept |
| d5 | (d) | `a a` | invalid | reject | reject | reject |
| d6 | (d) | `b a` | invalid | reject | reject | reject |
| d7 | (d) | `b b` | invalid | reject | reject | reject |

The test input selector displays these IDs, inputs, and validity tags. Expected/actual results for the final application are recorded in `docs/TEST-REPORT.md`, not in this specification.

### B.3 Validation and invariant test seeds

Besides the matrix, automated tests MUST cover these categories with representative cases:

- each hard error in §4.6 (syntax, empty grammar, invalid LHS, undefined nonterminal, empty alternative, mixed epsilon, duplicate production, reserved terminal, terminal/nonterminal spelling collision);
- each warning (unreachable, non-productive) without blocking analysis;
- both arrow spellings, comments, quoted terminals (including a reserved spelling such as `"|"` and a quoted `"eps"` terminal), repeated LHS lines, quoted epsilon spellings as ordinary terminals, and the unquoted `eps`/`epsilon`/`ε` forms as epsilon;
- a compact `E->E+T` being rejected in favor of whitespace-separated RHS symbols;
- input containing an exact `$` or `#` being rejected, and an empty input being accepted only when the grammar derives epsilon;
- the LALR-propagation/merged-CLR invariant for all four grammars; and
- the reference tables, conflict cells, and outcomes in §11.2, §11.4, and this appendix.
