# Group 9 — LALR(1) Parser slide deck

Interactive, offline, 16:9 presentation deck for the Group 9 LALR(1) Parser project.
It is a static local folder: **open `slides/index.html` directly in a modern browser**
(double-click it or use `file:///…/slides/index.html`). There is no build step, no
server, no framework, and no runtime network request.

The visual language is an academic paper / textbook style: warm paper, ink text,
thin rules, serif titles and body copy, and muted dusty-blue, sage, lavender and
peach fills for diagrams and figures. STIX Two Text and STIX Two Math are bundled
locally (see [Typography and fonts](#typography-and-fonts)).

The deck is planned for **15–20 minutes**. The built-in timing hints total
approximately **18:45**, including the 2:15 live-demo segment on slide 12;
individual questions follow afterwards.

## Quick start

1. Open [`index.html`](index.html) in Chrome, Edge, Firefox, or Safari.
2. Press <kbd>F</kbd> for fullscreen, <kbd>?</kbd> for the control overlay.
3. Use <kbd>→</kbd> / <kbd>Space</kbd> to step through reveals and slides.
4. For the real demonstration, switch to the built application at slide 12's cue
   (sample A → **Analyze** → parse `id = id` → **Simulate** → step to **accept** →
   **View parse tree**).

Everything in the deck is local. The demos replay fixed, verified arrays; the deck
does not contain a second parser implementation.

## Files

| Path | Purpose |
|---|---|
| `index.html` | All 15 slides, chrome, overlays, and an inline SVG icon sprite. |
| `styles.css` | Local CSS: 16:9 layout, academic-paper theme, STIX `@font-face` rules, transitions, reveal system, demo styling. |
| `deck.js` | Navigation, overview/help, keyboard/click handling, and the interactive demos. |
| `data.js` | Precomputed propagation, trace, merge, and Appendix B reference data. |
| `assets/fonts/` | Bundled STIX Two Text and STIX Two Math OTF files, plus `OFL.txt` and `NOTICE.md`. |
| `assets/icons/` | Vendored Lucide SVG icons (unused in the inline sprite are kept) plus `LICENSE` and `NOTICE.md`. |
| `assets/screenshots/` | Real PNG captures from the running application for the GUI walkthrough. |
| `README.md` | This guide. |

The full LALR(1) workflow poster is at
[`docs/lalr-workflow.pdf`](../docs/lalr-workflow.pdf); the help overlay links to it.

## Keyboard controls

| Keys | Action |
|---|---|
| <kbd>→</kbd>, <kbd>↓</kbd>, <kbd>Space</kbd>, <kbd>PgDn</kbd> | Next in-slide reveal; after the last reveal, next slide |
| <kbd>←</kbd>, <kbd>↑</kbd>, <kbd>PgUp</kbd> | Previous reveal, or previous slide (shown fully revealed) |
| <kbd>Home</kbd> / <kbd>End</kbd> | First slide / last slide |
| <kbd>F</kbd> | Enter or leave fullscreen |
| <kbd>O</kbd> | Open/close the deck overview (click a card to jump) |
| <kbd>?</kbd> or <kbd>H</kbd> | Open/close the controls overlay |
| <kbd>Esc</kbd> | Close an overlay, or leave fullscreen |

Click navigation:

- Click the **Back** / **Next** footer buttons, or a progress dot in the footer.
- Click a slide background (outside a demo or control) to advance a reveal or slide.
- Clicking a focused button with <kbd>Space</kbd>/<kbd>Enter</kbd> activates that
  button rather than the slide navigation.
- The top-left brand returns to the title slide.
- Deep links work while presenting: `#slide-5` or `#slide-2/step-2`.

## Presentation plan

| # | Slide | Approx. | Presenter cue |
|---:|---|---:|---|
| 1 | Title | 0:30 | Group 9. Point at the live-demo cue: the real app takes over at slide 12's cue. |
| 2 | The idea: LALR(1)'s position | 1:15 | SLR / LALR / CLR: same LR parser, different lookahead precision. |
| 3 | Grammar (a) and its LR(0) automaton | 1:00 | 10 LR(0) states, 14 canonical states; state 4 holds the future conflict. |
| 4 | The propagation algorithm | 1:15 | Seed `$`, probe with `#`, classify spontaneous vs propagated edges, iterate. |
| 5 | Interactive propagation example | 2:00 | Click **Next / Back / Reset** and step 0–6; end on states 1, 4, and 6. |
| 6 | One `=` cell, two answers | 1:00 | SLR's `FOLLOW(R)` produces `s8, r5`; LALR's propagated set removes it. |
| 7 | Grammar (b): same core, different contexts | 1:00 | The two `c` contexts push `d`/`e` in opposite patterns. |
| 8 | Interactive CLR-vs-LALR merge | 2:00 | Toggle **CLR(1)** and **LALR(1)**; watch 14 → 13 states and 0 → 2 conflicts. |
| 9 | Yacc and Bison | 1:00 | LALR(1) is Bison's default; conflicts are reported and resolved differently there. |
| 10 | Application design | 1:15 | Headless Java core, Swing/FlatLaf workbench, eight phases. |
| 11 | GUI walkthrough | 1:00 | Click the four phase tabs to switch the real captures. |
| 12 | Live demo + parser trace | 2:15 | Give the live-demo cue first; use the precomputed trace as the fallback. |
| 13 | Results: counts and 26 cases | 2:00 | Point out blocked ≠ rejected; filter the Appendix B cases by grammar. |
| 14 | Limitations | 0:45 | Scope decisions, not bugs. |
| 15 | Conclusion and Q&A | 0:30 | Three takeaways, then questions/live walkthrough. |

The overview (`O`) displays the same titles and timings and calculates the total.

## Interactive demos

All three required demos use **precomputed data** from `data.js` and are covered by
the reference values in `docs/SPEC.md`:

- **Slide 5 — propagation example (grammar a).** Use **Back / Next / Reset** or the
  seven step dots. Future steps are dimmed rather than removed, so the layout does
  not jump. The final state shows state 1's `{=, $}`, state 4's `{$}`, and state 6's
  `{=, $}`. Source: Appendix A.2 and A.3.
- **Slide 8 — CLR vs LALR merge (grammar b).** Toggle **CLR(1)** / **LALR(1)**. In CLR
  mode, states 4 and 7 each have one reduction per cell. In LALR mode they merge into
  state 4, both lookahead sets become `{d, e}`, and cells `d` and `e` hold `r5, r6`.
  Source: §11.2 and Appendix B; the CLR 4/7 split was verified against the canonical
  automaton in the application core.
- **Slide 12 — parser trace (grammar a, `id = id`).** **Play/Pause**, **Next**,
  **Back**, **Reset**, change speed, or click a trace row. Step 0 is the initial
  configuration; reaching step 7 (`accept`) reveals the parse tree. The table and
  tree are exactly Appendix A.4.

Additional click interactions: the screenshot gallery tabs on slide 11, the grammar
filters on slide 13, the reveal sequence on slides 2, 4, 6, and 7, and the overview.
Motion respects `prefers-reduced-motion`.

## GUI screenshots

The gallery on slide 11 uses four real captures of the running application, copied
from `docs/screenshots/`:

| File in `assets/screenshots/` | Source in `docs/screenshots/` | Phase shown |
|---|---|---|
| `lalr-ui-grammar.png` | `02-sample-a-grammar.png` | Grammar: sample (a), diagnostics, augmented grammar |
| `lalr-ui-itemsets.png` | `05b-sample-a-lalr-merge.png` | Item Sets: LALR(1) merge view with I1,9 and canonical constituents |
| `lalr-ui-tables.png` | `12-sample-b-tables-lalr-conflicts.png` | Tables: grammar (b) LALR(1) with the two conflicts |
| `lalr-ui-parse.png` | `09-sample-a-parse-reduce.png` | Parse: trace for `id = id` at a reduce step |

All four are 1360×900 captures. Slide 11's header describes them as captures from the
running application, and the "Grammar" tab is the default gallery view. The
filenames are stable so the lead can replace them later without changing the
gallery markup.

If you capture updated screenshots later:

1. Replace the matching PNG in `assets/screenshots/` (keeping the same filename is
   easiest), or add a new filename and update the corresponding `<img>` `src` and
   `alt` in `index.html`.
2. Update the `file` label for that entry in `D.gallery` in `data.js` if the filename
   changes.
3. Keep a roughly 3:2 aspect ratio if possible; the gallery frame uses
   `object-fit: contain`, so other ratios are displayed without cropping but with
   extra margin.

Other captures in `docs/screenshots/` (startup, FIRST, LR(0)/CLR(1) item sets,
light/dark themes, other
tables, accepted parse, parse tree, compare, and the blocked grammar (b) parse) are
available if you want to add more images to the deck later.

## Typography and fonts

### Academic-paper theme

The deck deliberately avoids dark/neon styling:

- warm paper background (`#f4efe4`), ink text (`#24211c`), and thin paper rules;
- restrained pastel fills for figures, cards, charts, and demo states: dusty blue,
  sage, lavender, peach, rose, and butter;
- flat surfaces with no decorative gradients, gradients-as-text, glows, or
  backdrop blurs;
- serif titles, body copy, labels, and tables; math typeset in STIX Two Math;
- slide transitions and stepwise reveals remain, while purely decorative pulses
  and floating motions are removed.

The theme is defined in the final “ACADEMIC PAPER THEME” block of `styles.css`,
layered after the layout and interaction rules. The existing measurement/ordering
of the 15 slides is retained.

### Bundled STIX fonts

The following official STIX Two files are copied unmodified from the local STIX
Two static OTF distribution into [`assets/fonts/`](assets/fonts/):

- `STIXTwoText-Regular.otf`, `STIXTwoText-Italic.otf`
- `STIXTwoText-SemiBold.otf`, `STIXTwoText-SemiBoldItalic.otf`
- `STIXTwoText-Bold.otf`, `STIXTwoText-BoldItalic.otf`
- `STIXTwoMath-Regular.otf`

They are declared with local `@font-face` rules at the top of `styles.css`, so the
deck works from `file://` with **no font CDN or runtime network request**. STIX Two
Text is the primary face for titles, body copy, labels, tables, and UI chrome;
STIX Two Math is used for grammar items, lookahead sets, formulas, traces, and
other mathematical notation. Nonterminals are set in italic STIX Two Text.
Displayed code listings and the parse-tree outline use a local system monospace
stack for alignment; that stack is not bundled and does not require a network.

STIX Two was created by the STIX Fonts Project Authors (https://github.com/stipub/stixfonts);
STIX Fonts™ is a trademark of The Institute of Electrical and Electronics
Engineers, Inc. The fonts are licensed under the **SIL Open Font License,
Version 1.1**. The full license and attribution are in
[`assets/fonts/OFL.txt`](assets/fonts/OFL.txt) and
[`assets/fonts/NOTICE.md`](assets/fonts/NOTICE.md).

### Icons

- Icons are **Lucide 1.94.0**, downloaded at authoring time from
  `lucide-static@1.94.0/icons/`. They are vendored in `assets/icons/`; the license is
  in [`assets/icons/LICENSE`](assets/icons/LICENSE) and the attribution/version note
  is in [`assets/icons/NOTICE.md`](assets/icons/NOTICE.md). Lucide is ISC-licensed,
  with the Feather-derived icons covered by the MIT notice in the same license file.
- The icons used at runtime are inline SVG `<symbol>` copies embedded in
  `index.html`; there are no icon CDN links or network requests.
- Grammar rules and items are rendered as local HTML/CSS and inline SVG text; there
  is no MathJax or other math library.

## Data provenance and maintenance

- **§11.2 counts and conflict cells:** slides 2, 3, 6, 8, and 13.
- **Appendix A.2/A.3 lookaheads and propagation:** slide 5.
- **Appendix A.4 trace and tree:** slide 12.
- **Appendix B outcomes (26 cases):** slides 13 (all cases via grammar filters) and
  the aggregated outcome bars.
- **Samples:** `samples/a.bnf`, `samples/b.bnf`, `samples/cases.tsv`.
- **GUI captures:** copied from `docs/screenshots/` into `assets/screenshots/` (slide 11).
- Slide 9 cites the GNU Bison Manual, §5.8.1 “LR Table Construction”, and Aho et al.,
  *Compilers: Principles, Techniques, and Tools*, §4.7.

The results slide reflects the **verified reference matrix** in `docs/SPEC.md`. If the
final `docs/TEST-REPORT.md` records a different actual outcome, update `data.js`
(`D.cases`, `D.summary`) and the static count table on slide 13 together. Keep all
three modes' values consistent.

To edit slides:

1. Change the slide markup in `index.html`. Each `<section class="slide">` needs a
   unique id and may carry `data-title`, `data-summary`, and `data-duration`.
2. Add `data-reveal="0"`, `"1"`, … to elements that should appear in steps. The
   slide's maximum reveal value is discovered automatically. If you add a step,
   update the overview timing only if the duration changes.
3. Re-run the deck and check the overview (`O`): it reads titles, summaries, and
   durations from the sections.
4. Keep the fixed 1600×900 canvas in mind. The deck scales uniformly to the window;
   the 16:9 stage is letterboxed on other aspect ratios. If you enlarge copy, check
   it at 1600×900 and in fullscreen so panels do not overflow.

## Browser and verification notes

- Runs offline from `file://`; uses only `index.html`, `styles.css`, `data.js`,
  `deck.js`, the local icon files, and the local screenshot files. There are no
  requests to external origins.
- Tested in a modern Chromium engine at 1600×900 and 1366×768: all 15 slides,
  local STIX font loading, keyboard navigation, propagation steps, the CLR/LALR
  toggle, trace playback and accept/tree reveal, results filters, the screenshot
  gallery, overview/help overlays, and deep links. No console errors and no
  non-file requests were observed. The markup is standard and should work in
  current Firefox and Safari as well; the stage scale is computed from
  `window.innerWidth`/`innerHeight`.
- The deck's interactive features need JavaScript (the `<noscript>` note says so).
- This deck was authored for review; it is intentionally left uncommitted for the
  lead to review and commit.
