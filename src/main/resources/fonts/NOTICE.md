# Bundled fonts

The application bundles these families so the requested typography works
offline on any machine:

- **Inter** 4.1 (Regular, Italic, SemiBold, Bold), SIL Open Font License 1.1.
  Source: https://github.com/rsms/inter
- **Geist Mono** 1.10.0 (Regular, Medium, SemiBold, Bold), SIL Open Font License 1.1.
  Source: https://github.com/vercel/geist-font
- **STIX Two Math** (Regular), SIL Open Font License 1.1.
  Source: https://github.com/stipub/stixfonts

The license texts are in `licenses/`. The fonts are loaded through Java's
`Font.createFont` and registered with the local `GraphicsEnvironment` at
startup; no system installation is required.
