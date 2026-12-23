# LALR(1) Parser

The context is the construction and execution of LR parsers from context-free grammars. LALR(1) is the primary parser; SLR(1) and CLR(1) are comparison parsers.

## Grammar

**Grammar**:
A context-free grammar consisting of a set of **productions** over **terminals** and **nonterminals**, with one distinguished **start symbol**.

**Production**:
A rewrite rule `A → α` that pairs one **nonterminal** `A` with a finite sequence α of grammar symbols. Each `|` alternative in the grammar source denotes a separate production.
_Avoid_: rule, grammar rule

**Augmented grammar**:
A **grammar** extended with a new **start symbol** (conventionally `S'`, with a fresh name if that spelling is already used) and the **production** `S' → S`, where `S` is the original start symbol.

**Terminal**:
A grammar symbol that can occur in an input string but not on the left-hand side of a **production**.
_Avoid_: token (when referring to a grammar symbol)

**Nonterminal**:
A grammar symbol that denotes a syntactic category and may appear on the left-hand side of a **production**.
_Avoid_: variable, category

**Start symbol**:
The distinguished **nonterminal** from which every string of a **grammar** is derived.

**Epsilon**:
The empty string, written ε (or unquoted `eps`/`epsilon` in grammar input). A **production** whose right-hand side is ε derives the empty string.
_Avoid_: null, empty

## Input

**Token**:
A whitespace-separated element of an **input string**; it is matched against a **terminal**.
_Avoid_: word, symbol

**Input string**:
The sequence of **tokens** supplied to the parser. The parser appends the **end marker** before parsing.
_Avoid_: input text, token stream

**End marker**:
The reserved symbol `$` appended to every **input string**; it is not a **terminal** of the grammar.
_Avoid_: EOF, end-of-file

## LR parsing

**LR(0) item**:
A **production** with a position on its right-hand side marked by a dot, written `A → α • β`. The dot separates the recognized prefix α from the unparsed suffix β.
_Avoid_: dotted rule

**Kernel item**:
An **LR(0) item** whose dot is not at the left end of the right-hand side, together with the initial item of the augmented start production.

**State core**:
The set of **LR(0) items** obtained from a **parser state** by deleting all lookaheads.
_Avoid_: kernel (the kernel is the set of kernel items, not the LR(0) skeleton)

**I-state name**:
The display label `I_n` for an LR(0) or canonical LR(1) state. A LALR(1) state that
groups several canonical states is written with their indices, for example
`I_{1,9}`. The `I` notation is presentation only; **parsing tables** and the parse
trace retain numeric state indices.
_Avoid_: using `I` state names as table indices.

**Parser state**:
A set of LR items reached after reading a prefix of a right-sentential form; the states and their labeled transitions form the LR automaton.
_Avoid_: node; configuration (a configuration is the stack plus remaining input)

**Parser configuration**:
The parser stack and the unconsumed suffix of the **input string** at one step of parsing.
_Avoid_: snapshot, parser state (a parser state is one automaton node)

**Grammar analysis**:
The application's unit of work for one **grammar**: its current **input string**, selected parser mode, and all results computed for it.
_Avoid_: session, project

**Parse trace**:
The sequence of **parser configurations** together with the parser actions that connect them, ending in accept or error.
_Avoid_: parse log, parse history

**Parse tree**:
A tree that records the derivation of an accepted **input string**: the root is the **start symbol**, internal nodes are **nonterminals**, each labelled by the applied **production**, and leaves are the **tokens** of the input; an epsilon **production** has an explicit `ε` leaf.
_Avoid_: syntax tree, AST (no AST is produced)

**LR automaton**:
The deterministic finite automaton whose **parser states** are item sets and whose transitions are labeled by grammar symbols.

**Lookahead**:
For an item `A → α • β`, a **terminal** that can follow the left-hand-side **nonterminal** `A` in a valid right-sentential form. It restricts when a completed item may reduce.

**Lookahead set**:
The set of **lookaheads** attached to an item or a **parser state**.
_Avoid_: follow set (FOLLOW(A) is the SLR(1) approximation)

**Dummy lookahead**:
The reserved symbol `#` used during lookahead propagation to mark a lookahead that is copied from another item rather than generated; it never appears in a final lookahead set or in an **input string**.

**Spontaneous lookahead**:
A **lookahead** for a kernel item that is generated from FIRST sets during closure, rather than copied from another item.
_Avoid_: generated lookahead, spontaneous symbol

**Propagated lookahead**:
A **lookahead** that is copied to a kernel item from another item's lookahead set during closure.
_Avoid_: inherited lookahead

**Canonical LR(1) item**:
An **LR(0) item** paired with one **lookahead**, written `[A → α • β, a]`.

**Parser action**:
A shift, reduce, accept, or error decision taken by an LR parser.
_Avoid_: move, transition (a transition is an automaton edge)

**Parsing table**:
The ACTION and GOTO tables that map a **parser state** and **terminal** to a **parser action**, and a parser state and **nonterminal** to a next parser state.

**SLR(1) parser**:
An LR parser that uses the LR(0) automaton and FOLLOW sets to decide reductions.

**CLR(1) parser**:
An LR parser built from the canonical collection of LR(1) items; its **parser states** distinguish items by lookahead.

**LALR(1) parser**:
An LR parser whose **parser states** have the same **state cores** as the LR(0) automaton and whose reduce actions use lookahead sets computed by propagation.

**LALR merge group**:
The set of canonical LR(1) states that share an LR(0) **state core** and therefore correspond to one LALR(1) state. The grouping is used for display and as a test oracle; LALR(1) lookaheads are still computed by propagation.
_Avoid_: merged lookahead computation.

**Conflict**:
A **parser state** and **lookahead** for which two actions are possible; either a **shift/reduce conflict** or a **reduce/reduce conflict**.

**Shift/reduce conflict**:
A **conflict** in which the parser can both shift the next **token** and reduce by a **production**.

**Reduce/reduce conflict**:
A **conflict** in which the parser can reduce by two different **productions**.
