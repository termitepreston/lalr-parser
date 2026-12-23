# Java 21, Swing, and FlatLaf application stack

We build the application in Java 21 with Swing and the FlatLaf 3.8 light look-and-feel, use JLaTeXMath 1.0.7 for typeset grammar labels, and paint the LR(0)/CLR automata and parse tree on a purpose-built Swing canvas. The assignment permits Java or C#, Java runs on the available Linux/Maven toolchain, and keeping the GUI, LaTeX rendering, and interactive canvases in one Swing process avoids a browser or JavaFX dependency while still giving a modern light interface.

**Considered Options:** C# with Avalonia (or Windows-only WinForms/WPF), and Java with JavaFX. Avalonia/WPF introduce a separate C# toolchain and cross-platform GUI dependency; JavaFX adds a second UI toolkit and complicates the custom canvas integration. Swing with FlatLaf was chosen for the available environment and the direct control over the item-set, DFA, and parse-tree canvases.

**Consequences:** The application is a desktop Java/Swing program; there is no web UI or CLI, no theme toggle, and the custom canvases are responsible for their own drawing, zooming, and LaTeX-label rendering.

The "no theme toggle" and light-only consequences were later revised by
[ADR-0003](0003-appearance-and-fonts.md) in response to GitHub issues #4 and #7.
The Java 21 + Swing + FlatLaf + JLaTeXMath + custom-canvas stack itself remains in
effect.
