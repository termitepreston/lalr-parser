# LALR(1) Parser — User Guide

**Group 9**  
The application is a single-window Swing workbench for editing a grammar, running
SLR(1)/LALR(1)/CLR(1) analyses, replaying the stack parser, and inspecting the parse
tree. It uses FlatLaf's macOS light and dark themes, JLaTeXMath, and bundled fonts and
icons. The batch and interactive reference data are described in [SPEC.md](SPEC.md).
The typography uses bundled
Inter (interface), Geist Mono (editors), and STIX Two Math (formulas); the UI icon
set is Lucide. A single-page workflow diagram is available as
[lalr-workflow.pdf](lalr-workflow.pdf).

## 1. Downloading, building, and launching

Prebuilt portable downloads are available on the
[GitHub Releases page](https://github.com/termitepreston/lalr-parser/releases/latest):

- **Windows 10/11 x64:** `LALR-Parser-1.0.0-windows-x64.exe`, one
  self-extracting executable;
- **Linux x86_64:** `LALR-Parser-1.0.0-linux-x86_64.AppImage`.

Both include a Java 21 runtime and require no installed JDK, Maven, or installer.
The Windows executable extracts its bundled app-image under
`%LOCALAPPDATA%\warp\packages\LALR-Parser` on first launch. On Linux, make the
AppImage executable and run it; if FUSE 2 is unavailable, set
`APPIMAGE_EXTRACT_AND_RUN=1`. The builds are unsigned, and verification checksums and
third-party notices are attached to each release. See
[PORTABLE-BUILDS.md](PORTABLE-BUILDS.md) for packaging and release details.

### Building from source

Prerequisites:

- JDK 21 or later;
- Maven 3.9 or later.

From the repository root:

```bash
mvn test
mvn package
java -jar target/lalr-parser-1.0.0.jar
```

The shaded JAR is self-contained. The application makes no network requests. The
window title is **“LALR(1) Parser — Group 9”**.

## 2. Window layout

At the top are the menu bar (`File`, `Samples`, `Settings`, `Help`) and a row of horizontal
**analysis tabs**. The initial application opens with one blank `Untitled` analysis
tab. Each analysis tab is independent: grammar, input, selected parser mode, results,
trace, and tree are kept per tab.

Inside an analysis tab, the left side is a vertical strip of phases, always in this
order:

1. **Grammar**
2. **FIRST**
3. **Item Sets**
4. **Lookaheads**
5. **Tables**
6. **Parse**
7. **Parse Tree**
8. **Compare**

The active phase occupies the rest of the tab. A status bar at the bottom reports
the most recent operation or parse result, shows an indeterminate bar while Analyze
is running, and has a theme toggle at its right edge. Each analysis and phase tab has
an icon. The tab title is the grammar file's name, or `Untitled`, plus `*` while
either buffer is unsaved. Because sample grammars are loaded from the bundled
resources rather than a file, a sample tab normally shows `Untitled *`.

Until a successful **Analyze** has computed results for the current grammar, result
phases show placeholders such as “Analyze the grammar to populate this phase”; the
Parse Tree phase shows “Run a successful parse to build the parse tree.” The Parse
Tree phase remains visible as a tab; its tree appears only when the replay reaches
`accept`.

### 2.1 Appearance, fonts, and settings

The **Settings** menu contains:

- **Fonts…** — opens a dialog with family and point-size selectors for the interface,
  monospace, and LaTeX math text, plus a preview. **Apply** updates the whole window
  immediately, **Cancel** discards, and **Defaults** restores the bundled choices
  before applying. The math-size setting scales all LaTeX output, including DFA and
  parse-tree labels; the interface size scales standard UI text and titles.
- **Reset fonts to defaults** — restores the bundled families and sizes immediately.
- **Dark mode** — toggles the same macOS Light / macOS Dark theme as the status-bar
  switch at the lower right.

The default typesetting is **Inter** for the interface, **Geist Mono** for the
grammar/input editors and other monospaced text, and **STIX Two Math** for formulas.
All three families are packaged with the application, so no system font installation
is required. The application defaults to the macOS Light theme. The theme switch
repaints the DFA and parse-tree canvases, LaTeX labels,
tables, trace, and status colours. Appearance choices are local UI preferences; they
do not change the grammar, input, analysis results, trace, or tree.

## 3. Entering a grammar

The Grammar phase contains:

- a monospaced, line-numbered plain-text editor (`Grammar`);
- **Open Grammar…**, **Save Grammar**, **Save Grammar As…**, and **Analyze**;
- a **Diagnostics** area; and
- after analysis, an **Augmented grammar** output.

The editor contents, not the last saved file, are authoritative for analysis. The
editor supports the normal cut/copy/paste operations and undo/redo (`Ctrl+Z`,
`Ctrl+Y`, or `Ctrl+Shift+Z`). Analyze reads the current buffer.

### 3.1 Grammar quick reference

The grammar format is line-oriented BNF:

```text
S -> L = R | R
L -> * R | id
R -> L
```

- One production declaration per physical line. Comments start with `#` outside a
  quoted terminal and extend to the end of the line.
- The arrow may be `->` or `→` (UTF-8). Alternatives are separated by `|`.
- A nonterminal is an unquoted token matching `[A-Z][A-Za-z0-9_']*`. The first
  production's left-hand side is the start symbol.
- A terminal is an unquoted token that is not otherwise structural, or a
  double-quoted token such as `"while"` or `"|"`. Quoted terminals may not contain
  whitespace or a quote; there are no escape sequences.
- An alternative is empty only when written as the sole terminal `eps`, `epsilon`,
  or `ε`. Mixing an epsilon marker with another symbol is an error.
- The exact terminal spellings `$` and `#` are reserved. Use a longer quoted
  spelling if those characters are needed in a terminal.
- RHS symbols must be whitespace-separated. `E->E+T` is not accepted; write
  `E -> E + T`. There is no start-symbol declaration and there are no grouping or
  repetition operators.
- Multiple lines may define the same left-hand side, but an exact duplicate
  production (after expanding alternatives and normalizing epsilon) is an error.
- The augmented start symbol is `S'` unless that spelling is already used; it is
  never shown as the parse-tree root.

### 3.2 Analyze and diagnostics

Press **Analyze** (or use the Grammar toolbar) to run the complete grammar pipeline.
Analysis runs off the UI thread; the grammar editor and Analyze button are disabled
until it finishes. Hard errors and warnings are listed in the Diagnostics area with
line/column information when applicable. Click a diagnostic row to move the grammar
editor's caret to its source location.

Hard errors prevent all results. Warnings are shown but do not block analysis.
Editing the grammar immediately invalidates the analysis, clears the result phases,
and clears the current simulation and tree. Use Analyze again after editing.

### 3.3 Grammar output

The Augmented grammar area shows production 0 and every source production with its
reference production number, typeset with JLaTeXMath. Epsilon shows as `ε`. The
source editor itself remains plain text.

## 4. Result phases

### 4.1 FIRST

Displays `FIRST(A)` for every nonterminal, including the augmented start symbol, in
reference order. A nullable nonterminal includes `ε`. The sets are typeset.

### 4.2 Item Sets

The **View** selector switches between **LR(0) kernels**, **CLR(1) items**, and
**LALR(1) items**.

- **LR(0) kernels** — the left list shows each state's `I_n` name, its kernel items,
  and its outgoing transitions. **Show closure** expands each row to the full LR(0)
  closure. The **Selected state** pane always shows the complete item set, its
  transitions, and the corresponding LALR(1) state name.
- **CLR(1) items** — the left list shows the canonical `I_n` names and full LR(1)
  item sets. For a canonical state that is part of a merged group, the row and the
  detail add **Merges into LALR(1) state I_{a,b}**. Graph nodes show the canonical
  name and a compact core summary.
- **LALR(1) items** — each row is one LR(0) state. Its name lists the canonical
  LR(1) states that share its LR(0) core, for example `I_{1,9}`. Rows show the
  propagation-final lookahead sets; **Show closure** expands the kernel rows to the
  full LALR(1) item set. The detail says **Merged from CLR(1) states I1, I9** and
  shows the complete set. Graph nodes use the merged names.

All three views have a custom layered DFA canvas. Mouse-wheel zoom is centered on the
pointer; drag on the canvas to pan. **Fit** centers and scales the graph, **Reset**
returns to the untransformed placement, and **Zoom In**/**Zoom Out** change the
scale. Clicking a graph node selects the corresponding state list row and updates
the detail pane; selecting a row highlights its node. Nodes show the I-state names
and kernel/core items; transitions are labelled with grammar symbols. The state list
and detail pane use LaTeX-typeset items.

The I-state naming and the CLR-to-LALR constituent list are presentation features.
LALR(1) lookaheads are still computed by propagation, not by merging canonical
states; the Tables and Parse phases keep numeric state indices.

### 4.3 Lookaheads

Two read-only tables:

- **Propagation edges** — one row per edge: source state and kernel item, transition
  symbol, target state and kernel item, spontaneous lookaheads, and a `#` when the
  edge propagates the source set.
- **Final lookahead table** — one row per kernel item. **Show closure items** adds
  rows for non-kernel items. The state-0 kernel item is shown in the legend as the
  item seeded with `$`.

`#` is a propagation-computation indicator only; it never appears in a final
lookahead set. Sets are ordered with `$` last. All item and set labels are
LaTeX-typeset.

### 4.4 Tables

The **Mode** selector chooses **SLR(1)**, **LALR(1)**, or **CLR(1)** (LALR(1) is the
initial selection). The view shows a read-only ACTION/GOTO table. Conflict cells are
highlighted in red and listed in **Conflict details** with state, lookahead, actions,
and conflict type. The table reports **This mode is blocked.** when any conflict
exists. The SLR(1) view also shows the FOLLOW sets used for its reduce actions. `$`
is the final ACTION column; `#` never appears in a table.

### 4.5 Compare

A counts-only summary with one column per mode and rows for state count,
shift/reduce conflict cells, reduce/reduce conflict cells, and total distinct
conflict cells. It does not run the current input under all modes.

## 5. Parsing and replay

The Parse phase contains:

- the input editor with **Open Input…**, **Save Input**, and **Save Input As…**;
- a **Sample input** selector when the analysis was opened from a bundled sample;
- a **Mode** selector with **LALR(1)** (default), **CLR(1)**, and **SLR(1)**;
- **Simulate**;
- **First**, **Previous**, **Play/Pause**, **Next**, **Last**, a speed slider, and
  **View parse tree**;
- the **Trace** table (`Step`, `Stack`, `Input`, `Action`);
- the **Current configuration** pane; and
- a status line.

The input buffer is the source of truth. Changing it, or changing the parser mode,
clears the current trace and stored tree but leaves the grammar analysis intact.
Changing the grammar also invalidates the analysis.

If the selected table has a conflict, **Simulate** is disabled and the phase reports
the blocking mode and conflict states/lookaheads. If the analysis is absent, the
phase says to analyze the grammar first. If the input contains an exact `$` or `#`
token, Simulate reports the reserved-token error before parsing.

### 5.1 Trace semantics

The trace is computed in one pass by Simulate and then replayed. Each row is the
configuration **before** its action; the next row is the result of applying that
action. Step 0 is the initial configuration. The last row is `accept` or `error`; no
row follows it. The Input column always includes the appended `$`. The Stack column
shows states and grammar symbols with state numbers styled distinctly.

Actions use the forms `shift N`, `reduce (p) A → α`, `accept`, and `error`. Reduce
actions are typeset with the production. The current-row **Action** label in the
configuration pane is also typeset. The rest of the pane shows the current step,
state, lookahead token, stack, remaining input, and the ACTION lookup; after a reduce
it also shows the GOTO lookup that produces the next state.

### 5.2 Controls and keyboard

The replay starts paused at step 0:

A thin **Step X of Y** progress bar above the trace advances with the current row.

- **Next** applies the current row's action and advances; **Previous** moves back
  without recomputing the parser.
- **First** and **Last** jump to the start and final rows.
- **Play/Pause** advances at the selected speed and stops automatically at the final
  accept/error row.
- The speed slider changes the playback delay.
- Clicking a trace row jumps to that row.
- **View parse tree** is enabled only when the current row is the final `accept` row.

With the trace table focused, use **Home**/**End** for first/last,
**Left**/**Right** for previous/next, and **Space** for play/pause. The parser
controls also respond to **Up**/**Down** for speed; while the trace table has focus,
use **Ctrl+Up**/**Ctrl+Down**. The speed slider itself accepts the normal arrow keys.

### 5.3 Parse Tree

The Parse Tree phase is shown as a vertical phase while the workbench is open. It
shows a neutral placeholder until the replay reaches `accept`; at that point the
tree for the most recent accepted simulation is built. The tree is not built
progressively.

- **Graphical tree** is the primary custom zoom/pan canvas. It has **Fit**,
  **Reset**, **Zoom In**, and **Zoom Out**.
- **Outline** is an indented textual alternative.
- Internal nodes are nonterminals labelled with the production number; leaves are
  input tokens; epsilon productions have an explicit `ε` leaf. The root is the
  original start symbol, never the augmented start symbol.
- The tree clears when the grammar, input, or mode changes, when a new simulation
  fails or is blocked, and when the analysis is invalidated. It is absent after an
  error or blocked parse.

### 5.4 Parse errors and blocked modes

A parse error is a normal outcome, not a crash: the trace ends with `error`, the
status reports the cause, and no tree is produced. A mode blocked by a table conflict
is different from a rejected input: the mode's table has a conflict, so the mode
never runs for any input. In both cases, the trace is cleared on the next input or
mode change.

## 6. Samples and bundled inputs

The **Samples** menu contains:

- `A — LALR(1) not SLR(1)`
- `B — LR(1) not LALR(1)`
- `C — Expression grammar`
- `D — Epsilon grammar`

Selecting a sample reuses an untouched tab or opens a new one. The sample grammar
and the first valid input from Appendix B are loaded; nothing is analyzed or
simulated automatically. The default inputs are `id = id` (A), `a c d` (B),
`id + id * id` (C), and empty (D).

For a sample-origin analysis, the Parse phase's **Sample input** selector lists that
sample's Appendix B cases: case ID, validity tag, and token text; empty input is
shown as `(empty)`. Select a case and press **Load** to replace the input buffer.
This does not run Analyze or Simulate. The selector remains available after grammar
edits because it belongs to this analysis tab.

The sample test cases and their expected outcomes are listed in
[TEST-REPORT.md](TEST-REPORT.md). The application's selector does not enforce
pass/fail outcomes.

## 7. Files, dirty state, and tabs

- **Open Grammar…** — loads a grammar file. If the active analysis is an untouched
  Untitled tab (no grammar/input, no file associations, no analysis/simulation), it
  is reused; otherwise a new tab is created. A file load never truncates an existing
  non-empty analysis.
- **Open Input…** — loads an input file into the active tab's input editor. If the
  input buffer has unsaved changes, you are prompted **Save / Discard / Cancel**
  before it is replaced.
- **Save Grammar** / **Save Input** — write the current buffers to their associated
  files, or behave as Save As when there is no association.
- **Save Grammar As…** / **Save Input As…** — choose a new file. Grammar saving
  recommends `.bnf`; input saving recommends `.txt`. The chooser accepts any text
  file and the application never uses the extension to decide how to parse.
- **Close Analysis** and **Exit** apply the same **Save / Discard / Cancel** prompt
  to modified tabs. Cancel leaves the content open; Save writes the modified buffers
  using the current associations, falling back to Save As for an unassociated buffer.
- File errors are reported without changing the in-memory buffer.

A buffer is dirty when it differs from its last saved file, or when it has no file
association and contains text. The tab's `*` indicates either buffer is dirty. The
tab's base name comes only from the grammar file; input has an independent file
association. Because bundled sample content has no file association, a sample tab
normally starts with a `*`. Saved sample content is clean only after all modified
buffers have been saved.

Analysis results, selected modes, traces, and trees are in memory only. They are not
restored across restarts, and there is no export of results, tables, or trees.
Appearance choices are separate local UI preferences and do not change this
analysis state.

## 8. Conflicts, blocking, and limitations

- A conflict cell is an ACTION cell with a shift/reduce or reduce/reduce conflict.
  Conflict cells are shown in red; the conflict detail list is authoritative.
- A selected table with any conflict is blocked: Simulate is disabled and no trace
  or tree is produced for that mode. There is no conflict resolution or
  precedence/associativity declaration.
- The SLR(1) and LALR(1) state counts equal the LR(0) state count. LALR(1) is built
  from propagation-final lookaheads, not by merging canonical states. The LALR(1)
  Item Sets view displays the equivalent canonical-state grouping for explanation;
  it does not change the production computation.
- The grammar language is deliberately small: one line per production, no start
  declaration, no EBNF grouping/repetition, no imports, and no escape sequences in
  quoted terminals. `$` and `#` are reserved.
- The parse tree is produced only after accept; there are no semantic actions, type
  checking, code generation, or partial trees.
- The Compare phase is counts-only; it does not re-run the current input.
- There is no in-app test runner, result export, combined grammar/input file, or CLI.
  Theme and font settings are presentation preferences, not analysis results.

## 9. Running the tests

```bash
mvn test
```

The suite contains 29 JUnit tests: 21 for the headless core and 8 headless Swing
smoke/feature tests, including bundled-font/icon packaging, I-state naming, and
math-size checks. It is headless and does not require a display. The full environment,
per-class results, the 26-case expected/actual matrix, and the GUI verification
record are in [TEST-REPORT.md](TEST-REPORT.md).
