// LALR(1) Parser workbench — infinite-canvas workflow diagram
// -----------------------------------------------------------------------------
// Regenerate from the repository root:
//   typst compile --font-path slides/assets/fonts docs/lalr-workflow.typ docs/lalr-workflow.pdf
//   pdftoppm -f 1 -singlefile -r 144 -png docs/lalr-workflow.pdf docs/lalr-workflow-preview
//
// Reproducible offline build (Fletcher, CeTZ, and oxifmt are vendored here):
//   typst compile --font-path slides/assets/fonts --package-path docs/lalr-workflow-vendor docs/lalr-workflow.typ docs/lalr-workflow.pdf
//
// Requirements: Typst 0.15.1; Fletcher 0.6.0 (@preview/fletcher:0.6.0),
// which pulls in CeTZ 0.5.3 and oxifmt 1.0.0; STIX Two Text + STIX Two Math
// bundled in slides/assets/fonts/ (or installed locally).
// One custom 3840 x 2740 pt page. All marks and text are vector.
// -----------------------------------------------------------------------------

#import "@preview/fletcher:0.6.0" as fletcher: diagram, node, edge

// -----------------------------------------------------------------------------
// Page and palette
// -----------------------------------------------------------------------------

#set document(title: "LALR(1) Parser workbench — from grammar to parse tree", author: "Group 9")
#set page(width: 3840pt, height: 2740pt, margin: 0pt, fill: rgb("#F7F2E7"))
#set text(font: ("STIX Two Text", "STIX Two Math"), size: 22pt, fill: rgb("#29261F"), lang: "en")
#show math.equation: set text(font: ("STIX Two Math", "STIX Two Text"), top-edge: "bounds", bottom-edge: "bounds")
#show raw: set text(font: "STIX Two Text", size: 0.92em)
#set par(leading: 0.52em, justify: false)

#let ink = rgb("#29261F")
#let ink-soft = rgb("#5C564A")
#let ink-faint = rgb("#8B8374")
#let line-ink = rgb("#3A342A")
#let paper = rgb("#F7F2E7")
#let paper-2 = rgb("#FCF9F2")
#let white = rgb("#FFFDF7")

// Muted ML-paper palette
#let peach = rgb("#EBC4AE")
#let sage = rgb("#B9CCB7")
#let dusty-blue = rgb("#B4C9DD")
#let lavender = rgb("#CCBFE1")
#let butter = rgb("#EAD79E")
#let rose = rgb("#DFA9A4")

#let at(x, y, body) = place(top + left, dx: x, dy: y, body)

#let kicker(s, size: 14pt, color: ink-soft) = text(
  size: size,
  weight: "semibold",
  fill: color,
  tracking: 0.055em,
  s,
)

#let card(
  width: 100%,
  height: auto,
  fill: paper-2,
  stroke: 0.9pt + line-ink,
  radius: 16pt,
  pad: 24pt,
  body,
) = block(
  width: width,
  height: height,
  fill: fill,
  stroke: stroke,
  radius: radius,
  inset: pad,
  clip: false,
  body,
)

// -----------------------------------------------------------------------------
// Faint dot grid: the "infinite canvas" background
// -----------------------------------------------------------------------------

#for i in range(24) {
  for j in range(17) {
    place(
      top + left,
      dx: 80pt + i * 160pt,
      dy: 80pt + j * 160pt,
      circle(radius: 1.05pt, fill: ink.transparentize(93%)),
    )
  }
}

// -----------------------------------------------------------------------------
// Title block
// -----------------------------------------------------------------------------

#at(120pt, 78pt, block(width: 2230pt, {
  kicker("GROUP 9 · COMPILER DESIGN · ISSUE #6", size: 15pt)
  v(2pt)
  text(size: 84pt, weight: "semibold")[From grammar to parse tree]
  v(6pt)
  text(
    size: 25pt,
    fill: ink-soft,
  )[How the workbench turns a grammar into LALR(1) lookaheads, parsing tables, a complete parse trace, and a parse tree — with canonical LR(1) along for comparison.]
}))

#at(2420pt, 80pt, card(
  width: 1310pt,
  height: 198pt,
  fill: lavender.lighten(63%),
  stroke: 1.15pt + ink,
  pad: 25pt,
  {
    kicker("THE ONE IDEA TO REMEMBER", size: 15pt)
    v(3pt)
    text(size: 23pt)[LALR(1) lookaheads are *propagated* over the LR(0) automaton using the dummy symbol \#. Canonical CLR(1) states run in parallel for comparison and testing; they never build the LALR(1) table.]
    v(6pt)
    text(size: 17pt, fill: ink-soft)[8 workbench phases · 3 parsing tables · 1 fixed-point propagation]
  },
))

// -----------------------------------------------------------------------------
// 1. Workbench pipeline
// -----------------------------------------------------------------------------

#let phase-node(num, title, desc, tag, fill-color) = {
  text(size: 14pt, weight: "semibold", fill: ink-soft)[PHASE #num]
  v(1pt)
  text(size: 27pt, weight: "semibold")[#title]
  v(1pt)
  text(size: 18.5pt)[#desc]
  v(3pt)
  text(size: 13.5pt, weight: "semibold", fill: ink-soft)[#tag]
}

#let note-card(label, body, fill-color) = block(
  width: 100%,
  height: 126pt,
  fill: fill-color,
  stroke: 0.75pt + line-ink,
  radius: 11pt,
  inset: 14pt,
  {
    text(size: 14pt, weight: "semibold", fill: ink-soft, tracking: 0.04em)[#label]
    v(3pt)
    text(size: 18pt)[#body]
  },
)

#at(110pt, 305pt, card(
  width: 3620pt,
  height: 480pt,
  fill: paper-2,
  stroke: 1pt + ink,
  radius: 20pt,
  pad: 30pt,
  {
    block(width: 100%, {
      kicker("01 · THE WORKBENCH PIPELINE", size: 15pt)
      v(1pt)
      text(size: 34pt, weight: "semibold")[Eight phases, two triggers]
      v(1pt)
      text(size: 20pt, fill: ink-soft)[Analyze computes the grammar analysis. Simulate runs the selected table. Compare is precomputed by Analyze, even though it appears last in the phase strip.]
    })
    v(8pt)
    align(center, diagram(
      spacing: 20pt,
      node-stroke: 1.15pt + ink,
      node-fill: none,
      node((0, 0), width: 405pt, height: 160pt, fill: peach, inset: 14pt, corner-radius: 7pt, phase-node("1", "Grammar", "grammar text", "INPUT · ANALYZE", peach)),
      edge("-|>", stroke: 1.3pt + ink),
      node((1, 0), width: 405pt, height: 160pt, fill: sage, inset: 14pt, corner-radius: 7pt, phase-node("2", "FIRST", "nullable · FIRST · FOLLOW", "SETS", sage)),
      edge("-|>", stroke: 1.3pt + ink),
      node((2, 0), width: 405pt, height: 160pt, fill: dusty-blue, inset: 14pt, corner-radius: 7pt, phase-node("3", "Item Sets", "LR(0) · CLR(1) automata", "VIEW: LR(0) / CLR(1)", dusty-blue)),
      edge("-|>", stroke: 1.3pt + ink),
      node((3, 0), width: 405pt, height: 160pt, fill: lavender, inset: 14pt, corner-radius: 7pt, phase-node("4", "Lookaheads", "#-propagation · final sets", "PRODUCTION LALR PATH", lavender)),
      edge("-|>", stroke: 1.3pt + ink),
      node((4, 0), width: 405pt, height: 160pt, fill: butter, inset: 14pt, corner-radius: 7pt, phase-node("5", "Tables", "SLR · LALR · CLR + conflicts", "MODE SELECTOR", butter)),
      edge("-|>", stroke: 1.3pt + ink),
      node((5, 0), width: 405pt, height: 160pt, fill: dusty-blue, inset: 14pt, corner-radius: 7pt, phase-node("6", "Parse", "tokens · mode · Simulate", "INPUT · LALR(1) DEFAULT", dusty-blue)),
      edge("-|>", stroke: 1.3pt + ink),
      node((6, 0), width: 405pt, height: 160pt, fill: sage, inset: 14pt, corner-radius: 7pt, phase-node("7", "Parse Tree", "root = original start", "ONLY AFTER ACCEPT", sage)),
      edge("-|>", stroke: 1.3pt + ink),
      node((7, 0), width: 405pt, height: 160pt, fill: butter, inset: 14pt, corner-radius: 7pt, phase-node("8", "Compare", "states & conflict cells", "PRECOMPUTED BY ANALYZE", butter)),
    ))
    v(16pt)
    grid(
      columns: (1fr, 1fr, 1fr),
      column-gutter: 18pt,
      note-card(
        "ANALYZE · GRAMMAR PHASE",
        [Validates the grammar; computes FIRST/FOLLOW, LR(0), CLR(1), LALR lookaheads, all three tables, and Compare. Hard errors leave every result empty and disable Parse.],
        sage.lighten(72%),
      ),
      note-card(
        "SIMULATE · PARSE PHASE",
        [Tokenizes the input, appends \$, runs the chosen table (LALR(1) default), records the full trace, and builds the parse tree only on accept. A conflicted table is blocked.],
        dusty-blue.lighten(72%),
      ),
      note-card(
        "INPUTS & SETTINGS",
        [Grammar buffer + Analyze at Grammar. Input tokens + parser mode + Simulate at Parse. Table mode at Tables; LR(0)/CLR(1) view at Item Sets; Show closure at Lookaheads. The Samples menu loads a grammar and a test input without running Analyze or Simulate.],
        butter.lighten(76%),
      ),
    )
  },
))

// -----------------------------------------------------------------------------
// 2. The LALR analysis
// -----------------------------------------------------------------------------

#let bullet(body, size: 16.5pt) = grid(
  columns: (0.9em, 1fr),
  column-gutter: 0.35em,
  text(size: size, fill: ink-soft)[•],
  text(size: size)[#body],
)

#let node-corner = 7pt

#at(110pt, 810pt, card(
  width: 3620pt,
  height: 1070pt,
  fill: paper-2,
  stroke: 1pt + ink,
  radius: 20pt,
  pad: 30pt,
  {
    block(width: 100%, {
      kicker("02 · HOW LALR(1) LOOKAHEADS ARE COMPUTED", size: 15pt)
      v(1pt)
      text(size: 32pt, weight: "semibold")[The LALR(1) lookahead machine]
      v(1pt)
      text(size: 20pt, fill: ink-soft)[Grammar reader → sets → LR(0) automaton → \#-propagation. Canonical CLR(1) is a parallel validation branch, not the LALR builder.]
    })
    v(8pt)
    block(width: 100%, height: 840pt, {
      // A — grammar front end
      place(top + left, dx: 0pt, dy: 0pt, card(
        width: 660pt,
        height: 840pt,
        fill: peach.lighten(66%),
        stroke: 0.9pt + line-ink,
        pad: 24pt,
        {
          kicker("FRONT END · WORKBENCH: GRAMMAR")
          v(1pt)
          text(size: 28pt, weight: "semibold")[Grammar reader]
          v(8pt)
          align(center, diagram(
            spacing: 17pt,
            node-stroke: 1pt + line-ink,
            node-fill: none,
            node((0, 0), width: 556pt, height: 108pt, fill: white, inset: 11pt, corner-radius: node-corner, {
              text(size: 20pt, weight: "semibold")[Grammar source]
              v(2pt)
              text(size: 16.5pt)[line-oriented BNF · LHS → alternatives · quoted terminals · \# comments · ε markers]
            }),
            edge("-|>", stroke: 1.15pt + ink),
            node((0, 1), width: 556pt, height: 168pt, fill: white, inset: 11pt, corner-radius: node-corner, {
              text(size: 20pt, weight: "semibold")[Hand-written recursive-descent reader]
              v(2pt)
              text(size: 16.5pt)[syntax: line scan → line:column errors]
              v(1pt)
              text(size: 16.5pt)[semantic checks: undefined nonterminal, duplicate production, name collision, reserved \$ / \#, empty or mixed ε]
              v(1pt)
              text(size: 16.5pt)[warnings: unreachable, non-productive — shown, never blocking]
            }),
            edge("-|>", stroke: 1.15pt + ink),
            node((0, 2), width: 556pt, height: 124pt, fill: white, inset: 11pt, corner-radius: node-corner, {
              text(size: 20pt, weight: "semibold")[Augmented grammar]
              v(2pt)
              text(size: 16.5pt)[production 0: $S' -> S$; fresh $S'$ if the name is taken]
              v(1pt)
              text(size: 16.5pt)[original start = first production's LHS; source productions numbered 1..n]
            }),
          ))
          v(10pt)
          bullet([Hard errors stop analysis: no automata, tables, trace, or tree; Parse stays disabled.])
          v(3pt)
          bullet([The reader parses the grammar-definition language only; the input token stream is tokenized separately.])
          v(3pt)
          bullet([Warnings are diagnostics, not failures; the Grammar phase shows both errors and warnings.])
          v(3pt)
          bullet([After Analyze, the Grammar phase also shows the numbered augmented grammar.])
        },
      ))

      // B — sets and worked example
      place(top + left, dx: 690pt, dy: 0pt, card(
        width: 600pt,
        height: 840pt,
        fill: sage.lighten(69%),
        stroke: 0.9pt + line-ink,
        pad: 24pt,
        {
          kicker("SETS · WORKBENCH: FIRST")
          v(1pt)
          text(size: 28pt, weight: "semibold")[Nullable, FIRST, FOLLOW]
          v(10pt)
          block(width: 100%, {
            text(size: 15pt, weight: "semibold", fill: ink-soft)[NULLABLE]
            v(2pt)
            text(size: 18pt)[least fixed point: a nonterminal is nullable when some production has an all-nullable RHS, or RHS ε.]
          })
          v(9pt)
          block(width: 100%, {
            text(size: 15pt, weight: "semibold", fill: ink-soft)[FIRST(A)]
            v(2pt)
            text(size: 18pt)[scan each production RHS left to right, adding terminals through the first non-nullable symbol; add ε iff the whole RHS is nullable.]
          })
          v(9pt)
          block(width: 100%, {
            text(size: 15pt, weight: "semibold", fill: ink-soft)[FOLLOW(A)]
            v(2pt)
            text(size: 18pt)[seed \$ in FOLLOW(S); for $A -> alpha B beta$, add every terminal in FIRST(β) except ε to FOLLOW(B); if β is nullable, also add FOLLOW(A) to FOLLOW(B).]
          })
          v(6pt)
          text(size: 15.5pt, fill: ink-soft)[ε is never a lookahead. FOLLOW exists for the SLR(1) comparison; LR(1) closure uses FIRST.]
          v(12pt)
          block(
            width: 100%,
            fill: butter.lighten(62%),
            stroke: 0.75pt + line-ink,
            radius: 12pt,
            inset: 13pt,
            {
              kicker("A FIRST/FOLLOW CHECK · GRAMMAR (A)", size: 13.5pt)
              v(3pt)
              table(
                columns: (86pt, 76pt, 1fr, 1fr),
                inset: (x: 3pt, y: 4pt),
                stroke: none,
                align: left + horizon,
                table.header(
                  text(size: 13pt, weight: "semibold")[nonterminal],
                  text(size: 13pt, weight: "semibold")[nullable],
                  text(size: 13pt, weight: "semibold")[FIRST],
                  text(size: 13pt, weight: "semibold")[FOLLOW],
                ),
                table.hline(stroke: 0.6pt + line-ink),
                text(size: 16pt)[S], text(size: 16pt)[no], text(size: 16pt)[{\*, id}], text(size: 16pt)[{\$}],
                text(size: 16pt)[L], text(size: 16pt)[no], text(size: 16pt)[{\*, id}], text(size: 16pt)[{=, \$}],
                text(size: 16pt)[R], text(size: 16pt)[no], text(size: 16pt)[{\*, id}], text(size: 16pt)[{=, \$}],
              )
              v(4pt)
              text(size: 14pt, fill: ink-soft)[$S'$ has the same FIRST as $S$; FOLLOW is reported for original nonterminals. FIRST feeds LR(1) closure; FOLLOW feeds SLR(1) reduce lookaheads. The worked LALR example is in the next card.]
            },
          )
          v(10pt)
          block(
            width: 100%,
            fill: sage.lighten(32%),
            stroke: 0.7pt + line-ink,
            radius: 10pt,
            inset: 11pt,
            {
              text(size: 15.5pt)[*Roles:* FIRST feeds LR(1) closure; FOLLOW feeds SLR(1) reduce lookaheads; LALR(1) reduces use the propagated kernel lookaheads.]
            },
          )
        },
      ))

      // C — automata: LR(0) and parallel CLR(1)
      place(top + left, dx: 1320pt, dy: 0pt, card(
        width: 790pt,
        height: 840pt,
        fill: dusty-blue.lighten(74%),
        stroke: 0.9pt + line-ink,
        pad: 24pt,
        {
          kicker("AUTOMATA · WORKBENCH: ITEM SETS")
          v(1pt)
          text(size: 28pt, weight: "semibold")[LR(0) and CLR(1) automata]
          v(8pt)
          text(size: 20pt, weight: "semibold", fill: ink-soft)[LR(0) — the states used by LALR(1)]
          v(4pt)
          align(center, diagram(
            spacing: 15pt,
            node-stroke: 1pt + line-ink,
            node-fill: none,
            node((0, 0), width: 214pt, height: 142pt, fill: white, inset: 10pt, corner-radius: node-corner, {
              text(size: 19pt, weight: "semibold")[closure(I)]
              v(2pt)
              text(size: 15.5pt)[if $[A -> alpha "•" B beta] in I$, add $[B -> "•" gamma]$ for each $B -> gamma$; repeat]
            }),
            edge("-|>", stroke: 1.1pt + ink),
            node((1, 0), width: 214pt, height: 142pt, fill: white, inset: 10pt, corner-radius: node-corner, {
              text(size: 19pt, weight: "semibold")[GOTO(I, X)]
              v(2pt)
              text(size: 15.5pt)[close the items with the dot advanced across $X$; each target is a new state $J$]
            }),
            edge("-|>", stroke: 1.1pt + ink),
            node((2, 0), width: 214pt, height: 142pt, fill: white, inset: 10pt, corner-radius: node-corner, {
              text(size: 19pt, weight: "semibold")[new state J]
              v(2pt)
              text(size: 15.5pt)[kernel = items advanced by the GOTO; closure fills the rest; numbered in BFS order]
            }),
          ))
          v(6pt)
          bullet([State 0 kernel: $[S' -> "•" S]$. Every other kernel is exactly the set of items advanced into its state by GOTO.] , size: 15.5pt)
          v(2pt)
          bullet([SLR(1) and LALR(1) share these LR(0) states; LALR never rebuilds or merges them.], size: 15.5pt)
          v(2pt)
          bullet([Item Sets shows kernels; Show closure reveals the full item set; the CLR(1) view shows full LR(1) item sets.], size: 15.5pt)
          v(10pt)
          block(
            width: 100%,
            fill: dusty-blue.lighten(47%),
            stroke: (paint: line-ink, thickness: 1pt, dash: "dashed"),
            radius: 12pt,
            inset: 14pt,
            {
              kicker("PARALLEL COMPARISON BRANCH · CLR(1) VIEW", size: 13.5pt)
              v(1pt)
              text(size: 22pt, weight: "semibold")[Canonical CLR(1) — not the LALR builder]
              v(3pt)
              text(size: 16.5pt)[Initial item $[S' -> "•" S]$ with lookahead \$; closure adds $[B -> "•" gamma, b]$ for every $b in "FIRST"(beta a)$. Separate BFS; canonical states may split LR(0) states. It supplies the CLR(1) table and Compare.]
              v(5pt)
              text(size: 13.5pt, weight: "semibold", fill: ink-soft)[MERGE MAP · same LR(0) core (kernel + closure) · test invariant]
              v(2pt)
              diagram(
                spacing: 10pt,
                node-stroke: 0.8pt + line-ink,
                node-fill: none,
                node((0, 0), width: 145pt, height: 58pt, fill: white, inset: 7pt, corner-radius: 5pt, text(size: 14pt)[CLR states]),
                edge("-->", stroke: 0.9pt + ink),
                node((1, 0), width: 193pt, height: 58pt, fill: white, inset: 7pt, corner-radius: 5pt, text(size: 14pt)[group by LR(0) core]),
                edge("-->", stroke: 0.9pt + ink),
                node((2, 0), width: 155pt, height: 58pt, fill: white, inset: 7pt, corner-radius: 5pt, text(size: 14pt)[union lookaheads]),
                edge("-->", stroke: 0.9pt + ink),
                node((3, 0), width: 190pt, height: 58pt, fill: lavender.lighten(50%), inset: 7pt, corner-radius: 5pt, text(size: 14pt)[= propagation-final sets]),
              )
              v(4pt)
              text(size: 15pt, weight: "semibold")[CLR lookaheads are a test oracle, never the source of LALR lookaheads.]
            },
          )
        },
      ))

      // D — LALR propagation
      place(top + left, dx: 2140pt, dy: 0pt, card(
        width: 1420pt,
        height: 840pt,
        fill: lavender.lighten(62%),
        stroke: 1.3pt + ink,
        pad: 24pt,
        {
          kicker("LALR(1) LOOKAHEADS · WORKBENCH: LOOKAHEADS")
          v(1pt)
          text(size: 28pt, weight: "semibold")[Propagate, don't merge]
          v(8pt)
          align(center, diagram(
            spacing: 12pt,
            node-stroke: 1pt + line-ink,
            node-fill: none,
            node((0, 0), width: 258pt, height: 170pt, fill: white, inset: 10pt, corner-radius: node-corner, {
              text(size: 21pt, weight: "semibold")[Seed]
              v(2pt)
              text(size: 16pt)[give the state-0 kernel $[S' -> "•" S]$ the lookahead \$; every other set starts empty]
            }),
            edge("-|>", stroke: 1.1pt + ink),
            node((1, 0), width: 258pt, height: 170pt, fill: white, inset: 10pt, corner-radius: node-corner, {
              text(size: 21pt, weight: "semibold")[Probe]
              v(2pt)
              text(size: 16pt)[for every LR(0) kernel item $K$, compute the canonical LR(1) closure of $K$ with dummy lookahead \#]
            }),
            edge("-|>", stroke: 1.1pt + ink),
            node((2, 0), width: 258pt, height: 170pt, fill: white, inset: 10pt, corner-radius: node-corner, {
              text(size: 21pt, weight: "semibold")[Classify]
              v(2pt)
              text(size: 16pt)[advance $[B -> gamma "•" X delta, c]$ to $"GOTO"(I, X)$: if c ≠ \#, spontaneous; if c = \#, a propagation edge]
            }),
            edge("-|>", stroke: 1.1pt + ink),
            node((3, 0), width: 258pt, height: 170pt, fill: white, inset: 10pt, corner-radius: node-corner, {
              text(size: 21pt, weight: "semibold")[Fixed point]
              v(2pt)
              text(size: 16pt)[copy each source final set into every propagation target; repeat until no final set changes]
            }),
            edge("-|>", stroke: 1.1pt + ink),
            node((4, 0), width: 258pt, height: 170pt, fill: lavender, inset: 10pt, corner-radius: node-corner, {
              text(size: 21pt, weight: "semibold")[Final sets]
              v(2pt)
              text(size: 16pt)[kernel lookahead sets: terminals and \$ only; \# is never final]
            }),
          ))
          v(8pt)
          grid(
            columns: (1fr, 1fr),
            column-gutter: 16pt,
            block(width: 100%, height: 138pt, fill: white, stroke: 0.65pt + line-ink, radius: 10pt, inset: 11pt, {
              kicker("THE EDGE TEST", size: 13.5pt)
              v(2pt)
              text(size: 14.5pt)[For state $I$, kernel $K$, and each item $[B -> gamma "•" X delta, c]$ in the LR(1) closure of $(K, \#)$: let $J = "GOTO"(I, X)$, $K' = [B -> gamma X "•" delta]$. If c ≠ \#, add c spontaneously to $K'$. If c = \#, record the edge $K -> K'$. Aggregate duplicate edges and lookaheads.]
            }),
            block(width: 100%, height: 138pt, fill: white, stroke: 0.65pt + line-ink, radius: 10pt, inset: 11pt, {
              kicker("BUILD THE LALR(1) TABLE", size: 13.5pt)
              v(2pt)
              text(size: 14.5pt)[For each LR(0) state, seed its kernel items with the propagation-final sets and close under LR(1). Completed closure items supply reduce actions. Shifts and GOTO are the LR(0) transitions; $[S' -> S "•"]$ on \$ is ACCEPT. Production 0 never reduces; \# never enters a table.]
            }),
          )
          v(8pt)
          block(
            width: 100%,
            fill: butter.lighten(61%),
            stroke: 0.75pt + line-ink,
            radius: 12pt,
            inset: 13pt,
            {
              kicker("WORKED LALR EXAMPLE · GRAMMAR (A)", size: 13.5pt)
              v(3pt)
              text(size: 14pt)[productions: (0) $S' -> S$ · (1) $S -> L = R$ · (2) $S -> R$ · (3) $L -> "*" R$ · (4) $L -> "id"$ · (5) $R -> L$]
              v(5pt)
              grid(
                columns: (1.1fr, 1fr),
                column-gutter: 16pt,
                {
                  table(
                    columns: (46pt, 1fr, 118pt),
                    inset: (x: 3pt, y: 5pt),
                    stroke: none,
                    align: left + horizon,
                    table.header(
                      text(size: 13pt, weight: "semibold")[state],
                      text(size: 13pt, weight: "semibold")[kernel item],
                      text(size: 13pt, weight: "semibold")[final],
                    ),
                    table.hline(stroke: 0.6pt + line-ink),
                    [0], [$[S' -> "•" S]$], [{\$}],
                    [1], [$[L -> "*" "•" R]$], [{=, \$}],
                    [4], [$[S -> L "•" = R]$], [{\$}],
                    [4], [$[R -> L "•"]$], [{\$}],
                  )
                },
                {
                  text(size: 14pt)[*State 0* is seeded with \$. *State 1:* = is spontaneous; \$ propagates from the state-0 seed. *State 4:* SLR's FOLLOW(R) = {=, \$} adds r5 on =, colliding with s8; the LALR [R→L•] has only \$, so state 4 is conflict-free.]
                  v(3pt)
                  text(size: 13.5pt, fill: ink-soft)[Grammar (a): 10 LR(0)/SLR/LALR states; 14 canonical CLR(1) states.]
                },
              )
            },
          )
          v(7pt)
          block(width: 100%, fill: lavender.lighten(39%), stroke: 1.05pt + ink, radius: 10pt, inset: 11pt, {
            text(size: 16pt)[*Production algorithm.* The merge-map union is only a test invariant; no CLR state is consulted here.]
          })
        },
      ))
    })
  },
))

// -----------------------------------------------------------------------------
// 3. Tables and conflicts
// -----------------------------------------------------------------------------

#let mode-card(mode, body, note, fill-color) = block(
  width: 100%,
  height: 176pt,
  fill: fill-color,
  stroke: 0.75pt + line-ink,
  radius: 12pt,
  inset: 14pt,
  {
    text(size: 25pt, weight: "semibold")[#mode]
    v(3pt)
    text(size: 17pt)[#body]
    v(3pt)
    text(size: 14pt, fill: ink-soft)[#note]
  },
)

#at(110pt, 1905pt, card(
  width: 1360pt,
  height: 670pt,
  fill: butter.lighten(77%),
  stroke: 1pt + ink,
  radius: 20pt,
  pad: 26pt,
  {
    kicker("03 · TABLES & CONFLICTS · WORKBENCH: TABLES", size: 15pt)
    v(1pt)
    text(size: 30pt, weight: "semibold")[Three tables, one LR(0) spine]
    v(1pt)
    text(size: 18.5pt, fill: ink-soft)[Same shifts and GOTO transitions; the modes differ only in where reduce lookaheads come from.]
    v(10pt)
    grid(
      columns: (1fr, 1fr, 1fr),
      column-gutter: 16pt,
      mode-card(
        "SLR(1)",
        [LR(0) states. Each completed item reduces on every terminal in FOLLOW(A).],
        [FOLLOW sets are shown with the SLR table.],
        sage.lighten(65%),
      ),
      mode-card(
        "LALR(1)",
        [LR(0) states. Kernel items carry propagation-final lookaheads; LR(1) closure supplies the reduces.],
        [This is the production LALR(1) table.],
        lavender.lighten(52%),
      ),
      mode-card(
        "CLR(1)",
        [Canonical CLR(1) states. Each completed item reduces on its LR(1) lookahead; states may be split.],
        [Used with the canonical automaton.],
        dusty-blue.lighten(70%),
      ),
    )
    v(10pt)
    block(width: 100%, {
      kicker("COMMON TO ALL THREE", size: 13.5pt)
      v(3pt)
      grid(
        columns: (1fr, 1fr),
        column-gutter: 18pt,
        row-gutter: 3pt,
        bullet([Shifts follow terminal transitions; GOTO follows nonterminal transitions; $[S' -> S "•"]$ on \$ adds ACCEPT.], size: 15pt),
        bullet([Production 0 never reduces; \# never appears as a column or lookahead; a blank cell is an error.], size: 15pt),
        bullet([All three tables are built even with conflicts; conflicting cells keep every action and are highlighted in the Tables phase.], size: 15pt),
        bullet([Conflicts are results, never resolved by precedence or an implicit choice.], size: 15pt),
      )
    })
    v(8pt)
    block(
      width: 100%,
      fill: rose.lighten(75%),
      stroke: 0.75pt + line-ink,
      radius: 12pt,
      inset: 13pt,
      {
        kicker("BLOCKING & COMPARE", size: 13.5pt)
        v(2pt)
        grid(
          columns: (1fr, 1.22fr),
          column-gutter: 18pt,
          {
            text(size: 15.5pt)[*Blocking.* Any conflict cell blocks Simulate for that mode and every input. The Parse phase reports blocked and produces no trace or tree.]
          },
          {
            text(size: 15.5pt)[*Compare* (computed by Analyze): states, shift/reduce cells, reduce/reduce cells, and distinct conflict cells per mode. SLR and LALR share the LR(0) state count; CLR uses its canonical count. No per-input outcomes.]
          },
        )
        v(3pt)
        text(size: 14.5pt, fill: ink-soft)[Sample A: SLR(1) has one shift/reduce cell and is blocked; LALR(1) and CLR(1) are conflict-free (10 / 10 / 14 states).]
      },
    )
  },
))

// -----------------------------------------------------------------------------
// 4. The stack parser and trace
// -----------------------------------------------------------------------------

#at(1500pt, 1905pt, card(
  width: 1180pt,
  height: 670pt,
  fill: dusty-blue.lighten(78%),
  stroke: 1pt + ink,
  radius: 20pt,
  pad: 26pt,
  {
    kicker("04 · PARSING · WORKBENCH: PARSE", size: 15pt)
    v(1pt)
    text(size: 30pt, weight: "semibold")[Stack parser, full trace]
    v(1pt)
    text(size: 18.5pt, fill: ink-soft)[Token stream + parser mode (LALR(1) default) + Simulate. A conflicted table blocks before parsing.]
    v(10pt)
    block(
      width: 100%,
      fill: paper-2,
      stroke: 0.7pt + line-ink,
      radius: 10pt,
      inset: 11pt,
      {
        kicker("INPUT TOKEN STREAM", size: 13.5pt)
        v(2pt)
        text(size: 15.5pt)[whitespace-split tokens · empty input allowed · no lexer · exact \$ and \# tokens are rejected · append \$ · stack starts as $[0]$]
      },
    )
    v(8pt)
    block(width: 100%, height: 256pt, {
      place(top + center, diagram(
        spacing: 20pt,
        node-stroke: 1pt + line-ink,
        node-fill: none,
        node((1, 0), width: 330pt, height: 84pt, fill: white, inset: 10pt, corner-radius: 7pt, name: <lookup>, {
          text(size: 18.5pt, weight: "semibold")[Look up]
          v(1pt)
          text(size: 14pt)[s = top state; a = current token (or \$); entry = ACTION[s, a]]
        }),
        node((0, 1), width: 440pt, height: 126pt, fill: white, inset: 10pt, corner-radius: 7pt, name: <apply>, {
          text(size: 18.5pt, weight: "semibold")[Shift or reduce]
          v(1pt)
          text(size: 14pt)[shift t: push a, push t, advance input]
          v(1pt)
          text(size: 14pt)[reduce p: A → α: pop |α|, push A, push GOTO[s, A]]
        }),
        node((2, 1), width: 280pt, height: 104pt, fill: white, inset: 10pt, corner-radius: 7pt, name: <stop>, {
          text(size: 18.5pt, weight: "semibold")[Accept or error]
          v(1pt)
          text(size: 14pt)[accept: stop, tree ready]
          v(1pt)
          text(size: 14pt)[no action: error, no tree]
        }),
        edge(<lookup>, <apply>, "-|>", stroke: 1pt + ink, bend: 12deg),
        edge(<apply>, <lookup>, "-|>", stroke: 1pt + ink, bend: -12deg, label: [repeat]),
        edge(<lookup>, <stop>, "-|>", stroke: 1pt + ink),
      ))
    })
    v(4pt)
    block(
      width: 100%,
      fill: lavender.lighten(66%),
      stroke: 0.7pt + line-ink,
      radius: 10pt,
      inset: 11pt,
      {
        kicker("FULL TRACE · COMPUTED ONCE, REPLAYED", size: 13.5pt)
        v(2pt)
        text(size: 15pt)[One row per configuration before its action: *Step | Stack | Input | Action*. Actions are *shift N*, *reduce (p) A → α*, *accept*, or *error*. Step 0 is initial; the final row is accept or error. On reduce, GOTO is looked up after the RHS states are popped. Simulate computes the trace once; the controls replay it.]
      },
    )
  },
))

// -----------------------------------------------------------------------------
// 5. The parse tree and workbench policies
// -----------------------------------------------------------------------------

#at(2710pt, 1905pt, card(
  width: 1020pt,
  height: 670pt,
  fill: sage.lighten(79%),
  stroke: 1pt + ink,
  radius: 20pt,
  pad: 26pt,
  {
    kicker("05 · OUTPUT · WORKBENCH: PARSE TREE", size: 15pt)
    v(1pt)
    text(size: 30pt, weight: "semibold")[Accept builds the parse tree]
    v(1pt)
    text(size: 18.5pt, fill: ink-soft)[A parallel node stack turns shifts and reductions into nodes; the tree is released only on accept.]
    v(10pt)
    grid(
      columns: (560pt, 388pt),
      column-gutter: 20pt,
      {
        block(width: 560pt, height: 292pt, {
          place(top + center, diagram(
            spacing: 12pt,
            node-stroke: 1pt + line-ink,
            node-fill: none,
            node((2, 0), width: 96pt, height: 50pt, fill: sage.lighten(47%), inset: 5pt, corner-radius: 6pt, name: <ts>, text(size: 17pt)[S (1)]),
            node((0, 1), width: 96pt, height: 50pt, fill: sage.lighten(47%), inset: 5pt, corner-radius: 6pt, name: <tl1>, text(size: 17pt)[L (4)]),
            node((2, 1), width: 96pt, height: 50pt, fill: white, inset: 5pt, corner-radius: 6pt, name: <teq>, text(size: 17pt)[=]),
            node((4, 1), width: 96pt, height: 50pt, fill: sage.lighten(47%), inset: 5pt, corner-radius: 6pt, name: <tr>, text(size: 17pt)[R (5)]),
            node((0, 2), width: 96pt, height: 50pt, fill: white, inset: 5pt, corner-radius: 6pt, name: <tid1>, text(size: 17pt)[id]),
            node((4, 2), width: 96pt, height: 50pt, fill: sage.lighten(47%), inset: 5pt, corner-radius: 6pt, name: <tl2>, text(size: 17pt)[L (4)]),
            node((4, 3), width: 96pt, height: 50pt, fill: white, inset: 5pt, corner-radius: 6pt, name: <tid2>, text(size: 17pt)[id]),
            edge(<ts>, <tl1>, "-", stroke: 0.9pt + ink),
            edge(<ts>, <teq>, "-", stroke: 0.9pt + ink),
            edge(<ts>, <tr>, "-", stroke: 0.9pt + ink),
            edge(<tl1>, <tid1>, "-", stroke: 0.9pt + ink),
            edge(<tr>, <tl2>, "-", stroke: 0.9pt + ink),
            edge(<tl2>, <tid2>, "-", stroke: 0.9pt + ink),
          ))
          place(bottom + center, dy: -2pt, text(size: 14pt, fill: ink-soft)[Grammar (a) · input id = id · internal labels show production numbers])
        })
      },
      block(width: 388pt, height: 292pt, fill: paper-2, stroke: 0.75pt + line-ink, radius: 12pt, inset: 13pt, {
        kicker("CONSTRUCTED DURING SIMULATE", size: 13pt)
        v(3pt)
        text(size: 19pt, weight: "semibold")[Parallel node stack]
        v(5pt)
        bullet([*Shift:* push one token leaf.], size: 14pt)
        v(4pt)
        bullet([*Reduce (p) A → α:* pop |α| nodes; push A (p) with those children in order.], size: 14pt)
        v(4pt)
        block(width: 100%, fill: sage.lighten(45%), stroke: 0.6pt + line-ink, radius: 7pt, inset: 7pt, {
          text(size: 14pt)[*ε production:* push A (p) with one explicit ε leaf.]
        })
        v(4pt)
        bullet([*Accept:* the root is the original start, not S′. Production 0 and \$ never enter the tree.], size: 14pt)
      }),
    )
    v(12pt)
    block(width: 100%, fill: white, stroke: 0.75pt + line-ink, radius: 12pt, inset: 13pt, {
      kicker("VALIDITY & INVALIDATION · WORKBENCH POLICIES", size: 13.5pt)
      v(3pt)
      grid(
        columns: (1fr, 1fr),
        column-gutter: 18pt,
        row-gutter: 5pt,
        bullet([The Parse Tree phase is scoped to Simulate and appears only after accept; an error or a blocked mode yields no tree.], size: 14pt),
        bullet([Input-string or parser-mode changes clear the trace and tree; a grammar edit invalidates the entire analysis.], size: 14pt),
        bullet([Warnings never block Analyze; hard errors leave result phases empty and disable Parse.], size: 14pt),
        bullet([Analyze builds the grammar analysis; Simulate runs the selected table and produces trace and tree.], size: 14pt),
      )
    })
  },
))

// -----------------------------------------------------------------------------
// Footer: color key and build note
// -----------------------------------------------------------------------------

#let swatch(color, label) = [
  #box(width: 14pt, height: 14pt, fill: color, stroke: 0.6pt + line-ink, radius: 3pt)
  #h(0.4em)
  #text(size: 14pt)[#label]
]

#place(top + left, dx: 110pt, dy: 2594pt, line(length: 3620pt, stroke: 0.8pt + ink.transparentize(58%)))

#at(110pt, 2608pt, block(width: 2300pt, {
  kicker("COLOR KEY", size: 13pt)
  v(3pt)
  swatch(peach, "grammar & input")
  h(16pt)
  swatch(sage, "sets & trees")
  h(16pt)
  swatch(dusty-blue, "automata & parser")
  h(16pt)
  swatch(lavender, "LALR focus")
  h(16pt)
  swatch(butter, "tables & compare")
  h(16pt)
  swatch(rose, "conflicts & blocking")
}))

#at(2500pt, 2608pt, block(width: 1230pt, {
  align(right, text(size: 14pt, fill: ink-soft)[One vector page · 3840 × 2740 pt · pan + zoom to explore])
  v(2pt)
  align(right, text(size: 13pt, fill: ink-soft)[Typst 0.15.1 · Fletcher 0.6.0 · STIX Two Text / STIX Two Math])
}))
