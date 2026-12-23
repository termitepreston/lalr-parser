# STIX Two fonts

This folder bundles the official STIX Two font files used by the slide deck:

| File | Family | Style |
|---|---|---|
| `STIXTwoText-Regular.otf` | STIX Two Text | Regular |
| `STIXTwoText-Italic.otf` | STIX Two Text | Italic |
| `STIXTwoText-SemiBold.otf` | STIX Two Text | SemiBold |
| `STIXTwoText-SemiBoldItalic.otf` | STIX Two Text | SemiBold Italic |
| `STIXTwoText-Bold.otf` | STIX Two Text | Bold |
| `STIXTwoText-BoldItalic.otf` | STIX Two Text | Bold Italic |
| `STIXTwoMath-Regular.otf` | STIX Two Math | Regular |

The files were copied unmodified from the STIX Two static OTF distribution
(`~/.local/share/fonts/stix2/static_otf/`) at authoring time. STIX Two is developed
by the STIX Fonts Project Authors (https://github.com/stipub/stixfonts); STIX
Fonts™ is a trademark of The Institute of Electrical and Electronics Engineers,
Inc.

STIX Two Text and STIX Two Math are licensed under the **SIL Open Font License,
Version 1.1**. The full license and copyright notice are in [`OFL.txt`](OFL.txt)
in this directory. The fonts are bundled unmodified; the OFL Reserved Font Name
"TM Math" is not used for any modified font.

`styles.css` declares the faces with local `@font-face` rules. The deck loads them
from this folder and makes no request for fonts (or anything else) over the
network.
