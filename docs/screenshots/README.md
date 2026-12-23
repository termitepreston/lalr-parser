# GUI screenshots

These PNGs are captures of the real Swing application (FlatLaf macOS light and dark
themes, bundled Inter/Geist Mono/STIX Two Math fonts, and FlatLaf-decorated window
frames), running under a virtual X11 display. They are not mock-ups. The sample menu,
analysis, parser, tree, theme switch, and LALR merge view were driven through the
actual application; the screenshots were taken from the running window.

| File | View |
|---|---|
| `01-startup.png` | Startup: one blank `Untitled` analysis, Grammar phase |
| `02-sample-a-grammar.png` | Sample A grammar after Analyze, with diagnostics and augmented grammar |
| `03-sample-a-first.png` | FIRST sets for sample A |
| `04-sample-a-lr0.png` | LR(0) automaton and state 4 detail |
| `05-sample-a-clr.png` | Canonical LR(1) item sets |
| `05b-sample-a-lalr-merge.png` | LALR(1) merged item sets with merged CLR constituent names |
| `06-sample-a-lookaheads.png` | Propagation and final lookahead tables |
| `07-sample-a-tables-lalr.png` | LALR(1) table for sample A |
| `08-sample-a-tables-slr-conflict.png` | SLR(1) conflict cell for sample A, with FOLLOW sets |
| `09-sample-a-parse-reduce.png` | Trace and current configuration at a reduce step |
| `09b-sample-a-parse-accept.png` | Trace at the accept step, with View parse tree enabled |
| `10-sample-a-parse-tree.png` | Graphical parse tree for `id = id` |
| `11-sample-a-compare.png` | Compare counts for sample A |
| `12-sample-b-tables-lalr-conflicts.png` | LALR(1) reduce/reduce conflict for sample B |
| `13-sample-b-parse-blocked.png` | Parse phase blocked for sample B's LALR(1) table |
| `14-sample-d-first.png` | FIRST sets for nullable epsilon grammar D |
| `15-dark-lalr-merge.png` | Dark theme: LALR(1) merge view and dark DFA canvas |
| `16-dark-parse-tree.png` | Dark theme: graphical parse tree |

The slide deck uses the Grammar, Item Sets, Tables, and Parse captures in its gallery
and the accepted parse-tree capture on the UI event/render-flow slide (copied into
`slides/assets/screenshots/`).
