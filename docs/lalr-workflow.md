# LALR(1) workflow diagram

A single-page, zoom-and-pan vector diagram of the LALR(1) Parser workbench,
built with Typst and the [Fletcher](https://typst.app/universe/package/fletcher)
diagram package, for issue #6.

## Deliverables

| File | Purpose |
|---|---|
| [`lalr-workflow.typ`](lalr-workflow.typ) | Typst source. Edit here; compile comments are at the top. |
| [`lalr-workflow.pdf`](lalr-workflow.pdf) | The compiled diagram: one large vector PDF page. |
| [`lalr-workflow-preview.png`](lalr-workflow-preview.png) | 144 dpi preview of the same page (7680 × 5480 px). |
| [`lalr-workflow-vendor/`](lalr-workflow-vendor/) | Pinned offline copies of the Typst packages used by the source. |

The diagram is one custom page, **3840 × 2740 pt** (53.33 × 38.06 in; about
1.40:1), not a set of A4 pages. It is sized for an “infinite canvas” PDF viewer
where the user pans and zooms. All nodes, edges, text, and math are vector; no
raster images are used.

## Versions

| Tool / package | Version | Notes |
|---|---:|---|
| Typst | 0.15.1 | `/usr/bin/typst` |
| Fletcher | 0.6.0 | `@preview/fletcher:0.6.0`; supports Typst ≥ 0.15.0 |
| CeTZ (transitive) | 0.5.3 | pulled in by Fletcher |
| oxifmt (transitive) | 1.0.0 | pulled in by CeTZ |
| STIX Two Text / STIX Two Math | local static OTF files | loaded by Typst font discovery; see below |

The Fletcher package manager cache held several versions; this diagram is
pinned to and tested with **Fletcher 0.6.0**.

## Regenerate

From the repository root:

```bash
# normal build (downloads missing packages through Typst's package manager)
typst compile --font-path slides/assets/fonts docs/lalr-workflow.typ docs/lalr-workflow.pdf

# offline build against the vendored packages in docs/
typst compile --font-path slides/assets/fonts \
  --package-path docs/lalr-workflow-vendor \
  docs/lalr-workflow.typ docs/lalr-workflow.pdf

# optional 144 dpi preview (the command above writes docs/lalr-workflow-preview.png)
pdftoppm -f 1 -singlefile -r 144 -png \
  docs/lalr-workflow.pdf docs/lalr-workflow-preview
```

The repository's `slides/assets/fonts/` already contains the STIX Two Text and Math
files used by the diagram; passing it as `--font-path` makes regeneration
self-contained without a system font installation.

The vendored packages are unmodified copies of the Typst package cache entries
under `preview/`; their `LICENSE` files are retained. The vendored set is
Fletcher 0.6.0, CeTZ 0.5.3, and oxifmt 1.0.0. An offline compile was verified
with `--package-path docs/lalr-workflow-vendor` and an empty package cache.
Fonts are vendored for the slide deck under `slides/assets/fonts/`; the compiled PDF
embeds them.

## What the diagram shows

1. **Workbench pipeline** — the eight phases in UI order: Grammar → FIRST →
   Item Sets → Lookaheads → Tables → Parse → Parse Tree → Compare, with the
   Analyze/Simulate triggers, inputs, and settings entry points.
2. **Grammar front end** — line-oriented BNF input, the hand-written
   recursive-descent reader, syntax/semantic checks and non-blocking
   warnings, the augmented grammar, and production 0.
3. **Nullable / FIRST / FOLLOW** — the fixed-point definitions and a
   FIRST/FOLLOW check for grammar (a).
4. **LR(0) and canonical CLR(1)** — closure, kernels, GOTO and the parallel
   canonical CLR(1) branch, including the merge map from CLR states to
   LR(0) cores and the automated-test invariant. CLR is explicitly marked as
   validation/comparison only, never the LALR(1) table builder.
5. **LALR(1) lookahead propagation** — seed state 0 with `$`, close each
   kernel item with dummy `#`, classify spontaneous lookaheads versus
   propagation edges, run the fixed point, and obtain the final sets. A
   compact grammar (a) worked example shows state 0 seeded with `$`, state 1
   with `{=, $}`, and state 4 with `$` only (and why SLR gets the state-4
   `s8/r5` conflict).
6. **Tables and conflicts** — SLR(1), LALR(1), and CLR(1) reduce-lookahead
   sources, shared shift/GOTO/ACCEPT rules, conflict cells, blocking of
   simulation, and the Compare summary.
7. **Parsing and trees** — input tokenization and reserved markers, the
   stack-parser action loop, the full trace shape, and the parse tree built
   on accept (production-labeled internal nodes, explicit ε leaves, no
   production 0 or `$`).

The colour key is in the diagram footer: peach for grammar/input, sage for
sets/trees, dusty blue for automata/parser, lavender for the LALR(1) focus,
butter for tables/compare, and rose for conflicts/blocking.

## Verification record

- `typst compile` (both the normal command and the vendored offline command)
  succeeded.
- `pdfinfo docs/lalr-workflow.pdf` reports one page, 3840 × 2740 pt,
  PDF 1.7; the document title/author are set in the source.
- `pdffonts` reports only the four STIX Two faces (Text Regular/SemiBold/Bold
  and Math Regular), all embedded as subsets. Text arrows are rendered with
  STIX Two Math fallback rather than a second serif family.
- `pdfimages -list` lists no raster image objects.
- The page was rendered at 48, 96, 120, and 144 dpi and inspected panel by
  panel for clipping, overlap, and legibility; the 144 dpi result is the
  preview file above.
- The grammar (a) values (state 1 `{=, $}`, state 4 `$` for `[S → L • = R]`
  and `[R → L •]`, and the SLR state-4 `s8/r5` conflict) were checked against
  `docs/SPEC.md` Appendix A.

## Fonts and licenses

- **STIX Two Text / STIX Two Math** are distributed under the SIL Open Font
  License 1.1. They are installed locally under
  `~/.local/share/fonts/stix2/static_otf/` and are not vendored in this
  directory.
- **Fletcher 0.6.0** — MIT license (Copyright © 2023 Joseph Wilson). Vendored
  with its `LICENSE` file.
- **CeTZ 0.5.3** — LGPL-3.0-or-later. Vendored with its `LICENSE` file.
- **oxifmt 1.0.0** — MIT OR Apache-2.0. Vendored with its `LICENSE` file.
- **Typst 0.15.1** — Apache-2.0 build tool.

## Caveats

- The page is deliberately enormous. Standard A4/Letter printing is not
  meaningful; use a PDF viewer with zoom/pan or print on a large-format
  plotter.
- Layout is authored with explicit point coordinates and fixed panel sizes.
  If a larger text edit causes a paragraph to wrap, check the corresponding
  card height (the working cards are 840 pt high inside a 1070 pt analysis
  panel).
- One compact worked example (grammar (a)) is included; the full 26-case
  reference matrix is in `docs/TEST-REPORT.md` and `docs/SPEC.md`.
- The diagram summarizes the user-facing workbench and analysis semantics; it
  does not attempt to reproduce every GUI control (for example playback speed
  controls and the conflict-detail list are summarized rather than shown).
