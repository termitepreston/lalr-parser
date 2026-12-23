# Group 9 — LALR(1) Parser implementation deck

An interactive, offline, 16:9 implementation presentation for developers. It follows
the final application at `HEAD 4136d6e` from UI input through `GrammarReader`,
`Analyzer`, the table builders, the parser loop, and the displayed parse tree.

The deck is a static local folder: open [`index.html`](index.html) directly in a
modern browser (or through `file://`). There is no build step, no server, no
framework, no third-party JavaScript or CSS library, and no runtime network request.

- **18 slides**, planned for a 15–20 minute presentation; the timing hints total
  **17:30**, including the live-demo allocation on slide 12.
- **Implementation talk**, not a conceptual LALR introduction.
- **White Beamer-like visual language**: white slide surface, dark ink, thin gray
  rules, square corners on every rectangular container/control/frame/overlay. The
  muted pastel palette appears only in diagrams and algorithm visualisations.
- **Typography**: STIX Two Text for prose and headings, STIX Two Math for
  mathematical text, and Geist Mono for pseudocode and Java identifiers. All three
  families are bundled locally with their licenses.

The deck does not replace the live application demonstration. The title slide and
the help overlay carry the live-demo cue; the timing plan allocates the demonstration
to the UI event/render-flow slide.

## Quick start

1. Open [`index.html`](index.html) in Chrome, Edge, Firefox, or Safari.
2. Press <kbd>F</kbd> for fullscreen, <kbd>O</kbd> for the overview, and <kbd>?</kbd>
   for the control/help overlay.
3. Use <kbd>→</kbd> / <kbd>Space</kbd> or the footer **Next** button to advance.
4. For the live demonstration, switch to the built application after slide 12's UI
   event/render flow: sample A → **Analyze** → parse `id = id` → **Simulate** → step to
   **accept** → **View parse tree**; then inspect the LALR(1) Item Sets view.

The deck's demos replay fixed arrays in [`data.js`](data.js). The deck contains no
second parser implementation.

## Files

| Path | Purpose |
|---|---|
| `index.html` | The 18 slides, presentation chrome, overlays, and demo markup. |
| `styles.css` | Complete local stylesheet: `@font-face` rules, 16:9 stage, white theme, diagram/demo styling, and reduced-motion rules. The previous paper-style stylesheet was replaced. |
| `deck.js` | Navigation, overview/help, deep links, and the interactive demos, filters, and gallery. |
| `data.js` | Precomputed verified propagation, parser-trace, merge, and Appendix B data. Retained from the verified source; no parser is implemented in the deck. |
| `assets/fonts/` | Bundled STIX Two Text/Math and Geist Mono files, with `OFL.txt`, `Geist-OFL.txt`, and `NOTICE.md`. |
| `assets/icons/` | Retained Lucide icon assets with `LICENSE` and `NOTICE.md`. The deck renders no icons. |
| `assets/screenshots/` | Real captures copied from `docs/screenshots/`, including the parse-tree capture used by the UI slide. |
| `README.md` | This guide. |

The full LALR(1) developer workflow poster is at
[`docs/lalr-workflow.pdf`](../docs/lalr-workflow.pdf); the title slide, closing slide,
and help overlay link to it.

## Keyboard and pointer controls

| Input | Action |
|---|---|
| <kbd>→</kbd>, <kbd>↓</kbd>, <kbd>Space</kbd>, <kbd>PgDn</kbd> | Next slide |
| <kbd>←</kbd>, <kbd>↑</kbd>, <kbd>PgUp</kbd> | Previous slide |
| <kbd>Home</kbd> / <kbd>End</kbd> | First / last slide |
| <kbd>F</kbd> | Enter or leave full screen |
| <kbd>O</kbd> | Open/close the overview |
| <kbd>?</kbd> or <kbd>H</kbd> | Open/close the controls overlay |
| <kbd>Esc</kbd> | Close an overlay, or leave full screen |

- Clicking the slide background (outside buttons, links, tables, code blocks, and
  interactive demonstration regions) advances to the next slide.
- The top-left brand returns to slide 1. The footer provides **Back** and **Next**.
- Deep links use `#slide-N`, for example `#slide-7`; links are reflected in the
  address while presenting.
- The **Overview** and **Help** buttons in the top bar mirror the keyboard shortcuts.
- The overview is built from the `data-title`, `data-summary`, and `data-duration`
  attributes of each slide section. At viewport heights of 820px or less, the overview
  omits its short summaries so that every slide card remains visible; all titles and
  timings remain.

## Presentation plan

| # | Slide | Approx. | Presenter cue |
|---:|---|---:|---|
| 1 | Title | 0:20 | Implementation talk; title-slide live-demo cue. |
| 2 | Data flow from grammar input to parse tree | 0:55 | `MainFrame` / `AnalysisPanel` entry, the two result objects, and the phase fan-out. |
| 3 | `GrammarReader`: recursive-descent front end | 0:45 | Line tokenization, alternatives, validation, diagnostics. |
| 4 | `FirstFollow`: nullable, FIRST, and FOLLOW | 0:40 | Fixed points and `firstOfSuffixWithLookahead`. |
| 5 | `Lr0Automaton`: closure, kernels, and GOTO | 0:45 | BFS construction, interned closures, and the absence of lookaheads. |
| 6 | `LalrLookaheads`: lookahead propagation | 1:00 | Seed, dummy `#`, spontaneous/propagating edges, fixed point, `buildAllLookaheads`. |
| 7 | Grammar (a): propagation from state 0 to state 1 | 1:35 | Interactive step-through; active pseudocode line and closure groups. |
| 8 | Canonical LR(1) states and the display-only merge map | 1:30 | CLR/LALR toggle and the grammar (b) reduce/reduce cells. |
| 9 | `ParsingTableBuilder`: three table constructions | 0:55 | SLR/LALR/CLR state and reduce-lookahead sources; conflict storage. |
| 10 | `Parser.parseTokens`: the shift/reduce loop | 1:30 | Trace controls and pseudocode line highlighting. |
| 11 | `ParseTree` construction | 0:45 | Token, Internal, and Epsilon nodes; `ParseResult`. |
| 12 | UI event and render flow | 2:40 | SwingWorker, `applyOutcome`, phase panels, canvases; includes the live-demo allocation. |
| 13 | Application phases | 0:35 | Gallery tabs for Grammar, LALR Item Sets, Tables, and Parse. |
| 14 | Verification: tests and invariants | 0:55 | 29 headless tests, invariants, and the external Xvfb checks. |
| 15 | Reference counts and Appendix B outcomes | 1:15 | Grammar a–d filters; 78 expected outcomes match. |
| 16 | LALR(1) in Yacc and Bison | 0:35 | Bison's default LALR construction and conflict policy. |
| 17 | Limitations | 0:30 | Grammar language, conflicts, propagation-vs-merge scope, persistence, verification. |
| 18 | Conclusion | 0:20 | Implementation conclusions, poster link, and questions. |

The overview mirrors these titles, summaries, and durations and computes the total.

## Interactive components

- **Propagation (slide 7).** `Back`, `Next`, `Reset`, or the numbered steps move
  through the seven Appendix A.2/A.3 stages. The active pseudocode line, current
  closure group, and final-lookahead rows advance together. The final table shows
  grammar (a) state 1 `{=, $}`, state 4 `{$}`, and state 6 `{=, $}`. The dummy `#`
  does not appear in any final set. Future closure groups are dimmed rather than
  removed so the layout does not jump.
- **CLR/LALR merge (slide 8).** The default view is LALR(1). Toggling `CLR(1)` shows
  canonical states 4 and 7, which share the LR(0) core `{[A → c •], [B → c •]}` but
  have opposite lookahead assignments. In LALR mode the conflict table is rebuilt
  from `D.merge`, showing `d` and `e` with `r5, r6`. The merge map is explicitly
  labelled display-only; the LALR tables are built from propagated lookahead sets.
- **Parser trace (slide 10).** The trace controls are below the pseudocode block:
  `Back`, `Play`/`Pause`, `Next`, `Reset`, and a speed selector. A row in the trace
  table can be clicked directly. The current action's pseudocode branch is
  highlighted: accept lines, error lines, shift lines, or reduce lines. The table
  follows Appendix A.4 and the accept row appears at step 7. The canonical
  configuration shows the state/symbol stack, remaining input, action, top state,
  lookup, and GOTO.
- **Appendix B filters (slide 15).** Grammar buttons a–d select the corresponding
  subset of the 26-case matrix; inputs, validity, and all three mode outcomes are
  shown, with `blocked` visually distinguished.
- **Screenshot gallery (slide 13).** Four tabs switch between the Grammar, LALR Item
  Sets, Tables, and Parse captures. The Item Sets caption names the I-state notation
  (`I1,9`) and the canonical constituents.
- **Overview/help (all slides).** The overview lists all 18 slides and the computed
  total. Help documents navigation, the demos, the live demonstration, and the
  font/icon notices.

Motion follows the algorithm: the propagation and parser demos combine pseudocode
line highlighting with state data; the slide change is a short opacity transition.
`prefers-reduced-motion` reduces all CSS transitions and animations to effectively
zero. Playback is never started automatically.

## Application screenshots

The gallery and the UI-flow slide use real captures copied from `docs/screenshots/`.
Those source files are left untouched.

| File in `assets/screenshots/` | Source in `docs/screenshots/` | Use |
|---|---|---|
| `lalr-ui-grammar.png` | `02-sample-a-grammar.png` | Gallery: Grammar |
| `lalr-ui-itemsets.png` | `05b-sample-a-lalr-merge.png` | Gallery: LALR(1) Item Sets with I-state names |
| `lalr-ui-tables.png` | `12-sample-b-tables-lalr-conflicts.png` | Gallery: Tables, grammar (b) conflicts |
| `lalr-ui-parse.png` | `09-sample-a-parse-reduce.png` | Gallery: Parse trace |
| `lalr-ui-parse-tree.png` | `10-sample-a-parse-tree.png` | UI flow slide: Parse Tree after accept |

The filenames above are stable. The gallery labels and captions are defined in
`initGallery()` in `deck.js`; the image path and original caption remain in
`D.gallery`. If a capture is replaced, keep the same filename and approximately the
same 1360×900 aspect ratio. The gallery frame uses square corners and displays the
image without cropping.

## Visual language and typography

### Surface and corners

- White slide surface (`#ffffff`), dark ink (`#111111`), gray secondary text, and thin
  gray rules. No paper texture, colored bands, decorative title art, gradients,
  glows, or shadows.
- `* { border-radius: 0 !important; }` forces square corners on every rectangular
  container, button, tab, table, code panel, overlay, screenshot frame, and diagram
  box. There are no rounded rectangles.
- The muted pastel palette (blue, sage, lavender, peach, butter, rose) is confined to
  the data-flow diagram, state cards, stack/input chips, conflict/active-row
  highlights, and pseudocode line highlights. Chrome remains white/gray.
- No decorative icons are rendered. Functional controls are text buttons. The
  vendored Lucide assets and licenses remain under `assets/icons/`.

### Type scale at the 1600×900 stage

- Slide title: 42px; title slide: 70px.
- Body/lead: 26–28px; table data: approximately 19–20px; captions: 18px.
- Code and pseudocode: 20px; inline Java identifiers use at least 20px.
- The fixed 1600×900 stage scales uniformly to the viewport. Text and code were
  checked for clipping at both 1600×900 and 1366×768.

### Fonts and licenses

- **STIX Two Text** (Regular, Italic, SemiBold, SemiBoldItalic, Bold, BoldItalic) and
  **STIX Two Math** (Regular) are bundled from the local STIX Two distribution.
  Their license is [`assets/fonts/OFL.txt`](assets/fonts/OFL.txt); attribution is in
  [`assets/fonts/NOTICE.md`](assets/fonts/NOTICE.md). Source:
  <https://github.com/stipub/stixfonts>.
- **Geist Mono 1.10.0** (Regular, Medium, SemiBold, Bold) is copied unmodified from
  the application's `src/main/resources/fonts/` directory. Its license is
  [`assets/fonts/Geist-OFL.txt`](assets/fonts/Geist-OFL.txt). Source:
  <https://github.com/vercel/geist-font>.
- The fonts are declared with local `@font-face` rules. There are no web-font URLs,
  CDNs, or remote font services.
- Grammar items, lookahead sets, parser configurations, and tree labels use local
  HTML/CSS and STIX Two Math. No MathJax or other math library is used.
- The application's Lucide icon set and its ISC/MIT license/attribution are retained
  under [`assets/icons/`](assets/icons/); the deck does not reference those icons.

## Data provenance and verification

### Demo data

All demo values are fixed, precomputed arrays in `data.js`:

- `D.propagation.steps`: seven grammar-(a) stages from Appendix A.2/A.3.
- `D.trace`: the eight-row LALR(1) trace for `id = id` from Appendix A.4, with the
  reference tree shape.
- `D.merge`: grammar-(b) canonical states 4 and 7 and merged LALR state 4, plus the
  conflict cells and verdicts from §11.2/Appendix B.
- `D.cases` and `D.summary`: all 26 Appendix B cases and the mode totals.
- `D.gallery`: the four gallery captures and their original metadata.

The deck adds presentation text and line/highlight mappings in `deck.js`; it does not
recompute grammar, FIRST/FOLLOW, automata, tables, or parses at runtime. The
application remains the authoritative parser.

### Verification performed on this deck

Using headless Chromium (Playwright core, local Chromium shell) at **1600×900** and
**1366×768**:

- all 18 slides, with no active-slide overflow and no clipped code-block lines;
- all three fonts loaded from local files; no console errors and no non-file network
  requests;
- keyboard navigation, footer navigation, click-to-advance, overview, help, deep
  links, and overlay close behavior;
- propagation steps 0–6, Reset, final state 1/4/6 values;
- CLR/LALR toggle and rebuilt conflict table;
- parser trace Back/Next/Reset/Play/Pause, speed, row jumps, and action-specific
  pseudocode highlighting;
- Appendix B grammar filters and empty-input display;
- gallery tabs, image changes, and captions;
- reduced-motion styles and initial deep-link loading;
- a computed-style scan confirming no non-zero border radii, no box/text shadows,
  no filters, and no gradient backgrounds on visible slide or chrome elements.

The application’s recorded verification remains:

- `mvn -o -Dmaven.repo.local=.m2repository test`: **29 tests, 0 failures, 0 errors,
  0 skipped**. This was rerun locally while preparing the deck.
- **163** temporary Xvfb GUI checks (0 failures) in
  [`docs/TEST-REPORT.md`](../docs/TEST-REPORT.md): file/tab behavior, parse and tree
  controls, graph controls, themes, bundled fonts, I-state naming, math scaling, and
  progress.
- **78** expected Appendix B outcomes (26 cases × three modes) match the actual
  outcomes; reference state/conflict counts are reproduced.

## Maintenance notes

- To edit a slide, change its `<section>` in `index.html`; keep the `data-title`,
  `data-summary`, and `data-duration` attributes if the overview and timing total
  should remain correct.
- Demo line-highlighting maps are in `initPropDemo()` and `initTraceDemo()` in
  `deck.js`. If lines are added/removed from the pseudocode blocks, update those maps.
- The propagation captions, gallery labels/captions, and merge table rendering live in
  `deck.js`; the underlying numeric data remains in `data.js`.
- The overview is generated from all slides at boot. No slide list is duplicated in
  JavaScript.
- To replace screenshots, update the image file under `assets/screenshots/` and, if
  the filename changes, the corresponding `D.gallery` entry in `data.js`. The gallery
  labels and captions are local to `deck.js`.
- The workflow poster link is relative to `slides/`: `../docs/lalr-workflow.pdf`.
- The computed stage scale uses the viewport; the fixed stage size is 1600×900.

## Caveats

- The deck is a static presentation; its interactive data is precomputed, not a live
  parser. The application demonstration is the authoritative live component.
- At viewport heights of 820px or less, the overview omits short summaries (titles and
  timings remain) so that all 18 cards fit. The 1600×900 overview shows them.
- The gallery uses light-theme captures of the final application. Dark-theme captures
  are present in `docs/screenshots/` but are not included in the gallery.
- The closing slide is a questions slide; the live demonstration is cued by the title
  slide and the help overlay and is allocated to the slide-12 block.
- The deck is left uncommitted for the lead to review. Application source,
  documentation, screenshots in `docs/`, and the POM are not modified by this work.

The normative references are [`docs/SPEC.md`](../docs/SPEC.md) (§12.4 slide deck
requirements), [`docs/TEST-REPORT.md`](../docs/TEST-REPORT.md), and the developer
workflow poster at [`docs/lalr-workflow.pdf`](../docs/lalr-workflow.pdf).
