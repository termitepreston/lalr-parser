# Vendored Typst packages for `lalr-workflow.typ`

This directory pins the three Typst packages needed to regenerate
`docs/lalr-workflow.pdf` without network access:

| Package | Version | License | Source |
|---|---:|---|---|
| `fletcher` | 0.6.0 | MIT | <https://typst.app/universe/package/fletcher> |
| `cetz` (transitive) | 0.5.3 | LGPL-3.0-or-later | <https://typst.app/universe/package/cetz> |
| `oxifmt` (transitive) | 1.0.0 | MIT OR Apache-2.0 | <https://typst.app/universe/package/oxifmt> |

The package trees are unmodified copies of the Typst package cache entries
under `preview/`. Their original `LICENSE` files are retained.

Compile with this tree as the local package path:

```bash
typst compile --package-path docs/lalr-workflow-vendor \
  docs/lalr-workflow.typ docs/lalr-workflow.pdf
```

Fonts are **not** vendored in this package tree: STIX Two is bundled for the slide
deck under `slides/assets/fonts/` and Geist Mono is read from
`src/main/resources/fonts/`. The compile command must pass both font paths; see
`docs/lalr-workflow.md`.
