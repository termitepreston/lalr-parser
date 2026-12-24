# LALR(1) Parser — Test Report

**Group 9** · **Date:** 2026-12-24

## 1. Environment

| Item | Value |
|---|---|
| Operating system | Linux 7.3.9-arch1-1 (Arch Linux) |
| JDK | OpenJDK 27.0.1.1 (runtime `/usr/lib/jvm/java-27-openjdk`) |
| Maven | Apache Maven 3.10.2 |
| FlatLaf | 3.8 |
| FlatLaf extras | 3.8 |
| jsvg (transitive) | 2.2.0 |
| JLaTeXMath | 1.0.7 |
| JUnit Jupiter | 5.14.5 |
| Bundled fonts | Inter 4.1, Geist Mono 1.10.0, STIX Two Math |
| Display used for GUI verification | Xvfb virtual display, 1440×960×24 and 1440×1000×24 |
| Portable build CI | GitHub Actions: `ubuntu-22.04`, `windows-latest`, Eclipse Temurin 21 |

The Maven tests are headless; Maven Surefire is configured with
`-Djava.awt.headless=true`. The real Swing application was run on the virtual
display for the GUI checks and screenshots.

## 2. Build and test commands

The documented commands are `mvn test` / `mvn package`. In this workspace
`~/.m2` is not writable, so the test session used a pre-populated workspace-local
repository:

```bash
mvn -Dmaven.repo.local=.m2repository test
mvn -Dmaven.repo.local=.m2repository package
```

Results:

```text
Tests run: 29, Failures: 0, Errors: 0, Skipped: 0
BUILD SUCCESS
```

`mvn package` produced `target/lalr-parser-1.0.0.jar` (shaded, self-contained).
The JAR's manifest main class is `lalr.ui.Main`. The shaded JAR also contains the
project `LICENSE` and the bundled font/icon notices.

## 3. Automated test results

| Test class | Tests | Failures | Errors | Skipped | Coverage |
|---|---:|---:|---:|---:|---|
| `lalr.core.grammar.GrammarReaderTest` | 7 | 0 | 0 | 0 | All four samples; comments, quoted terminals, both arrows; repeated LHS and epsilon forms; warnings; every semantic hard-error category; malformed syntax; syntax-error locations |
| `lalr.core.analysis.AutomataTest` | 5 | 0 | 0 | 0 | Reference state counts; FIRST/FOLLOW; LALR propagation vs. SLR; propagation vs. merged canonical lookaheads; CLR-to-LALR core merge groups |
| `lalr.core.analysis.ParsingTableTest` | 3 | 0 | 0 | 0 | Reference counts and conflicts; exact conflict cells; three-mode comparison |
| `lalr.core.parse.ParserTest` | 6 | 0 | 0 | 0 | All 26 cases in all three modes; reference trace; tree shape; epsilon leaves; reserved tokens; blocked trace/tree |
| `lalr.ui.UiSmokeTest` | 8 | 0 | 0 | 0 | Headless workbench construction; sample A analysis/simulation; blocked LALR sample B; invalid grammar; empty-input sample D; invalid input; reserved tokens; bundled fonts/icons; I-state naming and math scaling |
| **Total** | **29** | **0** | **0** | **0** | |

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

The final application was run on Xvfb with the real FlatLaf macOS light and dark
themes, the bundled fonts, and the new appearance controls. The actual Swing frame
was driven through real X11 mouse/keyboard events and Swing component actions. The
legacy harnesses were rerun against the final build, and an appearance harness
covered the issue-driven additions. The captures of that run are in
[`docs/screenshots/`](screenshots/) and are also the GUI images used by the slide
deck. The GUI harnesses were temporary and are not part of the Maven test suite; the
Maven suite remains headless per §11.3.

| Harness | Checks | Failures | Exercised |
|---|---:|---:|---|
| `GuiFileCheck` | 59 | 0 | Startup and macOS Light theme; open grammar into an untouched and a non-empty tab; open input; Save Grammar/Save Grammar As/Save Input/Save Input As; unassociated Save As fallback; dirty marker; close prompts Save/Cancel/Discard; open-input-over-modified prompt; Samples menu for A–D; test-input selector and case loading; new-analysis/exit prompts; file menu wiring |
| `GuiParseCheck` | 44 | 0 | Analyze button and background completion; Simulate; trace rows; First/Previous/Next/Last; speed and Play/Pause; click-row jump; ACTION/GOTO detail; real Home/End/Left/Right/Space keyboard input; accept-only View parse tree; tree canvas and outline; mode-change and input-change clearing; blocked sample B |
| `GuiGraphCheck` | 19 | 0 | Item Sets LR(0) closure toggle; Fit/Reset/Zoom In/Zoom Out; mouse-wheel zoom; drag pan; graph-node click ↔ state-list sync; Lookaheads closure rows; Tables mode default and SLR/CLR switching; SLR FOLLOW visibility; conflict detail text |
| `GuiAppearanceCheck` | 41 | 0 | Status-bar and menu theme synchronization; macOS Light ↔ Dark; light/dark LaTeX labels and canvases; icons on tabs, menus, and toolbar buttons; bundled Inter, Geist Mono, and STIX Two Math; Settings dialog defaults, LaTeX preview, live interface-size apply, and reset; analysis progress; LALR merge view with I1,9; canonical-to-LALR mapping; parse Step progress |
| **Total** | **163** | **0** | |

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
| Item Sets LR(0) kernels + closure; full CLR(1); LALR(1) merge view and I-state names; DFA wheel zoom, drag pan, Fit/Reset, node selection, list/graph sync, layered layout | Pass — captures `04`, `05`, `05b`; graph harness; appearance harness checks for the three views, I1,9 naming, merged constituent detail, and canonical-to-LALR mapping |
| Lookaheads propagation/final tables; `#` only as indicator; final sets no `#`; closure adds rows | Pass — capture `06`; graph harness closure row-count check; `AutomataTest` propagation values |
| Tables SLR/LALR/CLR notation; conflicts highlighted; conflict details; SLR FOLLOW; LALR propagation | Pass — captures `07`, `08`, `12`; graph harness mode switching, FOLLOW visibility, conflict details |
| Parse mode selector and Simulate; blocked modes; trace; First/Previous/Next/Last; Play/Pause; speed; row jump; keyboard; ACTION/GOTO; input/mode clearing; reserved tokens; step progress | Pass — parse harness (44 checks); appearance harness progress checks; `UiSmokeTest` reserved-token and invalid-input cases; captures `09`/`09b`/`13` |
| Accept-only View parse tree; tree root/labels/tokens/ε; no `$`/augmented root; outline; clears on change and absent after error/blocked | Pass — parse harness; capture `10`; `ParserTest` tree shape and epsilon leaves |
| Compare counts for all modes, no per-input outcomes | Pass — capture `11`; `ParsingTableTest` comparison |
| Appearance: FlatLaf macOS Light starts active; status-bar switch and Settings menu toggle Dark; custom canvases, LaTeX labels, trace table, and parse tree repaint; bundled fonts and Settings dialog work; icons and progress indicators are present | Pass — `GuiAppearanceCheck` 41 checks; captures `15`/`16`; theme/control checks in `GuiFileCheck`; icon and Settings menu review |
| No export, combined grammar/input file, or in-app test runner | Pass — file harness and menu/action review; the window has no such controls |
| Empty input for (d) accepts in all modes; (a)/(b) expected blocking; invalid inputs reject in non-conflicted modes; (c)/(d) accept/reject | Pass — full Appendix B matrix above; `ParserTest` |

## 6. Portable-build verification

The portable-build pipeline was exercised on the pre-release tag
`v1.0.0-rc.1` in
[GitHub Actions run 51517044484](https://github.com/termitepreston/lalr-parser/actions/runs/51517044484).
The release job was intentionally skipped for this tag; the two build jobs both
ran the Maven suite, built the artifacts, and smoke-tested them. The final
[`v1.0.0` release workflow run 51517682708](https://github.com/termitepreston/lalr-parser/actions/runs/51517682708)
completed successfully, including the `Publish GitHub release` job.

| Job | Runner | Result | Verification |
|---|---|---|---|
| Version | `ubuntu-latest` | pass | Read `1.0.0` from `pom.xml`; accepted the hyphenated tag as pre-release |
| Windows x64 portable EXE | `windows-latest` | pass | 29 Maven tests; `jlink`/`jpackage` app-image with the `.ico`; Warp 1.3.0 single-file packer; the produced `.exe` started and remained running for the 15-second smoke window |
| Linux x86_64 AppImage | `ubuntu-22.04` | pass | 29 Maven tests; `jlink`/`jpackage` app-image; `appimagetool` build; the AppImage remained alive for the 20-second Xvfb smoke window with `APPIMAGE_EXTRACT_AND_RUN=1` |
| Publish GitHub release | `ubuntu-latest` | skipped | Release job requires a final tag without a hyphen |

Local packaging checks on the Linux x86_64 development machine produced the same
AppImage layout. The extracted AppDir contained the `AppRun` launcher, a
`lalr-parser.desktop` entry, the 512 × 512 application icon, the bundled runtime's
legal notices, `LICENSE`, and `THIRD-PARTY-NOTICES.md`. `X-AppImage-Version=1.0.0`
was recorded in the desktop entry. The application started under Xvfb with
`JAVA_HOME` unset and the window icon visible.

The image-generation outputs are not committed; the workflow publishes them as
release assets. Checksums are generated in the release job and published as
`SHA256SUMS`.

### 6.1 Published release

The [v1.0.0 release](https://github.com/termitepreston/lalr-parser/releases/tag/v1.0.0)
is public and not marked as a draft or pre-release. The downloaded assets were
verified with `sha256sum --check SHA256SUMS`:

| Asset | Bytes | SHA-256 |
|---|---:|---|
| `LALR-Parser-1.0.0-windows-x64.exe` | 30,995,326 | `bb040f1762c3d9986dd8d2b58045bd4a4e898d29842ba95a41bf3b54684667d3` |
| `LALR-Parser-1.0.0-linux-x86_64.AppImage` | 32,705,016 | `6a7016386b0f8aa9352530e27aa5a3141174da5f41f4e930c12272625119ebe3` |

The Windows download is a PE32+ GUI executable for x86-64; the Windows job
smoke-launched it for 15 seconds. The Linux download was made executable, started
from the published asset under Xvfb with `APPIMAGE_EXTRACT_AND_RUN=1`, and displayed
the main window with `WM_CLASS` `lalr-ui-Main`. The release also carries `LICENSE`,
`THIRD-PARTY-NOTICES.md`, and `SHA256SUMS`.

## 7. Known limitations

These are scope or verification limitations, not regressions:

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
  states; the CLR-to-LALR merge map is used only for display (I-state constituents)
  and the automated test invariant.
- Swing rendering, real X11 interactions, and appearance changes are verified through
  the temporary Xvfb harnesses and captured screenshots described in §5, not by the
  headless Maven suite.
- Appearance changes (theme and font choices) are applied live and stored with Java
  Preferences. The verification sandbox could not lock the user-preferences store, so
  cross-restart persistence was not exercised.
- The Windows and Linux portable artifacts are unsigned. Windows SmartScreen and
  Linux desktop integration may warn; code signing and notarization are not part of
  the pipeline.
- The Windows portable build is a self-extracting wrapper; its extracted app-image
  is cached per user. The Linux AppImage's normal launch uses FUSE 2, with an
  extraction fallback when FUSE is unavailable.
