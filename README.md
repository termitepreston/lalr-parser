# LALR(1) Parser — Group 9

A desktop grammar-analysis workbench and interactive LR parser for the Group 9
Compiler Design project. The application implements a hand-written grammar reader,
LR(0) / canonical LR(1) / LALR(1) automation, SLR(1)/LALR(1)/CLR(1) parsing tables,
conflict reporting, stack-parser trace playback, and a parse-tree view.

![The Grammar phase after analyzing sample A](docs/screenshots/02-sample-a-grammar.png)

## Quick start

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
- Builds SLR(1), LALR(1), and CLR(1) ACTION/GOTO tables, highlights conflict cells,
  and blocks simulation for conflicted tables.
- Replays a complete stack-parser trace with step controls and shows the current
  stack, remaining input, action, state, and ACTION/GOTO lookup.
- Builds the parse tree only when the simulation reaches accept, with a graphical
  zoom/pan canvas and an indented outline view.
- Typesets productions, items, lookahead sets, graph labels, and tree labels with
  JLaTeXMath; the source editors stay plain text.

## Using the application

Start at the **Grammar** phase, type or open a grammar, then press **Analyze**.
The vertical phases are `Grammar`, `FIRST`, `Item Sets`, `Lookaheads`, `Tables`,
`Parse`, `Parse Tree`, and `Compare`. The bundled **Samples** menu loads grammars
`A — LALR(1) not SLR(1)`, `B — LR(1) not LALR(1)`, `C — Expression grammar`, and
`D — Epsilon grammar`, together with each sample's first valid input.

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
pom.xml                      Maven build, pinned FlatLaf/JLaTeXMath/JUnit versions
src/main/java/lalr/core/     Headless grammar, analysis, tables, parser, trace, tree
src/main/java/lalr/ui/       Swing/FlatLaf workbench, LaTeX renderer, custom canvases
src/test/java/               JUnit 5 core and headless UI smoke tests
samples/                     Four bundled grammars and the Appendix B inputs
docs/                        SPEC, glossary, ADRs, user guide, test report, screenshots
slides/                      Offline interactive 15-slide presentation
```

## Tests and build verification

```bash
mvn test
mvn package
```

The suite currently contains **26 tests**: 20 headless core tests covering the
grammar reader, automata, LALR propagation, tables, parser trace/tree, and conflict
counts, plus 6 headless Swing smoke tests that construct the workbench and exercise
samples A–D, blocked modes, invalid grammars, invalid input, and reserved-token
handling.

## Documentation

- [Specification](docs/SPEC.md)
- [User guide](docs/USER-GUIDE.md)
- [Test report](docs/TEST-REPORT.md)
- [Glossary](GLOSSARY.md)
- [Architecture decision records](docs/adr/)
- [Interactive slide deck](slides/index.html) — open `slides/index.html` directly;
  it is static, local, and offline.

## License

This project is released under the **MIT + NO CLAUDE License (MITNC-1.0)**. See
[`LICENSE`](LICENSE) for the full terms.

## Dependencies and licenses

| Dependency | Version | Use | License |
|---|---|---|---|
| `com.formdev:flatlaf` | 3.8 | Swing look and feel | Apache License 2.0 |
| `org.scilab.forge:jlatexmath` | 1.0.7 | LaTeX-typeset labels | GPLv2 with Classpath Exception |
| `org.junit.jupiter:junit-jupiter` | 5.14.5 | Tests only | EPL 2.0 |
| Lucide icons | 1.94.0 | Slide-deck icon assets | ISC |

The slide deck's vendored icon license is at
[`slides/assets/icons/LICENSE`](slides/assets/icons/LICENSE), with attribution in
[`slides/assets/icons/NOTICE.md`](slides/assets/icons/NOTICE.md). Dependency JARs and
their notices are included in the shaded application JAR.
