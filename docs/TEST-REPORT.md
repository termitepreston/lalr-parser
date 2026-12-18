# LALR(1) Parser — Test Report

**Group 9** · **Date:** 2026-12-18

## 1. Environment

| Item | Value |
|---|---|
| Operating system | Linux 7.3.9-arch1-1 (Arch Linux) |
| JDK | OpenJDK 27.0.1.1 (runtime `/usr/lib/jvm/java-27-openjdk`) |
| Maven | Apache Maven 3.10.2 |
| FlatLaf | 3.8 |
| JLaTeXMath | 1.0.7 |
| JUnit Jupiter | 5.14.5 |
| Display used for GUI verification | Xvfb virtual display, 1440×960×24 |

The Maven tests are headless; Maven Surefire is configured with
`-Djava.awt.headless=true`. The real Swing application was run on the virtual
display for the GUI checks and screenshots.

## 2. Build and test commands

Committing the documented command is `mvn test` / `mvn package`. In this workspace
`~/.m2` is not writable, so the test session used a pre-populated workspace-local
repository:

```bash
mvn -Dmaven.repo.local=.m2repository test
mvn -Dmaven.repo.local=.m2repository package
```

Results:

```text
Tests run: 26, Failures: 0, Errors: 0, Skipped: 0
BUILD SUCCESS
```

`mvn package` produced `target/lalr-parser-1.0.0.jar` (shaded, self-contained).
The JAR's manifest main class is `lalr.ui.Main`.

## 3. Automated test results

| Test class | Tests | Failures | Errors | Skipped | Coverage |
|---|---:|---:|---:|---:|---|
| `lalr.core.grammar.GrammarReaderTest` | 7 | 0 | 0 | 0 | All four samples; comments, quoted terminals, both arrows; repeated LHS and epsilon forms; warnings; every semantic hard-error category; malformed syntax; syntax-error locations |
| `lalr.core.analysis.AutomataTest` | 4 | 0 | 0 | 0 | Reference state counts; FIRST/FOLLOW; LALR propagation vs. SLR; propagation vs. merged canonical lookaheads |
| `lalr.core.analysis.ParsingTableTest` | 3 | 0 | 0 | 0 | Reference counts and conflicts; exact conflict cells; three-mode comparison |
| `lalr.core.parse.ParserTest` | 6 | 0 | 0 | 0 | All 26 cases in all three modes; reference trace; tree shape; epsilon leaves; reserved tokens; blocked trace/tree |
| `lalr.ui.UiSmokeTest` | 6 | 0 | 0 | 0 | Headless workbench construction; sample A analysis/simulation; blocked LALR sample B; invalid grammar; empty-input sample D; invalid input; reserved tokens |
| **Total** | **26** | **0** | **0** | **0** | |

The reference counts are covered explicitly by the automata/table tests and by the
parser matrix: grammar (a) 10/14 states, state 4 SLR `=` conflict `s8, r5`; grammar
(b) 13/14 states, state 4 LALR `d`/`e` reduce/reduce conflicts `r5, r6`; grammars
(c) and (d) conflict-free.

## 4. Appendix B actual results

The table below records every case and every mode. Each outcome cell is
**expected → actual**. `accept` means `ParseStatus.ACCEPT`, `reject` means
`ParseStatus.ERROR`, and `blocked` means the selected table has a conflict and is
never run. Expected values are from SPEC Appendix B; actual values are from a probe
run against the same core classes and are asserted by
`ParserTest#allSampleCasesHaveExpectedOutcomesForEveryMode`.

### Grammar (a)

| ID | Input | Validity | SLR(1) | LALR(1) | CLR(1) |
|---|---|---|---|---|---|
| a1 | `id = id` | valid | blocked → blocked | accept → accept | accept → accept |
| a2 | `id = * id` | valid | blocked → blocked | accept → accept | accept → accept |
| a3 | `* id = id` | valid | blocked → blocked | accept → accept | accept → accept |
| a4 | `* id` | valid | blocked → blocked | accept → accept | accept → accept |
| a5 | `id =` | invalid | blocked → blocked | reject → reject | reject → reject |
| a6 | `= id` | invalid | blocked → blocked | reject → reject | reject → reject |
| a7 | `id id` | invalid | blocked → blocked | reject → reject | reject → reject |

### Grammar (b)

| ID | Input | Validity | SLR(1) | LALR(1) | CLR(1) |
|---|---|---|---|---|---|
| b1 | `a c d` | valid | blocked → blocked | blocked → blocked | accept → accept |
| b2 | `b c d` | valid | blocked → blocked | blocked → blocked | accept → accept |
| b3 | `a c e` | valid | blocked → blocked | blocked → blocked | accept → accept |
| b4 | `b c e` | valid | blocked → blocked | blocked → blocked | accept → accept |
| b5 | `a c` | invalid | blocked → blocked | blocked → blocked | reject → reject |
| b6 | `a c d e` | invalid | blocked → blocked | blocked → blocked | reject → reject |

### Grammar (c)

| ID | Input | Validity | SLR(1) | LALR(1) | CLR(1) |
|---|---|---|---|---|---|
| c1 | `id + id * id` | valid | accept → accept | accept → accept | accept → accept |
| c2 | `( id + id ) * id` | valid | accept → accept | accept → accept | accept → accept |
| c3 | `id` | valid | accept → accept | accept → accept | accept → accept |
| c4 | `id +` | invalid | reject → reject | reject → reject | reject → reject |
| c5 | `( id` | invalid | reject → reject | reject → reject | reject → reject |
| c6 | `id id` | invalid | reject → reject | reject → reject | reject → reject |

### Grammar (d)

| ID | Input | Validity | SLR(1) | LALR(1) | CLR(1) |
|---|---|---|---|---|---|
| d1 | `(empty)` | valid | accept → accept | accept → accept | accept → accept |
| d2 | `a` | valid | accept → accept | accept → accept | accept → accept |
| d3 | `b` | valid | accept → accept | accept → accept | accept → accept |
| d4 | `a b` | valid | accept → accept | accept → accept | accept → accept |
| d5 | `a a` | invalid | reject → reject | reject → reject | reject → reject |
| d6 | `b a` | invalid | reject → reject | reject → reject | reject → reject |
| d7 | `b b` | invalid | reject → reject | reject → reject | reject → reject |

**Result: all 26 cases × 3 modes = 78 outcomes match the expected matrix.**
Outcome totals are SLR(1): 7 accept / 6 reject / 13 blocked; LALR(1): 11 accept /
9 reject / 6 blocked; CLR(1): 15 accept / 11 reject / 0 blocked.

## 5. GUI verification

The final application was run on Xvfb with the real FlatLaf light theme. The actual
Swing frame was driven through real X11 mouse/keyboard events and Swing component
actions. The captures of that run are in [`docs/screenshots/`](screenshots/) and are
also the GUI images used by the slide deck. The GUI harnesses were temporary and are
not part of the Maven test suite; the Maven suite remains headless per §11.3.

| Harness | Checks | Failures | Exercised |
|---|---:|---:|---|
| `GuiFileCheck` | 59 | 0 | Startup and theme; open grammar into an untouched and a non-empty tab; open input; Save Grammar/Save Grammar As/Save Input/Save Input As; unassociated Save As fallback; dirty marker; close prompts Save/Cancel/Discard; open-input-over-modified prompt; Samples menu for A–D; test-input selector and case loading; new-analysis/exit prompts; file menu wiring |
| `GuiParseCheck` | 44 | 0 | Analyze button and background completion; Simulate; trace rows; First/Previous/Next/Last; speed and Play/Pause; click-row jump; ACTION/GOTO detail; real Home/End/Left/Right/Space keyboard input; accept-only View parse tree; tree canvas and outline; mode-change and input-change clearing; blocked sample B |
| `GuiGraphCheck` | 19 | 0 | Item Sets LR(0) closure toggle; Fit/Reset/Zoom In/Zoom Out; mouse-wheel zoom; drag pan; graph-node click ↔ state-list sync; Lookaheads closure rows; Tables mode default and SLR/CLR switching; SLR FOLLOW visibility; conflict detail text |
| **Total** | **122** | **0** | |

Real keyboard input was injected with `xdotool` after focusing the trace table; the
resulting checks are the Home/End/Left/Right/Space rows in the parse harness. Pointer
events for wheel zoom, drag pan, and node selection were injected through X11 as
well.

### 5.1 SPEC §11.5 checklist record

| Checklist item | Result / evidence |
|---|---|
| Start with one blank Untitled analysis; Grammar active; placeholders shown | Pass — file harness startup checks; capture `01-startup.png` |
| Open grammar into untouched (reused) and non-empty (new) tabs; open input; Save Grammar/Save Grammar As/Save Input/Save Input As | Pass — file harness; captures |
| Modified tab shows `*`; close prompts Save/Discard/Cancel; Cancel keeps, Discard closes, Save persists; Exit prompts; opening input over modified input prompts | Pass — file harness (Save/Cancel/Discard, input prompt Cancel/Discard, exit Cancel); close Save persistence |
| Samples menu opens each grammar and its default first valid input; test-input selector lists cases and loads without Analyze/Simulate | Pass — file harness; selector lists 7 cases for A and loads a5 |
| Analyze hard errors show diagnostics and leave results empty; warnings do not block | Pass — `GrammarReaderTest` covers every error category and warnings; `UiSmokeTest` runs an invalid grammar through the workbench and asserts no analysis. Diagnostics are rendered from the reader's located messages; clicking a diagnostic is wired to the source location. |
| FIRST phase shows all nonterminals and `ε` for nullable ones | Pass — capture `03-sample-a-first.png`; nullable sample D capture `14-sample-d-first.png`; `AutomataTest` FIRST/FOLLOW values |
| Item Sets LR(0) kernels + closure; full CLR(1); DFA wheel zoom, drag pan, Fit/Reset, node selection, list/graph sync, layered layout | Pass — captures `04`, `05`; graph harness |
| Lookaheads propagation/final tables; `#` only as indicator; final sets no `#`; closure adds rows | Pass — capture `06`; graph harness closure row-count check; `AutomataTest` propagation values |
| Tables SLR/LALR/CLR notation; conflicts highlighted; conflict details; SLR FOLLOW; LALR propagation | Pass — captures `07`, `08`, `12`; graph harness mode switching, FOLLOW visibility, conflict details |
| Parse mode selector and Simulate; blocked modes; trace; First/Previous/Next/Last; Play/Pause; speed; row jump; keyboard; ACTION/GOTO; input/mode clearing; reserved tokens | Pass — parse harness (44 checks); `UiSmokeTest` reserved-token and invalid-input cases; capture `09`/`09b`/`13` |
| Accept-only View parse tree; tree root/labels/tokens/ε; no `$`/augmented root; outline; clears on change and absent after error/blocked | Pass — parse harness; capture `10`; `ParserTest` tree shape and epsilon leaves |
| Compare counts for all modes, no per-input outcomes | Pass — capture `11`; `ParsingTableTest` comparison |
| FlatLaf light theme, no theme toggle, no export/combined file/in-app test runner | Pass — theme and title checks in file harness; menu/action review; the window has no such controls |
| Empty input for (d) accepts in all modes; (a)/(b) expected blocking; invalid inputs reject in non-conflicted modes; (c)/(d) accept/reject | Pass — full Appendix B matrix above; `ParserTest` |

## 6. Known limitations

These are scope limitations of the specification, not regressions:

- The grammar language is line-oriented BNF with no start-symbol declaration,
  grouping/repetition, imports, or quoted-terminal escape sequences. `$` and `#` are
  reserved terminal spellings.
- There is no conflict resolution or precedence/associativity declaration; a mode
  with any conflict is blocked.
- Analysis results, tables, traces, and trees are not exported or persisted.
- The parse tree is available only after accept; there is no partial tree and no
  progressive tree construction.
- Compare is counts-only and does not run the current input in all modes.
- The application has no CLI and no in-app test runner.
- LALR(1) is computed by propagation, not by constructing and merging canonical
  states; merged-CLR is used only as the automated test invariant.
- UI behavior is verified through the temporary Xvfb harnesses and captured
  screenshots described in §5, not as part of the headless Maven suite.
