# LALR(1) Parser — Group 9

A desktop grammar-analysis workbench and interactive LR parser for the Group 9
Compiler Design project. The application implements a hand-written grammar reader,
LR(0) / canonical LR(1) / LALR(1) automata, SLR(1)/LALR(1)/CLR(1) parsing tables,
conflict reporting, stack-parser trace playback, and a parse-tree view.

![The Grammar phase after analyzing sample A](docs/screenshots/02-sample-a-grammar.png)

## Download portable builds (GitHub Releases)

The [GitHub Releases page](https://github.com/termitepreston/lalr-parser/releases/latest)
provides standalone builds with a bundled Java 21 runtime. No JDK, Maven, or
installer is required:

| Platform | Download | Launch |
|---|---|---|
| Windows 10/11 x64 | [LALR-Parser-1.0.0-windows-x64.exe](https://github.com/termitepreston/lalr-parser/releases/latest/download/LALR-Parser-1.0.0-windows-x64.exe) | Double-click. This is one self-extracting executable, not an installer. The first launch extracts the bundled app-image under `%LOCALAPPDATA%\warp\packages\LALR-Parser`; later launches reuse it. |
| Linux x86_64 | [LALR-Parser-1.0.0-linux-x86_64.AppImage](https://github.com/termitepreston/lalr-parser/releases/latest/download/LALR-Parser-1.0.0-linux-x86_64.AppImage) | `chmod +x` the file and run it. If FUSE 2 is unavailable, run it with `APPIMAGE_EXTRACT_AND_RUN=1`. |

Downloads include [SHA256SUMS](https://github.com/termitepreston/lalr-parser/releases/latest/download/SHA256SUMS),
the project [LICENSE](LICENSE), and `THIRD-PARTY-NOTICES.md`. The packagers are
unsigned, so Windows SmartScreen or Linux desktop integration may ask for
confirmation. Build and release details are in
[docs/PORTABLE-BUILDS.md](docs/PORTABLE-BUILDS.md).

## Build and run from source

Prerequisites: **JDK 21 or later** and **Maven 3.9 or later**.

```bash
mvn test
mvn package
java -jar target/lalr-parser-1.0.0.jar
```

`mvn package` builds the self-contained executable JAR. The application needs no
network access at runtime. The test suite is headless.

## What it does

- Parses line-oriented BNF grammars with a hand-written recursive-descent reader,
  reporting hard errors, warnings, and source locations.
- Builds the LR(0) automaton, the canonical LR(1) automaton, and LALR(1) kernel
  lookaheads by the dummy-lookahead propagation algorithm.
- Shows a LALR(1) item-set view whose state names list the canonical CLR(1)
  states that share each LR(0) core, alongside the LR(0) and CLR(1) views.
- Builds SLR(1), LALR(1), and CLR(1) ACTION/GOTO tables, highlights conflict cells,
  and blocks simulation for conflicted tables.
- Replays a complete stack-parser trace with step controls and shows the current
  stack, remaining input, action, state, and ACTION/GOTO lookup.
- Builds the parse tree only when the simulation reaches accept, with a graphical
  zoom/pan canvas and an indented outline view.
- Typesets productions, items, lookahead sets, graph labels, and tree labels with
  JLaTeXMath; the source editors stay plain text.
- Uses bundled Inter, Geist Mono, and STIX Two Math fonts, Lucide icons, macOS
  light/dark FlatLaf themes, analysis and replay progress, and a Settings dialog
  for the three font families and sizes.

## Using the application

Start at the **Grammar** phase, type or open a grammar, then press **Analyze**.
The vertical phases are `Grammar`, `FIRST`, `Item Sets`, `Lookaheads`, `Tables`,
`Parse`, `Parse Tree`, and `Compare`. The bundled **Samples** menu loads grammars
`A — LALR(1) not SLR(1)`, `B — LR(1) not LALR(1)`, `C — Expression grammar`, and
`D — Epsilon grammar`, together with each sample's first valid input.

The **Item Sets** phase has LR(0), CLR(1), and LALR(1) views. LALR state names
such as `I_{1,9}` identify the canonical CLR states grouped by the shared LR(0)
core; the CLR view also shows which LALR state each canonical state merges into.
The **Settings** menu controls the interface, monospace, and LaTeX math fonts and
sizes; the status-bar switch (or **Settings → Dark mode**) toggles the macOS light
and dark themes. Analysis uses a status-bar progress bar, and the Parse phase has
a step progress bar for replay.

The full walkthrough is in [docs/USER-GUIDE.md](docs/USER-GUIDE.md). The normative
description is [docs/SPEC.md](docs/SPEC.md).

## Bundled samples

| Sample | Description | LR(0) / SLR(1) / LALR(1) states | CLR(1) states | Key result |
|---|---|---:|---:|---|
| A | LALR(1) not SLR(1) | 10 | 14 | SLR conflict at state 4 on `=` (`s8, r5`); LALR/CLR conflict-free |
| B | LR(1) not LALR(1) | 13 | 14 | LALR reduce/reduce at state 4 on `d` and `e` (`r5, r6`); CLR conflict-free |
| C | Expression grammar | 12 | 22 | All three modes conflict-free |
| D | Epsilon grammar | 6 | 6 | All three modes conflict-free; default input is empty |

All 26 Appendix B cases are checked in all three modes by the automated tests. See
[docs/TEST-REPORT.md](docs/TEST-REPORT.md) for the expected/actual matrix and the
GUI verification record.

## Repository layout

```text
pom.xml                      Maven build, pinned library versions
.github/workflows/           Portable builds and GitHub release workflow
packaging/                   jlink/jpackage/AppImage/Warp scripts and notices
src/main/java/lalr/core/     Headless grammar, analysis, tables, parser, trace, tree
src/main/java/lalr/ui/       Swing/FlatLaf workbench, LaTeX renderer, custom canvases
src/main/resources/fonts/    Bundled Inter, Geist Mono, and STIX Two Math fonts + OFL notices
src/main/resources/icons/    Bundled Lucide SVG icons + ISC licence/attribution
src/test/java/               JUnit 5 core and headless UI smoke tests
samples/                     Four bundled grammars and the Appendix B inputs
docs/                        SPEC, user guide, test report, ADRs, implementation poster, screenshots
slides/                      Offline interactive implementation presentation
```

## Tests and build verification

```bash
mvn test
mvn package
```

The suite currently contains **29 tests**: 21 headless core tests covering the
grammar reader, automata, LALR propagation, tables, parser trace/tree, and conflict
counts, plus 8 headless Swing tests that construct the workbench and exercise
samples A–D, blocked modes, invalid grammars, invalid input, reserved-token handling,
bundled fonts/icons, state-name notation, and math scaling.

The tag-triggered portable-build workflow runs the suite on Linux and Windows, builds
the standalone binaries, and smoke-tests both before publishing a release.

## Documentation

- [Specification](docs/SPEC.md)
- [User guide](docs/USER-GUIDE.md)
- [Test report](docs/TEST-REPORT.md)
- [Glossary](GLOSSARY.md)
- [Architecture decision records](docs/adr/)
- [LALR(1) workflow poster](docs/lalr-workflow.pdf) — the developer-level Typst/Fletcher
  data-flow map from user input through the Java core to the parse tree (preview:
  [`docs/lalr-workflow-preview.png`](docs/lalr-workflow-preview.png); source and
  regeneration notes are under `docs/lalr-workflow*`).
- [Interactive slide deck](slides/index.html) — open `slides/index.html` directly;
  it is static, local, and offline.
- [Portable builds and releases](docs/PORTABLE-BUILDS.md) — build, packaging, release,
  and runtime details.

## License

This project is released under the **MIT + NO CLAUDE License (MITNC-1.0)**. See
[`LICENSE`](LICENSE) for the full terms. The license is also packaged in the shaded
application JAR as `LICENSE`.

## Dependencies and licenses

| Dependency | Version | Use | License |
|---|---|---|---|
| `com.formdev:flatlaf` | 3.8 | Swing look and feel; macOS light/dark | Apache License 2.0 |
| `com.formdev:flatlaf-extras` | 3.8 | SVG `FlatSVGIcon` rendering | Apache License 2.0 |
| `com.github.weisj:jsvg` | 2.2.0 | Transitive SVG renderer for FlatLaf extras | MIT |
| `org.scilab.forge:jlatexmath` | 1.0.7 | LaTeX-typeset labels | GPLv2 with Classpath Exception |
| `org.junit.jupiter:junit-jupiter` | 5.14.5 | Tests only | EPL 2.0 |
| Bundled fonts | Inter 4.1, Geist Mono 1.10.0, STIX Two Math | Interface, monospace, and math typography | SIL Open Font License 1.1 |
| Lucide icons | 1.94.0 | Application and slide-deck icon assets | ISC |

Application font licenses and notices are in
[`src/main/resources/fonts/licenses/`](src/main/resources/fonts/licenses/) and
[`src/main/resources/fonts/NOTICE.md`](src/main/resources/fonts/NOTICE.md). Application
icon licensing and attribution are in
[`src/main/resources/icons/lucide/`](src/main/resources/icons/lucide/). The slide deck
vendors its own copies under [`slides/assets/`](slides/assets/) with the same
open-license notices. Dependency JARs and their notices are included in the shaded
application JAR.
