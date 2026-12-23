# Bundled fonts

The slide deck vendors its fonts so it runs offline from `file://` without a font
service or a system installation.

- **STIX Two Text** and **STIX Two Math**, SIL Open Font License 1.1.
  Source: https://github.com/stipub/stixfonts
  Files: `STIXTwoText-*.otf`, `STIXTwoMath-Regular.otf`
  License: `OFL.txt`

- **Geist Mono** 1.10.0 (Regular, Medium, SemiBold, Bold), SIL Open Font License
  1.1. Source: https://github.com/vercel/geist-font
  Files: `GeistMono-Regular.ttf`, `GeistMono-Medium.ttf`,
  `GeistMono-SemiBold.ttf`, `GeistMono-Bold.ttf`
  License: `Geist-OFL.txt`. The files are copied unmodified from the application's
  `src/main/resources/fonts/` directory.

STIX Two Text is used for prose, headings, labels, and tables; STIX Two Math is used
for grammar items, lookahead sets, traces, and other mathematical text; Geist Mono is
used for pseudocode and Java identifiers. The files are declared with local
`@font-face` rules in `styles.css`; no network access is required.
