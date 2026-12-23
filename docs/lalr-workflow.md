# LALR(1) Parser — developer data-flow diagram

This poster was re-authored for issue #8. It replaces the conceptual phase map
from issue #6 with a function-level data-flow reference to the Java
implementation at **HEAD 4136d6e**. It is still one pan-and-zoom vector page in
the Typst/Fletcher stack, with the existing paper palette.

## Files

| File | Purpose |
|---|---|
| [`lalr-workflow.typ`](lalr-workflow.typ) | Typst source, with compile instructions at the top. |
| [`lalr-workflow.pdf`](lalr-workflow.pdf) | The one-page vector diagram. |
| [`lalr-workflow-preview.png`](lalr-workflow-preview.png) | 120 dpi preview (10000 × 8200 px). |
| [`lalr-workflow-vendor/`](lalr-workflow-vendor/) | Pinned offline copies of Fletcher 0.6.0, CeTZ 0.5.3, and oxifmt 1.0.0. |

## Canvas and versions

- **Page:** one custom **6000 × 4920 pt** page (83.33 × 68.33 in; about 1.22:1).
  It is not a set of A4 pages. All marks and text are vector.
- **Typst:** 0.15.1 (`/usr/bin/typst`).
- **Fletcher:** 0.6.0 (`@preview/fletcher:0.6.0`), with **CeTZ 0.5.3** and
  **oxifmt 1.0.0** as transitive packages.
- **Fonts:** **STIX Two Text** and **STIX Two Math** from
  `slides/assets/fonts/` (bundled for the slide deck), and **Geist Mono
  Regular/Bold** from `src/main/resources/fonts/`
  (`GeistMono-Regular.ttf`, `GeistMono-Bold.ttf`). The Geist Mono license is
  `src/main/resources/fonts/licenses/Geist-OFL.txt`.
- **Source baseline:** Java HEAD `4136d6e`; the diagram names the classes,
  methods, fields, and records in `src/main/java/lalr/{core,ui}`.

## Regenerate

Both font roots are in the repository and must be on the compile command.

```bash
cd /home/alazar/dev/lalr-parser

# final build against the vendored Typst packages
typst compile --package-path docs/lalr-workflow-vendor \
  --font-path src/main/resources/fonts:slides/assets/fonts \
  docs/lalr-workflow.typ docs/lalr-workflow.pdf

# normal build (Typst's package cache; downloads missing packages if needed)
typst compile --font-path src/main/resources/fonts:slides/assets/fonts \
  docs/lalr-workflow.typ docs/lalr-workflow.pdf

# 120 dpi preview
pdftoppm -f 1 -singlefile -r 120 -png \
  docs/lalr-workflow.pdf docs/lalr-workflow-preview
```

Both `--font-path` roots are explicit, so regeneration does not depend on
system-installed fonts.

## What the diagram now shows

The poster is organized as a data-flow spine followed by method-level
exploded views. Edges in the top rail are labelled with the actual Java
type/value; boxes below name classes, methods, fields, and records.

1. **End-to-end rail (01):** a two-row Fletcher flow. The top row runs
   `GrammarPhasePanel.editor` / `AnalysisPanel.analyze()` / `GrammarReader.read`
   / `Analyzer.analyze` / `AnalysisPanel.applyOutcome`. The bottom row starts
   from `ParsePhasePanel` input/mode, runs through `AnalysisPanel.simulate`,
   `Parser.parse`, `ParseResult`, `ParsePhasePanel.showParseResult`, and ends at
   `ParseTreePhasePanel.setTree → TreeCanvas.setTree` (the final
   `ParseResult.tree`). Visible edge labels include `String grammarText`,
   `String text`, `Grammar`, `AnalysisResult`, `String inputText`,
   `ParsingMode`, `ParsingTable`, `ParseResult`, and `ParseTree`.
2. **`Analyzer.analyze(Grammar)` strip (02):** the exact constructor sequence:
   `FirstFollow`, `Lr0Automaton`, `Lr1Automaton`, `LalrLookaheads`,
   `LalrMergeMap`, `ParsingTableBuilder.build(mode)` for every `ParsingMode`,
   `Comparison`, and `AnalysisResult`, with the construction/dependency order.
3. **Front end, sets, automata (03):** `GrammarReader.read(String)` and its
   `tokenize`, `parseProduction`, `parseAlternatives`, `parseAlternative`, and
   `validateAndBuild` paths; the `Grammar` field/records; `FirstFollow` with
   `computeNullable`, `computeFirst`, `computeFollow`, `firstOfSequence`, and
   `firstOfSuffixWithLookahead`; `Lr0Automaton` closure/BFS/GOTO/kernel items;
   and the dashed-as-blue `Lr1Automaton`/`Lr1Closure.closure` comparison branch.
4. **LALR and tables (04):** the highlighted lavender
   `LalrLookaheads(Grammar, Lr0Automaton, FirstFollow)` constructor with the
   state-0 `$` seed, `Lr1Closure.closureOf(new Lr1Item(K, Terminal.DUMMY), …)`,
   spontaneous/propagating classification, fixed-point union, final
   `kernelLookaheads`, `allLookaheads` via `Lr1Closure.closure`, and
   `PropagationEdge`; a compact grammar (a) check (state 1 `{=, $}`, state 4
   `{R → L •}` with `$`). Next to it is the display-only `LalrMergeMap`, which
   groups canonical CLR states by LR(0) core and names groups
   `I_{clr1,clr2,…}` (e.g. `I_{1,9}`). The cards make explicit that production
   LALR lookaheads never come from this map. Then
   `ParsingTableBuilder.build`/`buildSlr`/`buildLalr`/`buildClr`,
   `addShiftActions`/`addGotoActions`/`addAction`, `ParsingTable` actions,
   conflicts, `conflictCells`, `stats`, `isParseable`, `Comparison`, and
   `AnalysisResult`.
5. **UI entry, parser, and finishing paths (05):** `MainFrame` loaders,
   `GrammarPhasePanel.grammarText()`, `ParsePhasePanel.inputText()`/`mode()`,
   editor/mode listeners, the `SwingWorker<AnalysisOutcome, Void>` in
   `AnalysisPanel.analyze`, `computeAnalysis`, invalidation, the
   `Parser.parse → InputTokens.tokenizeAndValidate → parseTokens` stack loop
   (`stateStack`, `symbolStack`, `nodeStack`, `trace`, shift/reduce/accept/error),
   `TraceRow`, `ParseTree.Token`/`Internal`/`Epsilon`, `ParseResult`, and the
   render paths: phase `showAnalysis` methods, `ItemSetsPhasePanel.rebuildGraph
   → DfaCanvas.setGraph`, `ParsePhasePanel.showParseResult`, and
   `AnalysisPanel.viewParseTree`/`parseStepChanged` →
   `ParseTreePhasePanel.setTree` → `TreeCanvas.setTree`. The final node shows
   the `ParseTree` displayed by the tree canvas.
6. **Footer:** color key, the application phase-strip order (Grammar → FIRST →
   Item Sets → Lookaheads → Tables → Parse → Parse Tree → Compare), and build
   metadata.

Key code blocks cover the grammar-reader entry and production parsing, LR(0)
closure/GOTO, LR(1) closure, LALR propagation, the table-construction loop, and
the parser loop. They are code-like pseudo-code or condensed excerpts; an
ellipsis means the source has more lines. The canonical source remains
`src/main/java/lalr` at HEAD `4136d6e`.

## Verification record

- `typst compile` passed for the final vendored build, the normal cached-package
  build, and an offline build with an empty package cache.
- `pdfinfo`: **1 page**, **6000 × 4920 pt**, PDF 1.7, 210,975 bytes.
- `pdffonts`: embedded subsets of STIX Two Text (Regular/SemiBold/Bold), STIX
  Two Math Regular, and Geist Mono Regular/Bold.
- `pdfimages -list`: no raster image objects.
- Preview: 120 dpi, 10000 × 8200 px, visually inspected for clipping/overlap.
- The grammar (a) values (state 1 `{=, $}`, state 4 `[R → L •]` with `$`, and
  the SLR `FOLLOW(R)` conflict note) were checked against
  `docs/SPEC.md` Appendix A.
- The Java references were checked against HEAD `4136d6e`; this update touched only
  files under `docs/lalr-workflow*` and did not edit `src/`, `slides/`, `README.md`,
  or `pom.xml`.

## Licenses

- **STIX Two** — SIL Open Font License 1.1; bundled for the slide deck under
  `slides/assets/fonts/`.
- **Geist Mono** — SIL Open Font License 1.1; in `src/main/resources/fonts/`
  with its license in `src/main/resources/fonts/licenses/Geist-OFL.txt`.
- **Fletcher 0.6.0** — MIT (Copyright © 2023 Joseph Wilson); vendored.
- **CeTZ 0.5.3** — LGPL-3.0-or-later; vendored.
- **oxifmt 1.0.0** — MIT OR Apache-2.0; vendored.
- **Typst 0.15.1** — Apache-2.0 build tool.

## Caveats

- The page is enormous (83.33 × 68.33 in); use zoom/pan. A4/Letter printing is
  not meaningful.
- The layout uses fixed point coordinates and fixed card heights. A longer code
  excerpt or text edit can overflow a card; increase that card's height and
  shift the rows below it.
- The code blocks are pseudo-code/excerpts, not compiled snippets; the source
  of truth is always the Java tree at HEAD `4136d6e`.
- Both font paths are required. The fonts are in the repository: STIX Two under
  `slides/assets/fonts/` and Geist Mono under `src/main/resources/fonts/`.
- The top rail is a call/data-flow spine, not a single stack trace: it combines
  menu, editor, button, and background-worker entry points into the actual
  object route from input strings to the final tree.
