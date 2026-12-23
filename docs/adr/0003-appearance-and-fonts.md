# Appearance, bundled fonts, and icon set

GitHub issues #4 and #7 extend the original ADR-0001 interface decision. The
application now defaults to the FlatLaf **macOS Light** theme, offers a synchronized
status-bar and Settings-menu switch to **macOS Dark**, and bundles the requested
typography: Inter for the interface, Geist Mono for monospaced editors and trace
text, and STIX Two Math for LaTeX formulas. It also bundles Lucide SVG icons and
uses FlatLaf extras' `FlatSVGIcon` for theme-aware painting. A Settings dialog
changes the three font families and sizes live. The analysis and Parse phases show
progress indicators, and custom canvases, LaTeX labels, tables, and the parse tree
follow the active theme.

**Considered Options:** Keeping the original light-only, system-font interface;
using web fonts; using JavaFX or a browser UI; converting the Lucide SVGs to fixed
PNG images. System fonts would make the requested defaults non-portable and web fonts
violate the offline constraint. PNG icons would need separate light and dark
variants and lose crisp scaling. Bundling the fonts and rendering the SVGs locally
keeps the application self-contained while giving a consistent cross-platform
appearance.

**Consequences:** The build gains `flatlaf-extras` (and its `jsvg` dependency), the
application packages roughly 3 MB of OFL fonts and ISC Lucide icons, and all font
and icon licenses/attribution must travel with the repository. The custom DFA and
parse-tree canvases and the LaTeX renderer must re-render when the theme or math
settings change. Appearance preferences may be stored locally with Java
Preferences; grammar, input, analysis results, tables, traces, and trees remain
session-only and are never written as preferences.
