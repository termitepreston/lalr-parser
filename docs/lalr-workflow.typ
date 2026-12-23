// LALR(1) Parser workbench — developer data-flow reference (issue #8)
// -----------------------------------------------------------------------------
// This is a single-page, pan-and-zoom vector diagram. It is written for
// developers: boxes name Java values/objects or UI method groups, arrows carry
// the actual type/value passed, and code boxes show pseudo-code or excerpts
// from the named methods. Java source at HEAD 4136d6e (src/main/java/lalr).
//
// Regenerate from the repository root (the two font paths are BOTH required):
//   typst compile --package-path docs/lalr-workflow-vendor \
//     --font-path src/main/resources/fonts:slides/assets/fonts \
//     docs/lalr-workflow.typ docs/lalr-workflow.pdf
//   pdftoppm -f 1 -singlefile -r 120 -png docs/lalr-workflow.pdf docs/lalr-workflow-preview
//
// Normal (cached package) build:
//   typst compile --font-path src/main/resources/fonts:slides/assets/fonts \
//     docs/lalr-workflow.typ docs/lalr-workflow.pdf
//
// Requirements: Typst 0.15.1; Fletcher 0.6.0 (vendored), CeTZ 0.5.3, oxifmt 1.0.0;
// STIX Two Text / STIX Two Math (slides/assets/fonts) and Geist Mono
// (src/main/resources/fonts/GeistMono-*.ttf).
// One custom 6000 x 4920 pt page. All marks and text are vector.
// -----------------------------------------------------------------------------

#import "@preview/fletcher:0.6.0" as fletcher: diagram, node, edge

// -----------------------------------------------------------------------------
// Page, palette, and typography
// -----------------------------------------------------------------------------

#set document(title: "LALR(1) Parser workbench — developer data-flow reference", author: "Group 9")
#set page(width: 6000pt, height: 4920pt, margin: 0pt, fill: rgb("#F7F2E7"))
#set text(font: ("STIX Two Text", "STIX Two Math"), size: 22pt, fill: rgb("#29261F"), lang: "en")
#show math.equation: set text(font: ("STIX Two Math", "STIX Two Text"), top-edge: "bounds", bottom-edge: "bounds")
#show raw: set text(font: "Geist Mono", size: 0.84em)
#set par(leading: 0.54em, justify: false)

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

#let mono(s, size: 20pt, weight: "regular", color: ink) = text(
  font: "Geist Mono",
  size: size,
  weight: weight,
  fill: color,
  s,
)

// A fixed-size developer reference card. Content is laid out in normal flow;
// code blocks are inserted with the `codebox` helper below.
#let card(
  width: 100%,
  height: auto,
  fill: paper-2,
  stroke: 0.9pt + line-ink,
  radius: 10pt,
  pad: 25pt,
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

#let codebox(src, fill: paper-2, size: 21pt, inset: 10pt, radius: 6pt) = block(
  width: 100%,
  fill: fill,
  stroke: 0.55pt + line-ink,
  radius: radius,
  inset: inset,
  text(size: size, src),
)

#let codelabel(s) = text(size: 13.5pt, weight: "semibold", fill: ink-soft, tracking: 0.04em, s)

#let bullet(body, size: 17pt) = grid(
  columns: (0.9em, 1fr),
  column-gutter: 0.35em,
  text(size: size, fill: ink-soft)[•],
  text(size: size)[#body],
)

// -----------------------------------------------------------------------------
// Faint dot grid: the "infinite canvas" background
// -----------------------------------------------------------------------------

#for i in range(37) {
  for j in range(31) {
    place(
      top + left,
      dx: 80pt + i * 160pt,
      dy: 80pt + j * 160pt,
      circle(radius: 1.05pt, fill: ink.transparentize(93%)),
    )
  }
}

// -----------------------------------------------------------------------------
// Title and reading guide
// -----------------------------------------------------------------------------

#at(120pt, 78pt, block(width: 3340pt, {
  kicker("GROUP 9 · COMPILER DESIGN · ISSUE #8 · JAVA HEAD 4136d6e", size: 15pt)
  v(2pt)
  text(size: 88pt, weight: "semibold")[From editor buffer to ParseTree]
  v(6pt)
  text(
    size: 24pt,
    fill: ink-soft,
  )[A function-level data-flow reference to the Java implementation: the grammar reader, set and automaton engines, the LALR(1) propagation path, parsing tables, the stack parser, and the trace and tree rendering surfaces.]
}))

#at(3570pt, 78pt, card(
  width: 2310pt,
  height: 252pt,
  fill: paper-2,
  stroke: 1pt + ink,
  pad: 22pt,
  {
    kicker("HOW TO READ THIS MAP", size: 14pt)
    v(2pt)
    text(size: 21.5pt, weight: "semibold")[Methods and values, not LR-phase names]
    v(4pt)
    text(size: 18pt)[
      Nodes name a Java value/object or a UI method group; arrow labels are the actual type or map passed. Lavender is the production LALR(1) lookahead path; dusty blue with dashed strokes is the parallel canonical CLR(1) comparison branch; a dashed mapping indicates the display-only `LalrMergeMap`. Peach is UI/events, sage is grammar/tree display, butter is tables/parser, and rose is conflicts/blocking. The top rail is the data-flow spine; the cards below expand its nodes into Java method internals.
    ]
  },
))

// -----------------------------------------------------------------------------
// 01. End-to-end call/data-flow rail
// -----------------------------------------------------------------------------

#let railnode(title, typ, body, name, x, y, w, fill) = node(
  (x, y),
  width: w,
  height: 195pt,
  fill: fill,
  inset: 11pt,
  corner-radius: 7pt,
  name: name,
  {
    text(size: 19pt, font: "Geist Mono", weight: "bold")[#title]
    v(1pt)
    text(size: 13.5pt, font: "Geist Mono", fill: ink-soft)[#typ]
    v(2pt)
    text(size: 14.5pt, font: "Geist Mono")[#body]
  },
)

#let elabel(s) = text(size: 13.5pt, font: "Geist Mono")[#s]

#at(120pt, 378pt, card(
  width: 5760pt,
  height: 782pt,
  fill: paper-2,
  stroke: 1pt + ink,
  pad: 30pt,
  {
    block(width: 100%, {
      kicker("01 · END-TO-END JAVA CALL AND DATA FLOW", size: 15pt)
      v(1pt)
      text(size: 31pt, weight: "semibold")[Analyze on the top track, Simulate and render on the bottom track]
      v(1pt)
      text(size: 18.5pt, fill: ink-soft)[Top row runs left → right. Bottom row runs right → left and ends at the final ParseTree. Every edge label names the Java type/value crossing it; the cards below expand these nodes.]
    })
    v(8pt)
    align(center, diagram(
      spacing: 140pt,
      node-stroke: 1pt + line-ink,
      node-fill: none,
      railnode(
        "GrammarPhasePanel.editor",
        "JTextArea + Analyze button",
        "grammarText() : String; editorChanged() → owner.grammarEdited()",
        <g0>, 0, 0, 800pt, peach,
      ),
      railnode(
        "AnalysisPanel.analyze()",
        "SwingWorker<AnalysisOutcome, Void>",
        "doInBackground() = computeAnalysis(text); done() checks grammarText().equals(text)",
        <g1>, 1, 0, 800pt, peach,
      ),
      railnode(
        "GrammarReader.read(String)",
        "GrammarParseResult",
        "new GrammarReader().read(text): tokenize → parseProduction → validateAndBuild",
        <g2>, 2, 0, 800pt, sage,
      ),
      railnode(
        "Analyzer.analyze(Grammar)",
        "AnalysisResult",
        "FirstFollow → Lr0Automaton → Lr1Automaton → LalrLookaheads → LalrMergeMap → ParsingTableBuilder → Comparison",
        <g3>, 3, 0, 800pt, dusty-blue,
      ),
      railnode(
        "AnalysisPanel.applyOutcome()",
        "analysis, parseResult fields",
        "showAnalysis on six phases; parseTreePhase.clear(); updateSimulationAvailability",
        <g4>, 4, 0, 800pt, peach,
      ),
      railnode(
        "ParsePhasePanel",
        "String inputText() + ParsingMode mode()",
        "inputEditor; modeSelector (default LALR); Simulate → owner.simulate()",
        <p0>, 5, 1, 680pt, peach,
      ),
      railnode(
        "AnalysisPanel.simulate()",
        "analysis.table(mode) : ParsingTable",
        "if table.isParseable(): Parser.parse(analysis, mode, inputText)",
        <p1>, 4, 1, 680pt, butter,
      ),
      railnode(
        "Parser.parse(...)",
        "Parser.parse → Parser.parseTokens",
        "InputTokens.tokenizeAndValidate(inputText) → ParseResult",
        <p2>, 3, 1, 680pt, butter,
      ),
      railnode(
        "ParseResult",
        "record",
        "status, List<TraceRow> trace, ParseTree tree, message",
        <p3>, 2, 1, 680pt, butter,
      ),
      railnode(
        "ParsePhasePanel.showParseResult",
        "trace/config render",
        "traceModel rows; updateCurrentConfig(); owner.parseStepChanged(atAccept())",
        <p4>, 1, 1, 680pt, peach,
      ),
      railnode(
        "ParseTreePhasePanel.setTree",
        "TreeCanvas.setTree",
        "FINAL: ParseTree from parseResult.tree",
        <p5>, 0, 1, 680pt, sage,
      ),
      edge(<g0>, <g1>, "-|>", stroke: 1.15pt + ink, label: elabel("String grammarText")),
      edge(<g1>, <g2>, "-|>", stroke: 1.15pt + ink, label: elabel("String text")),
      edge(<g2>, <g3>, "-|>", stroke: 1.15pt + ink, label: elabel("Grammar")),
      edge(<g3>, <g4>, "-|>", stroke: 1.15pt + ink, label: elabel("AnalysisResult built")),
      edge(<g4>, <p1>, "-|>", stroke: 1.35pt + ink, label: elabel("AnalysisResult")),
      edge(<p0>, <p1>, "-|>", stroke: 1.15pt + ink, label: elabel("String\nParsingMode")),
      edge(<p1>, <p2>, "-|>", stroke: 1.15pt + ink, label: elabel("analysis\ntable")),
      edge(<p2>, <p3>, "-|>", stroke: 1.15pt + ink, label: elabel("ParseResult")),
      edge(<p3>, <p4>, "-|>", stroke: 1.15pt + ink, label: elabel("ParseResult")),
      edge(<p4>, <p5>, "-|>", stroke: 1.15pt + ink, label: elabel("ParseTree")),
    ))
  },
))

// -----------------------------------------------------------------------------
// Shared card header helper for the developer reference rows
// -----------------------------------------------------------------------------

#let devhead(k, title, sig: none) = block(width: 100%, {
  kicker(k, size: 14pt)
  v(1pt)
  mono(title, size: 26pt, weight: "bold")
  if sig != none {
    v(1pt)
    mono(sig, size: 14pt, color: ink-soft)
  }
})

// -----------------------------------------------------------------------------
// 02 · Analyzer.analyze orchestration (the exact construction order)
// -----------------------------------------------------------------------------

#at(120pt, 1190pt, card(
  width: 5760pt,
  height: 380pt,
  fill: paper-2,
  stroke: 1pt + ink,
  pad: 25pt,
  {
    devhead(
      "02 · lalr.core.analysis · Analyzer.analyze orchestration",
      "Analyzer.analyze(Grammar) : AnalysisResult",
      sig: "public static AnalysisResult analyze(Grammar grammar)",
    )
    v(6pt)
    grid(
      columns: (1.2fr, 1fr),
      column-gutter: 20pt,
      {
        codebox(fill: white, size: 16.5pt)[```
public static AnalysisResult analyze(Grammar grammar) {
  FirstFollow firstFollow = new FirstFollow(grammar);
  Lr0Automaton lr0 = new Lr0Automaton(grammar);
  Lr1Automaton clr = new Lr1Automaton(grammar, firstFollow);
  LalrLookaheads lalr = new LalrLookaheads(grammar, lr0, firstFollow);
  LalrMergeMap lalrMergeMap = new LalrMergeMap(lr0, clr);
  Map<ParsingMode, ParsingTable> tables = new EnumMap<>(ParsingMode.class);
  for (ParsingMode mode : ParsingMode.values()) {
    tables.put(mode, ParsingTableBuilder.build(
        mode, grammar, firstFollow, lr0, clr, lalr));
  }
  return new AnalysisResult(grammar, firstFollow, lr0, clr, lalr,
      lalrMergeMap, tables, new Comparison(tables));
}
```]
      },
      {
        block(width: 100%, {
          codelabel("CONSTRUCTION / DEPENDENCY ORDER")
          v(2pt)
          text(size: 14.5pt)[
            `Grammar` → `FirstFollow` and `Lr0Automaton`;
            `Grammar` + `FirstFollow` → `Lr1Automaton`;
            `Grammar` + `Lr0Automaton` + `FirstFollow` → `LalrLookaheads`;
            `Lr0Automaton` + `Lr1Automaton` → `LalrMergeMap` (display only);
            `Grammar`, `FirstFollow`, `Lr0`, `Lr1`, `Lalr` → `ParsingTableBuilder.build(mode)` for every `ParsingMode`; `tables` → `Comparison`; all fields → `AnalysisResult`.
          ]
          v(3pt)
          block(width: 100%, fill: dusty-blue.lighten(45%), stroke: 0.7pt + line-ink, radius: 7pt, inset: 9pt, {
            text(size: 14pt)[`Lr1Automaton` is built for every valid grammar: it supplies the CLR(1) table and `LalrMergeMap`. `LalrLookaheads` receives `Grammar`, `Lr0Automaton`, and `FirstFollow` and never receives the canonical automaton; the production LALR path stays the projection of the LR(0) states.]
          })
        })
      },
    )
  },
))

// -----------------------------------------------------------------------------
// 03 · Grammar reader, sets, and the two automata
// -----------------------------------------------------------------------------

// GrammarReader read path + Grammar data
#at(120pt, 1600pt, card(
  width: 1800pt,
  height: 900pt,
  fill: sage.lighten(70%),
  stroke: 0.9pt + line-ink,
  pad: 25pt,
  {
    devhead(
      "lalr.core.grammar · hand-written recursive-descent reader",
      "GrammarReader.read(String)",
      sig: "GrammarParseResult read(String source)",
    )
    v(8pt)
    grid(
      columns: (1fr, 0.72fr),
      column-gutter: 18pt,
      {
        block(width: 100%, {
          text(size: 17.5pt)[
            `AnalysisPanel.computeAnalysis(text)` calls `new GrammarReader().read(text)`. Syntax stage: physical lines → `tokenize(line, lineNumber)` → `Token(TokenType, text, SourceLocation)`. `parseProduction(tokens)` requires a `NONTERMINAL` LHS and an `ARROW`, then `parseAlternatives(tokens, 2, alternatives)` recursively calls `parseAlternative(tokens, index, alternatives)` across each `|`; `buildRawProductions(lhs, alternatives)` expands alternatives and normalizes ε. Malformed quotes, empty alternatives, and mixed ε raise `SyntaxProblem` and become `Diagnostic.error(location, ...)`.
          ]
          v(5pt)
          bullet([A syntax error or an empty grammar returns `GrammarParseResult(null, diagnostics)`; semantic validation errors also return before a `Grammar` exists.], size: 16pt)
          v(2pt)
          bullet([`validateAndBuild(raw, diagnostics)` checks duplicate `ProductionSignature`, undefined nonterminals, reserved `$` / `#` terminals, and terminal/nonterminal spelling collisions. `addWarnings(...)` then performs BFS reachability and fixed-point productivity; warnings do not block.], size: 16pt)
          v(5pt)
          codebox(fill: white, size: 18.5pt)[```
GrammarParseResult read(String source) {
  for (int i = 0; i < lines.length; i++) {
    List<Token> tokens = tokenize(lines[i], i + 1);
    if (!tokens.isEmpty()) raw.addAll(parseProduction(tokens));
  }
  if (syntaxErrors) return new GrammarParseResult(null, diagnostics);
  if (raw.isEmpty()) diagnostics.add(error("no productions"));
  return validateAndBuild(raw, diagnostics);
}

List<RawProduction> parseProduction(List<Token> tokens) {
  Token lhs = expect(NONTERMINAL); expect(ARROW);
  var alts = new ArrayList<List<Token>>();
  parseAlternatives(tokens, 2, alts);
  return buildRawProductions(lhs, alts);
}
```]
          v(3pt)
          mono("private List<Token> tokenize(String line, int lineNumber)", size: 12.5pt, color: ink-soft)
          linebreak()
          mono("private int parseAlternatives(List<Token>, int, List<List<Token>>)", size: 12.5pt, color: ink-soft)
          linebreak()
          mono("private int parseAlternative(List<Token>, int, List<List<Token>>)", size: 12.5pt, color: ink-soft)
          linebreak()
          mono("private GrammarParseResult validateAndBuild(List<RawProduction>, List<Diagnostic>)", size: 12.5pt, color: ink-soft)
          v(2pt)
          text(size: 13pt, fill: ink-soft)[The reader handles the grammar-definition language only; the object-language input string is tokenized separately by `InputTokens`.]

        })
      },
      {
        block(
          width: 100%,
          fill: butter.lighten(63%),
          stroke: 0.65pt + line-ink,
          radius: 8pt,
          inset: 11pt,
          {
            codelabel("GRAMMAR DATA STRUCTURE")
            v(3pt)
            codebox(fill: white, size: 14pt)[```
Grammar {
  Nonterminal startSymbol, augmentedStartSymbol;
  List<Production> productions;   // 0 = (S' -> start), then source 1..n
  List<Production> sourceProductions; // alternatives expanded in source order
  List<Nonterminal> originalNonterminals; // first LHS order
  List<Nonterminal> nonterminals; // augmented + originals
  List<Terminal> terminals;       // code-point order
  List<Symbol> transitionSymbols; // terminals + nonterminals
  List<Terminal> actionTerminals; // terminals + Terminal.END
  Map<Nonterminal, List<Production>> productionsByLhs;
}
```]
            v(4pt)
            text(size: 14.5pt)[`Production(int number, Nonterminal lhs, List<Symbol> rhs, SourceLocation location)`; `Terminal.END = new Terminal("$")`, `Terminal.DUMMY = new Terminal("#")`.]
            v(3pt)
            text(size: 14.5pt)[`GrammarParseResult(Grammar grammar, List<Diagnostic> diagnostics)`; `isValid()` ⇔ `grammar != null`. `Diagnostic(Severity, SourceLocation, String)` reports line:column.]
          },
        )
      },
    )
  },
))

// FirstFollow sets
#at(1980pt, 1600pt, card(
  width: 1200pt,
  height: 900pt,
  fill: dusty-blue.lighten(80%),
  stroke: 0.9pt + line-ink,
  pad: 25pt,
  {
    devhead(
      "lalr.core.analysis · sets used by LR(1) closure and SLR reduces",
      "FirstFollow(Grammar)",
      sig: "public FirstFollow(Grammar grammar)",
    )
    v(7pt)
    codebox(fill: white, size: 19pt)[```
record FirstSet(Set<Terminal> terminals, boolean nullable)
private final Set<Nonterminal> nullable;
private final Map<Nonterminal, Set<Terminal>> first, follow;

public FirstFollow(Grammar grammar) {
  computeNullable();
  initializeEmptyMaps();
  computeFirst();
  computeFollow();
}

FirstSet firstOfSequence(List<Symbol> seq) { ... }
FirstSet firstOfSuffixWithLookahead(
    List<Symbol> beta, Terminal lookahead) {
  return firstOfSequence(beta + [lookahead]);
}
```]
    v(6pt)
    bullet([`computeNullable()`: least fixed point over `grammar.productions()`; an RHS is nullable when every symbol is a nullable nonterminal (or the RHS is empty).], size: 16pt)
    v(2pt)
    bullet([`computeFirst()`: least fixed point; for each RHS symbol add a terminal or `first(nonterminal)` and stop after the first non-nullable symbol.], size: 16pt)
    v(2pt)
    bullet([`computeFollow()`: seed `Terminal.END` in `follow(augmentedStartSymbol)` and `follow(startSymbol)`; repeat over productions, using `firstOfSequence(rhs.subList(i + 1, ...))` for each RHS nonterminal and adding `follow(lhs)` when that suffix is nullable.], size: 16pt)
    v(4pt)
    block(width: 100%, fill: paper-2, stroke: 0.6pt + line-ink, radius: 7pt, inset: 10pt, {
      codelabel("CONSUMERS / ACCESSORS")
      v(2pt)
      text(size: 14.5pt)[`firstOfSuffixWithLookahead` is called by `Lr1Closure.closure`. `firstSets()` and `isNullable` feed `FirstPhasePanel.showAnalysis`; `follow(lhs)` feeds `ParsingTableBuilder.buildSlr`; `followSets()` is shown by `TablesPhasePanel` in SLR mode. `Lr1Automaton`, `Lr1Closure`, and `LalrLookaheads` receive the whole `FirstFollow` object.]
    })
  },
))

// Lr0Automaton
#at(3240pt, 1600pt, card(
  width: 1250pt,
  height: 900pt,
  fill: dusty-blue.lighten(80%),
  stroke: 0.9pt + line-ink,
  pad: 25pt,
  {
    devhead(
      "lalr.core.analysis · the automaton shared by SLR and LALR",
      "Lr0Automaton(Grammar)",
      sig: "public Lr0Automaton(Grammar grammar)",
    )
    v(7pt)
    block(width: 100%, fill: white, stroke: 0.65pt + line-ink, radius: 8pt, inset: 11pt, {
      codelabel("TYPES")
      v(2pt)
      codebox(fill: white, size: 14pt)[```
record Lr0Item(Production production, int dot)
Lr0State { int id; Set<Lr0Item> items, kernelItems;
           Map<Symbol, Lr0State> transitions; }
Lr0Automaton { Grammar grammar; List<Lr0State> states;
               Lr0State startState; }
```]
    })
    v(6pt)
    codebox(fill: white, size: 19pt)[```
private TreeSet<Lr0Item> closure(Set<Lr0Item> seed) {
  TreeSet<Lr0Item> result = new TreeSet<>(seed);
  ArrayDeque<Lr0Item> queue = new ArrayDeque<>(seed);
  while (!queue.isEmpty()) {
    Lr0Item item = queue.removeFirst();
    if (!(item.nextSymbol() instanceof Nonterminal B)) continue;
    for (Production p : grammar.productionsFor(B)) {
      Lr0Item generated = new Lr0Item(p, 0);
      if (result.add(generated)) queue.addLast(generated);
    }
  }
  return result;
}
```]
    v(5pt)
    codebox(fill: white, size: 16pt)[```
// BFS state discovery; per I and X in transitionSymbols()
kernel = { item.advance() | item in I.items(),
                            X == item.nextSymbol() };
if (!kernel.isEmpty()) {
  J = stateFor(closure(kernel));   // BFS id; enqueue if new
  I.addTransition(X, J);           // GOTO(I, X)
}
```]
    v(6pt)
    text(size: 16pt)[`new Lr0Item(grammar.augmentedProduction(), 0)` is closed to make state 0. The constructor then runs a BFS: for each state `I` and each `X` in `grammar.transitionSymbols()`, it advances every item with `item.nextSymbol() == X` to form the kernel; the GOTO transition on `X` is `closure(kernel)`; new targets get the next BFS id and are queued. `Lr0State.kernelItems()` exposes the incoming-GOTO items; `items()` is the full closure.]
    v(4pt)
    text(size: 14.5pt, fill: ink-soft)[Consumed by `LalrLookaheads` (states, kernels, transitions), `LalrMergeMap` (item-set cores), `ParsingTableBuilder.buildSlr/buildLalr`, and `ItemSetsPhasePanel.rebuildGraph`. The `Lr1Automaton` runs its own independent BFS.]
  },
))

// Canonical LR(1) / CLR branch
#at(4550pt, 1600pt, card(
  width: 1330pt,
  height: 900pt,
  fill: dusty-blue.lighten(68%),
  stroke: (paint: line-ink, thickness: 1.2pt, dash: "dashed"),
  pad: 25pt,
  {
    devhead(
      "lalr.core.analysis · canonical CLR(1) · comparison / validation branch",
      "Lr1Automaton(Grammar, FirstFollow)",
      sig: "public Lr1Automaton(Grammar grammar, FirstFollow firstFollow)",
    )
    v(7pt)
    block(width: 100%, fill: white, stroke: 0.65pt + line-ink, radius: 8pt, inset: 11pt, {
      codelabel("TYPES")
      v(2pt)
      codebox(fill: white, size: 13.5pt)[```
record Lr1Item(Lr0Item core, Terminal lookahead)
Lr1State { int id; Set<Lr1Item> items;
           Map<Symbol, Lr1State> transitions;
           Set<Lr0Item> coreItems(); }
Lr1Closure.closure(Set<Lr1Item>, Grammar, FirstFollow)
Lr1Closure.closureOf(Lr1Item, Grammar, FirstFollow)
```]
    })
    v(6pt)
    codebox(fill: white, size: 18.5pt)[```
static TreeSet<Lr1Item> closure(Set<Lr1Item> seed,
                                Grammar g, FirstFollow ff) {
  TreeSet<Lr1Item> result = new TreeSet<>(seed);
  ArrayDeque<Lr1Item> queue = new ArrayDeque<>(seed);
  while (!queue.isEmpty()) {
    Lr1Item item = queue.removeFirst();
    if (!(item.nextSymbol() instanceof Nonterminal B)) continue;
    List<Symbol> beta = item.core().production().rhs()
        .subList(item.core().dot() + 1, ...);
    for (Terminal b : ff.firstOfSuffixWithLookahead(
        beta, item.lookahead()).terminals())
      for (Production p : g.productionsFor(B)) {
        Lr1Item gen = new Lr1Item(new Lr0Item(p, 0), b);
        if (result.add(gen)) queue.addLast(gen);
      }
  }
  return result;
}

static TreeSet<Lr1Item> closureOf(Lr1Item item, Grammar g,
                                  FirstFollow ff) {
  return closure(Set.of(item), g, ff);
}
```]
    v(6pt)
    text(size: 16pt)[The constructors start from `[S' -> • S, $]` and run a BFS. `Lr1Automaton` calls `Lr1Closure.closure(kernel, grammar, firstFollow)` for every transition target; `Lr1State.items()` stores the full LR(1) closure, and `coreItems()` strips lookaheads for grouping. Canonical states use their own BFS ids and can split an LR(0) state.]
    v(4pt)
    text(size: 14.5pt, fill: ink-soft)[`buildClr` consumes the completed `Lr1Item`s; `LalrMergeMap` groups states by `coreItems()`; `ItemSetsPhasePanel` shows them. The `LalrLookaheads` constructor never reads this automaton.]
  },
))

// -----------------------------------------------------------------------------
// 04 · LALR lookaheads (production path), display-only merge map, tables
// -----------------------------------------------------------------------------

#at(120pt, 2530pt, card(
  width: 2450pt,
  height: 1120pt,
  fill: lavender.lighten(55%),
  stroke: 1.45pt + ink,
  pad: 25pt,
  {
    devhead(
      "lalr.core.analysis · LALR(1) LOOKAHEAD PROPAGATION · PRODUCTION PATH",
      "LalrLookaheads(Grammar, Lr0Automaton, FirstFollow)",
      sig: "public LalrLookaheads(Grammar grammar, Lr0Automaton lr0, FirstFollow firstFollow)",
    )
    v(8pt)
    grid(
      columns: (0.62fr, 1.38fr),
      column-gutter: 18pt,
      {
        block(width: 100%, {
          block(width: 100%, fill: white, stroke: 0.65pt + line-ink, radius: 8pt, inset: 11pt, {
            codelabel("KEY DATA STRUCTURES")
            v(2pt)
            codebox(fill: white, size: 14pt)[```
private record EdgeKey(StateItem source,
                       Symbol symbol, StateItem target) {}

private final Map<Integer, Map<Lr0Item, Set<Terminal>>>
    kernelLookaheads, allLookaheads;
private final List<PropagationEdge> propagationEdges;

Map<Integer, Map<Lr0Item, TreeSet<Terminal>>> kernels;
Map<EdgeKey, TreeSet<Terminal>> spontaneous;
Set<EdgeKey> propagating, edgeKeys;

record StateItem(int stateId, Lr0Item item)
record PropagationEdge(StateItem source, Symbol symbol,
    StateItem target, Set<Terminal> spontaneousLookaheads,
    boolean propagates)
```]
          })
          v(5pt)
          text(size: 16pt)[The constructor builds a local `kernels` map for every LR(0) kernel item and classifies closure advances into `spontaneous` and `propagating` sets keyed by `EdgeKey`.]
          v(3pt)
          bullet([Seed: only the state-0 kernel item `[S' -> • S]` receives `Terminal.END` (`$`); every other kernel set starts empty.], size: 15.5pt)
          v(2pt)
          bullet([Probe: for every kernel item `K`, call `Lr1Closure.closureOf(new Lr1Item(K, Terminal.DUMMY), grammar, firstFollow)`.], size: 15.5pt)
          v(2pt)
          bullet([Classify: for each closure item with non-null `nextSymbol` `X`, look up `I.transitions().get(X)`; the target item is `item.core().advance()`. A `#` lookahead creates a propagation edge; any other terminal is a spontaneous lookahead.], size: 15.5pt)
          v(2pt)
          bullet([Fixed point: repeatedly add each propagation source set into its target kernel set until nothing changes.], size: 15.5pt)
          v(2pt)
          bullet([Finish: `copyLookaheadMap(kernels)` produces `kernelLookaheads`; sort edge keys and expose `PropagationEdge` objects; then `buildAllLookaheads` seeds `Lr1Item`s from final kernel sets, calls `Lr1Closure.closure`, and fills `allLookaheads` for table construction.], size: 15.5pt)
          v(5pt)
          block(width: 100%, fill: lavender.lighten(38%), stroke: 0.8pt + ink, radius: 7pt, inset: 10pt, {
            text(size: 15.5pt)[*Consumers:* `ParsingTableBuilder.buildLalr` reads `allLookaheads()`; `LookaheadsPhasePanel` reads `propagationEdges()`, `kernelLookaheadSet()`, and `allLookaheads()`. *No CLR merge is used here; `LalrMergeMap` is display-only.*]
          })
          v(5pt)
          block(width: 100%, fill: white, stroke: 0.65pt + line-ink, radius: 8pt, inset: 10pt, {
            codelabel("CHECK · GRAMMAR (A)")
            v(2pt)
            codebox(fill: white, size: 12pt)[```
0 S'→S · 1 S→L=R · 2 S→R · 3 L→*R · 4 L→id · 5 R→L
state 0 [S'→•S] = {$}    // seed
state 1 [L→*•R] = {=, $} // = spontaneous; $ propagated
state 4 [R→L•] = {$}     // SLR FOLLOW(R) adds =
```]
          })
        })
      },
      {
        block(width: 100%, {
          codelabel("CONSTRUCTOR BODY · SEED → CLASSIFY → FIXED POINT → FINAL SETS")
          v(3pt)
          codebox(fill: lavender.lighten(75%), size: 18pt)[```
LalrLookaheads(Grammar g, Lr0Automaton lr0, FirstFollow ff) {
  // one empty TreeSet per LR(0) kernel item
  for (Lr0State I : lr0.states())
    for (Lr0Item K : I.kernelItems())
      kernels.get(I.id()).put(K, new TreeSet<>(lookaheadComparator()));

  Lr0Item start = new Lr0Item(g.augmentedProduction(), 0);
  kernels.get(lr0.startState().id()).get(start).add(Terminal.END);

  // close [K, #] and classify each advancing item
  for (Lr0State I : lr0.states())
    for (Lr0Item K : I.kernelItems()) {
      TreeSet<Lr1Item> closure = Lr1Closure.closureOf(
          new Lr1Item(K, Terminal.DUMMY), g, ff);
      for (Lr1Item item : closure) {
        Symbol X = item.nextSymbol();
        if (X == null) continue;
        Lr0State J = I.transitions().get(X);
        StateItem s = new StateItem(I.id(), K);
        StateItem t = new StateItem(J.id(), item.core().advance());
        EdgeKey e = new EdgeKey(s, X, t);
        if (item.lookahead().equals(Terminal.DUMMY)) propagating.add(e);
        else spontaneous.computeIfAbsent(e, ...).add(item.lookahead());
      }
    }

  // spontaneous lookaheads seed target kernel sets
  for (var entry : spontaneous.entrySet())
    kernels.get(entry.getKey().target().stateId())
        .get(entry.getKey().target().item()).addAll(entry.getValue());

  // fixed point over propagation edges
  boolean changed = true;
  while (changed) {
    changed = false;
    for (EdgeKey e : sorted(edgeKeys)) {
      if (!propagating.contains(e)) continue;
      changed |= kernels.get(e.target().stateId()).get(e.target().item())
          .addAll(kernels.get(e.source().stateId()).get(e.source().item()));
    }
  }

  propagationEdges = new ArrayList<>();
  for (EdgeKey e : sorted(edgeKeys))
    propagationEdges.add(new PropagationEdge(e.source(), e.symbol(),
        e.target(), spontaneous.getOrDefault(e, Set.of()),
        propagating.contains(e)));

  kernelLookaheads = copyLookaheadMap(kernels);
  allLookaheads = buildAllLookaheads(g, lr0, ff, kernelLookaheads);
}
```]
          v(5pt)
          text(size: 15pt, fill: ink-soft)[`allLookaheads` is built per state: create `Lr1Item` seeds `(kernelItem, lookahead)` from `kernelLookaheads`, run `Lr1Closure.closure(seeds, grammar, firstFollow)`, then add every resulting lookahead to the item's set. Edge order is deterministic by source state, source item, transition-symbol rank, target state, target item.]
        })
      },
    )
  },
))

// LalrMergeMap display-only grouping
#at(2630pt, 2530pt, card(
  width: 1250pt,
  height: 1120pt,
  fill: dusty-blue.lighten(80%),
  stroke: (paint: line-ink, thickness: 1.2pt, dash: "dashed"),
  pad: 25pt,
  {
    devhead(
      "lalr.core.analysis · DISPLAY-ONLY VALIDATION GROUPING",
      "LalrMergeMap(Lr0Automaton, Lr1Automaton)",
      sig: "public LalrMergeMap(Lr0Automaton lr0, Lr1Automaton clr)",
    )
    v(7pt)
    block(width: 100%, fill: white, stroke: 0.65pt + line-ink, radius: 8pt, inset: 11pt, {
      codelabel("CONSTRUCTOR")
      v(2pt)
      codebox(fill: white, size: 14pt)[```
Map<Set<Lr0Item>, Integer> lr0ByCore = new HashMap<>();
for (Lr0State s : lr0.states())
  lr0ByCore.put(Set.copyOf(s.items()), s.id());

Map<Integer, List<Integer>> grouped = new LinkedHashMap<>();
for (Lr0State s : lr0.states()) grouped.put(s.id(), new ArrayList<>());

for (Lr1State c : clr.states()) {
  Integer l = lr0ByCore.get(Set.copyOf(c.coreItems()));
  if (l == null) throw new IllegalStateException(
      "Canonical state " + c.id() + " has no matching LR(0) core");
  grouped.get(l).add(c.id());
  canonicalToLalr.put(c.id(), l);
}
```]
    })
    v(6pt)
    text(size: 15.5pt)[`Lr0State.items()` is the complete state item set. `Lr1State.coreItems()` removes lookaheads: each `Lr1Item.core()` is an `Lr0Item`. Canonical states with the same `Set<Lr0Item>` belong to the same LR(0) state id, which is also the LALR state id in this workbench. Members are sorted; `members` must be non-empty.]
    v(4pt)
    block(width: 100%, fill: dusty-blue.lighten(45%), stroke: 0.7pt + line-ink, radius: 8pt, inset: 11pt, {
      codelabel("PUBLIC API · USED BY THE UI")
      v(2pt)
      codebox(fill: white, size: 14pt)[```
List<Integer> canonicalStates(int lalrStateId)
int lalrStateOf(int canonicalStateId)
boolean isMerged(int lalrStateId)
Map<Integer, List<Integer>> allGroups()
```]
      v(3pt)
      text(size: 15pt)[`ItemSetsPhasePanel.rebuildGraph()` uses `analysis.lalrMergeMap().canonicalStates(state.id())` in the LALR(1) view; `updateDetail()` and the CLR(1) mapping cells use `lalrStateOf`, then list the canonical ids. `Latex.stateName(List<Integer>)` renders a group as `I_{...}`; e.g. canonical states 1 and 9 appear as `I_{1,9}`.]
    })
    v(5pt)
    block(width: 100%, fill: white, stroke: 0.65pt + line-ink, radius: 8pt, inset: 11pt, {
      codelabel("GROUPING SCHEMATIC")
      v(3pt)
      codebox(fill: white, size: 14.5pt)[```
Lr1State I_1 ─┐
              ├─ equal Set<Lr0Item> coreItems() ──> LALR state I_4
Lr1State I_9 ─┘                         UI label: I_{1,9}
```]
    })
    v(5pt)
    block(width: 100%, fill: rose.lighten(74%), stroke: 0.8pt + line-ink, radius: 7pt, inset: 10pt, {
      text(size: 15pt)[*No production dependency.* `LalrLookaheads` never receives this object; `ParsingTableBuilder` never reads it. `Analyzer` stores it in `AnalysisResult.lalrMergeMap` only so the UI can display the canonical constituents and compare the merged-CLR invariant.]
    })
  },
))

// Parsing tables and AnalysisResult
#at(3940pt, 2530pt, card(
  width: 1940pt,
  height: 1120pt,
  fill: butter.lighten(75%),
  stroke: 0.9pt + line-ink,
  pad: 25pt,
  {
    devhead(
      "lalr.core.analysis · table construction, conflicts, and the assembled result",
      "ParsingTableBuilder.build(ParsingMode, ...)",
      sig: "static ParsingTable build(ParsingMode, Grammar, FirstFollow, Lr0Automaton, Lr1Automaton, LalrLookaheads)",
    )
    v(7pt)
    codebox(fill: white, size: 18pt)[```
static ParsingTable build(ParsingMode mode, Grammar g, FirstFollow ff,
                           Lr0Automaton lr0, Lr1Automaton clr,
                           LalrLookaheads lalr) {
  return switch (mode) {
    case SLR  -> buildSlr(g, ff, lr0);
    case LALR -> buildLalr(g, lr0, lalr);
    case CLR  -> buildClr(g, clr);
  };
}
```]
    v(7pt)
    grid(
      columns: (1fr, 1fr, 1fr),
      column-gutter: 14pt,
      block(width: 100%, fill: sage.lighten(55%), stroke: 0.65pt + line-ink, radius: 8pt, inset: 10pt, {
        codelabel("buildSlr(g, ff, lr0)")
        v(2pt)
        text(size: 14.5pt)[For every `Lr0State`, add shifts. For each complete `Lr0Item`: if augmented, `accept()` on `Terminal.END`; else for each `a` in `ff.follow(production.lhs())`, `addAction(I.id(), a, ParserAction.reduce(p.number()))`. Then `addGotoActions` for original nonterminals.]
      }),
      block(width: 100%, fill: lavender.lighten(50%), stroke: 0.65pt + line-ink, radius: 8pt, inset: 10pt, {
        codelabel("buildLalr(g, lr0, lalr)")
        v(2pt)
        text(size: 14.5pt)[For every complete `Lr0Item`, take `lookaheads = lalr.allLookaheads().get(state.id()).get(item)`, then reduce on each; augmented accepts on `Terminal.END` if present. `allLookaheads` is the `buildAllLookaheads` closure result, not a CLR merge.]
      }),
      block(width: 100%, fill: dusty-blue.lighten(60%), stroke: 0.65pt + line-ink, radius: 8pt, inset: 10pt, {
        codelabel("buildClr(g, clr)")
        v(2pt)
        text(size: 14.5pt)[For every `Lr1State` and complete `Lr1Item`, `addAction(state.id(), item.lookahead(), reduce(p.number()))`; augmented accepts only when the lookahead equals `Terminal.END`. Uses canonical state ids.]
      }),
    )
    v(7pt)
    grid(
      columns: (1.2fr, 1fr),
      column-gutter: 16pt,
      {
        block(width: 100%, fill: white, stroke: 0.65pt + line-ink, radius: 8pt, inset: 11pt, {
          codelabel("ParsingTable · actions, conflicts, stats")
          v(2pt)
          text(size: 14.5pt)[`addShiftActions` (Lr0/Lr1 overloads), `addGotoActions`, and `addAction` fill `Map<ActionCell, List<ParserAction>>` and `Map<GotoCell, Integer>`. The constructor sorts action lists and detects every multi-action cell: shift plus reduce → `SHIFT_REDUCE`; at least two distinct reduce targets → `REDUCE_REDUCE`; unmodeled multi-action cells set `hasUnmodeledMultipleActions`. All three tables are built even when conflicts exist, and production 0 never becomes a reduce.]
          v(3pt)
          codebox(fill: white, size: 14.5pt)[```
Map<ActionCell, List<ParserAction>> actions;
Map<GotoCell, Integer> gotos;
List<Conflict> conflicts;
Set<ActionCell> conflictCells;
TableStats stats;
boolean isParseable() {
  return !hasConflicts() && !hasUnmodeledMultipleActions;
}
TableStats stats() {
  return new TableStats(stateCount, srCells.size(),
      rrCells.size(), allConflictCells.size());
}
```]
        })
      },
      {
        block(width: 100%, fill: white, stroke: 0.65pt + line-ink, radius: 8pt, inset: 11pt, {
          codelabel("AnalysisResult · table() / Comparison")
          v(2pt)
          codebox(fill: white, size: 14pt)[```
record AnalysisResult(
  Grammar grammar, FirstFollow firstFollow,
  Lr0Automaton lr0, Lr1Automaton clr,
  LalrLookaheads lalr, LalrMergeMap lalrMergeMap,
  Map<ParsingMode, ParsingTable> tables,
  Comparison comparison)
```]
          v(3pt)
          text(size: 14.5pt)[`analyze()` returns this record. `AnalysisResult.table(mode)` is read by `AnalysisPanel.simulate`, `Parser.parse`, and `TablesPhasePanel.refresh`. `Comparison` copies each `ParsingTable.stats()` for SLR/LALR/CLR and is rendered by `ComparePhasePanel.showAnalysis`.]
        })
      },
    )
    v(7pt)
    codelabel("COMMON ACTION/GOTO LOOP · ONLY THE LOOKAHEAD SOURCE DIFFERS")
    v(2pt)
    codebox(fill: white, size: 14pt)[```
for (state in states) {
  addShiftActions(grammar, state, actions);
  for (item in completeItems(state)) {
    if (item.production().isAugmented()) {
      if (lookaheadsOf(state, item).contains(END))
        addAction(..., accept());
    } else for (a in lookaheadsOf(state, item))
      addAction(..., a, ParserAction.reduce(item.production().number()));
  }
  addGotoActions(grammar, state.id(), state.transitions(), gotos);
}
// lookaheadsOf: SLR ff.follow(lhs) | LALR lalr.allLookaheads() | CLR Lr1Item.lookahead
return new ParsingTable(mode, grammar, stateCount, actions, gotos);
```]
  },
))

// -----------------------------------------------------------------------------
// 05 · UI entry, parser, and render-to-final-tree paths
// -----------------------------------------------------------------------------

// UI entry, SwingWorker, invalidation
#at(120pt, 3680pt, card(
  width: 1600pt,
  height: 1000pt,
  fill: peach.lighten(73%),
  stroke: 0.9pt + line-ink,
  pad: 25pt,
  {
    devhead(
      "lalr.ui · buffers, events, SwingWorker, invalidation",
      "MainFrame → AnalysisPanel",
      sig: "AnalysisPanel.analyze() / simulate() / loaders",
    )
    v(6pt)
    text(size: 15.5pt)[`MainFrame.openGrammarFor(target)` chooses and reads a file with `FileIo.chooseOpen` / `FileIo.read`, then calls `target.loadGrammar(text, path)`. `openInputFor(target)` reads text and calls `target.loadInput(text, path)`. `openSample(sample)` selects the active panel (or `createPanel()`) and calls `target.loadSample(sample)`, which sets grammar text, sample and default input. `loadSampleCase(case)` changes only the input and clears trace/tree.]
    v(4pt)
    text(size: 15.5pt)[`GrammarPhasePanel.grammarText()` returns `editor.getText()`; its document listener calls `editorChanged() → owner.grammarEdited()`. `ParsePhasePanel.inputText()` returns `inputEditor.getText()`, `mode()` returns the selected `ParsingMode` (default `LALR`); listeners call `owner.inputEdited()` and `owner.modeChanged()`. Buttons call `owner.analyze()`, `owner.simulate()`, and `owner.viewParseTree()`.]
    v(5pt)
    codebox(fill: white, size: 16pt)[```
grammarPhase.editor.addDocumentListener(...) → owner.grammarEdited()
grammarPhase.analyzeButton → owner.analyze()
parsePhase.inputEditor.addDocumentListener(...) → owner.inputEdited()
parsePhase.modeSelector.addActionListener(...) → owner.modeChanged()
parsePhase.simulateButton → owner.simulate()
parsePhase.treeButton → owner.viewParseTree()
```]
    v(6pt)
    block(width: 100%, fill: white, stroke: 0.65pt + line-ink, radius: 8pt, inset: 10pt, {
      codelabel("AnalysisPanel.analyze() · SwingWorker<AnalysisOutcome, Void>")
      v(2pt)
      codebox(fill: white, size: 15pt)[```
void analyze() {
  if (analyzing) return;
  String text = grammarPhase.grammarText();
  analyzing = true; grammarPhase.setEditorEnabled(false);
  grammarPhase.setAnalyzeEnabled(false); frame.analysisStarted();
  SwingWorker<AnalysisOutcome, Void> worker = new SwingWorker<>() {
    protected AnalysisOutcome doInBackground() {
      return computeAnalysis(text);
    }
    protected void done() {
      // re-enable controls, frame.analysisFinished()
      if (!grammarPhase.grammarText().equals(text)) return;
      applyOutcome(get());
    }
  };
  worker.execute();
}
```]
      v(2pt)
      text(size: 14.5pt)[`computeAnalysis(text)` runs `new GrammarReader().read(text)`; if `isValid()`, it runs `Analyzer.analyze(parsed.grammar())`; it returns `new AnalysisOutcome(parsed, built, failure)`.]
    })
    v(5pt)
    text(size: 15pt)[*Invalidation.* `grammarEdited()` sets `analysis = null`, `parseResult = null`, calls `grammarPhase.clearResults()` and `clearResultPanels()`. `inputEdited()` and `modeChanged()` set `parseResult = null`, call `parsePhase.clearParseResult()`, `parseTreePhase.clear()`, and `parsePhase.updateSimulationAvailability(analysis, parsePhase.mode())`. `loadGrammar`/`loadInput` clear the same state for their buffers; `simulate()` catches `InputException` and calls `parsePhase.showInputError(message)`.]

  },
))

// Parser and ParseResult
#at(1780pt, 3680pt, card(
  width: 1900pt,
  height: 1000pt,
  fill: butter.lighten(70%),
  stroke: 0.9pt + line-ink,
  pad: 25pt,
  {
    devhead(
      "lalr.core.parse · stack parser, trace, and parse tree construction",
      "Parser.parse(AnalysisResult, ParsingMode, String)",
      sig: "public static ParseResult parse(...) throws InputException",
    )
    v(6pt)
    text(size: 15.5pt)[`parse(analysis, mode, inputText)` selects `analysis.table(mode)`, calls `InputTokens.tokenizeAndValidate(inputText)`, then delegates to `parseTokens(analysis.grammar(), table, tokens)`. `tokenize` splits on whitespace; `validateReserved` rejects exact `$` and `#`; `parseTokens` appends `$` and starts `stateStack = [0]`. A table that is not parseable returns `ParseStatus.BLOCKED` with an empty trace and `tree = null`.]
    v(5pt)
    grid(
      columns: (1.18fr, 0.82fr),
      column-gutter: 16pt,
      {
        block(width: 100%, {
          codelabel("PSEUDO-CODE · Parser.parseTokens loop")
          v(2pt)
          codebox(fill: white, size: 15.5pt)[```
while (true) {
  int state = stateStack.get(stateStack.size() - 1);
  String token = input.get(inputIndex);
  Terminal a = token.equals("$") ? Terminal.END : grammar.terminal(token);
  var available = a == null ? List.of() : table.actionsFor(state, a);
  ParserAction action = (available.size() == 1) ? available.get(0)
      : ParserAction.error();

  Integer from = null, to = null;
  if (action.isReduce()) {
    Production p = grammar.production(action.target());
    from = stateStack.get(stateStack.size() - 1 - p.rhs().size());
    to = table.gotoFor(from, p.lhs());
  }
  trace.add(new TraceRow(step++, stateStack, symbolStack, remainingInput,
      action, a, from, to));

  if (action.isAccept())
    return new ParseResult(ACCEPT, trace,
        nodeStack.size() == 1 ? nodeStack.peek() : null, "Accepted.");
  if (action.isError())
    return new ParseResult(ERROR, trace, null, message);

  if (action.isShift()) {
    symbolStack.add(a); stateStack.add(action.target());
    nodeStack.push(new ParseTree.Token(token)); inputIndex++;
  } else if (action.isReduce()) {
    Production p = grammar.production(action.target());
    for (int i = 0; i < p.rhs().size(); i++) {
      stateStack.remove(stateStack.size() - 1);
      symbolStack.remove(symbolStack.size() - 1);
    }
    symbolStack.add(p.lhs()); stateStack.add(to);
    List<ParseTree> children = ...pop |rhs| nodes and reverse...;
    if (p.rhs().isEmpty()) children.add(new ParseTree.Epsilon());
    nodeStack.push(new ParseTree.Internal(p.lhs(), p.number(), children));
  }
}
```]
        })
      },
      {
        block(width: 100%, fill: white, stroke: 0.65pt + line-ink, radius: 8pt, inset: 10pt, {
          codelabel("TYPES / CONSUMERS")
          v(2pt)
          codebox(fill: white, size: 13pt)[```
record TraceRow(int step, List<Integer> stateStack,
    List<Symbol> symbolStack, List<String> remainingInput,
    ParserAction action, Terminal lookahead,
    Integer reduceFromState, Integer reduceToState)

record ParseResult(ParseStatus status, List<TraceRow> trace,
    ParseTree tree, String message)

sealed interface ParseTree
  record Internal(Nonterminal symbol, int productionNumber,
                  List<ParseTree> children)
  record Token(String text)
  record Epsilon()
```]
          v(3pt)
          text(size: 14pt)[`stateStack`, `symbolStack`, `nodeStack`, `trace` are the parser's working state. On shift, `nodeStack.push(new ParseTree.Token(token))`; on reduce, children are popped in reverse order and wrapped in `new ParseTree.Internal`; empty RHS adds `new ParseTree.Epsilon()`. On accept only `nodeStack.peek()` (size 1) becomes the tree. `$` and production 0 never become tree nodes.]
          v(3pt)
          text(size: 13.5pt, fill: ink-soft)[Consumers: `ParseResult.trace` and `.tree` flow to `ParsePhasePanel.showParseResult`; the accepted tree flows to `ParseTreePhasePanel.setTree` → `TreeCanvas.setTree`.]
        })
      },
    )
  },
))

// Render path and final tree
#at(3740pt, 3680pt, card(
  width: 2140pt,
  height: 1000pt,
  fill: sage.lighten(73%),
  stroke: 0.9pt + line-ink,
  pad: 25pt,
  {
    devhead(
      "lalr.ui · phase rendering, trace display, and the final TreeCanvas",
      "AnalysisPanel.applyOutcome → ParseTreePhasePanel",
      sig: "showAnalysis(AnalysisResult) · showParseResult(ParseResult, Grammar) · setTree(ParseTree)",
    )
    v(6pt)
    grid(
      columns: (1.18fr, 0.82fr),
      column-gutter: 16pt,
      {
        block(width: 100%, {
          codelabel("ANALYZE FAN-OUT · six phase showAnalysis methods")
          v(2pt)
          text(size: 14.5pt)[`AnalysisPanel.applyOutcome(outcome)` first calls `grammarPhase.showDiagnostics(parsed.diagnostics())`; invalid grammars or worker failures clear `analysis`, all result panels and the tree. Valid outcomes store `analysis = built`, clear `parseResult`, then call each phase method. Every displayed label is a `LatexLabel` or `LatexTableCellRenderer` over a `LatexCell(tex, fallback)`; the LaTeX strings come from `Latex`:]
          v(2pt)
          block(width: 100%, fill: white, stroke: 0.65pt + line-ink, radius: 8pt, inset: 10pt, {
            codebox(fill: white, size: 14pt)[```
GrammarPhasePanel.showAnalysis(AnalysisResult a)
  grammar.productions() → Latex.production(p, true) → LatexLabel
FirstPhasePanel.showAnalysis(AnalysisResult a)
  firstFollow.firstSets(), isNullable(nt) → Latex.firstSetLine(...)
ItemSetsPhasePanel.showAnalysis(AnalysisResult a)
  refreshView() → rebuildGraph() → DfaCanvas.setGraph(nodes, edges, 0, listener)
  ViewType.LR0 | CLR1 | LALR1; LALR displayIds = lalrMergeMap.canonicalStates(state.id())
  stateNameCell → Latex.stateName(List<Integer>); updateDetail → DfaCanvas selection
LookaheadsPhasePanel.showAnalysis(AnalysisResult a)
  rebuildPropagationTable() ← lalr.propagationEdges()
  refreshFinalTable() ← kernelLookaheadSet / allLookaheads (Show closure)
TablesPhasePanel.showAnalysis(AnalysisResult a)
  refresh() ← analysis.table(mode); actionsFor/gotoFor; conflictText; SLR FOLLOW
ComparePhasePanel.showAnalysis(AnalysisResult a)
  TableStats for SLR/LALR/CLR
AnalysisPanel.applyOutcome also:
  parseTreePhase.clear(); parsePhase.clearParseResult();
  parsePhase.updateSimulationAvailability(built, parsePhase.mode())
```]
          })
        })
      },
      {
        block(width: 100%, {
          codelabel("SIMULATE / REPLAY → TREE")
          v(2pt)
          text(size: 14.5pt)[`AnalysisPanel.simulate()` stores `parseResult = result`, clears the tree, and calls `ParsePhasePanel.showParseResult(result, analysis.grammar())`. That method fills `traceModel` from `result.trace()`, builds the current-config text from `TraceRow`, sets `currentStep = 0`, updates controls, and calls `owner.parseStepChanged(atAccept())`.]
          v(2pt)
          text(size: 14pt)[When the replay reaches accept, `AnalysisPanel.parseStepChanged(true)` calls `parseTreePhase.setTree(parseResult.tree())`. The explicit button calls `AnalysisPanel.viewParseTree()`, which guards `parseResult.accepted()`, calls `setTree(parseResult.tree())`, and selects the Parse Tree phase. `ParseTreePhasePanel.setTree(ParseTree tree)` calls `canvas.setTree(tree)`, fills the outline, and shows the view; `TreeCanvas.setTree(ParseTree root)` builds `TreeVisual` nodes through `Latex.parseTreeLabel(Internal)`, `Latex.parseTreeToken(Token)`, and `Latex.parseTreeEpsilon()` and lays them out.]
        })
      },
    )
    v(7pt)
    block(
      width: 100%,
      fill: white,
      stroke: 1.1pt + ink,
      radius: 8pt,
      inset: 12pt,
      {
        codelabel("FINAL NODE · ParseResult.tree → ParseTreePhasePanel.setTree → TreeCanvas.setTree")
        v(3pt)
        grid(
          columns: (1fr, 1.15fr),
          column-gutter: 16pt,
          {
            text(size: 14.5pt)[The final value is a `ParseTree` returned by `Parser.parseTokens` (status `ACCEPT`). `TreeCanvas` renders it with JLaTeXMath; the example at right is grammar (a), input `id = id`: root `S (1)`, children `L (4)`, `=`, `R (5)`. The root is the original start symbol; production 0 and `$` never enter the tree. Production numbers label internal nodes; tokens label leaves; `ParseTree.Epsilon` becomes ε.]
          },
          {
            codebox(fill: paper-2, size: 15pt)[```
ParseTree root = parseResult.tree()
S (1)
├─ L (4) ── id
├─ =
└─ R (5) ── L (4) ── id
```]
          },
        )
      },
    )
    v(4pt)
    text(size: 14pt, fill: ink-soft)[`ParseTreePhasePanel.setTree` also fills the indented outline from `Internal.symbol()/productionNumber()`, `Token.text()`, and `Epsilon`. `Latex` labels include `production`, `item`, `firstSetLine`, `followSetLine`, `lookaheadSet`, `stateName(List<Integer>)` (e.g. `I_{1,9}`), `parseTreeLabel`, `parseTreeToken`, and `parseTreeEpsilon`.]
  },
))

// -----------------------------------------------------------------------------
// Footer: color key, workbench phase strip, and build metadata
// -----------------------------------------------------------------------------

#let swatch(color, label) = [
  #box(width: 14pt, height: 14pt, fill: color, stroke: 0.6pt + line-ink, radius: 2pt)
  #h(0.4em)
  #text(size: 14pt)[#label]
]

#place(top + left, dx: 120pt, dy: 4720pt, line(length: 5760pt, stroke: 0.8pt + ink.transparentize(58%)))

#at(120pt, 4734pt, block(width: 3000pt, {
  kicker("COLOR KEY", size: 13pt)
  v(3pt)
  swatch(peach, "UI events & buffers")
  h(15pt)
  swatch(sage, "grammar & tree display")
  h(15pt)
  swatch(dusty-blue, "engines & CLR branch")
  h(15pt)
  swatch(lavender, "LALR(1) production path")
  h(15pt)
  swatch(butter, "tables & parser")
  h(15pt)
  swatch(rose, "conflicts & blocking")
}))

#at(3240pt, 4734pt, block(width: 2640pt, {
  align(right, text(size: 14pt, fill: ink-soft)[One vector page · 6000 × 4920 pt · pan + zoom to inspect identifiers and code])
  v(2pt)
  align(right, text(size: 13pt, fill: ink-soft)[Typst 0.15.1 · Fletcher 0.6.0 · CeTZ 0.5.3 · oxifmt 1.0.0 · STIX Two Text/Math · Geist Mono Regular/Bold])
}))

#at(120pt, 4825pt, block(width: 5760pt, {
  text(size: 14pt, fill: ink-soft)[*Workbench phase strip:* Grammar → FIRST → Item Sets → Lookaheads → Tables → Parse → Parse Tree → Compare. Analyze fills the analysis phase panels (and precomputes Compare); Simulate and replay fill the Parse trace and Parse Tree. Source: `src/main/java/lalr`, Java HEAD 4136d6e.]
}))
