# Portable builds and GitHub Releases

The application is published as two standalone downloads from the
[GitHub Releases page](https://github.com/termitepreston/lalr-parser/releases/latest):

| Platform | Asset | Format |
|---|---|---|
| Windows 10/11 x64 | `LALR-Parser-<version>-windows-x64.exe` | Single self-extracting executable |
| Linux x86_64 | `LALR-Parser-<version>-linux-x86_64.AppImage` | Single AppImage file |

Both assets contain the shaded application JAR and a minimal Java 21 runtime. They
require no installed JDK, Maven, or administrator rights, and neither is an
installer. The Windows executable extracts its bundled app-image to
`%LOCALAPPDATA%\warp\packages\LALR-Parser` on first launch and reuses it on later
launches. The AppImage is a normal type-2 AppImage; if FUSE 2 is unavailable, start
it with `APPIMAGE_EXTRACT_AND_RUN=1`.

Each release also provides `SHA256SUMS`, the project `LICENSE`, and
`THIRD-PARTY-NOTICES.md`. The packagers are unsigned, so Windows SmartScreen and
Linux desktop-integration prompts may require confirmation.

## Building locally

Requirements: JDK 21 with `jlink` and `jpackage`, Maven 3.9+, and a network
connection the first time packaging tools need to be downloaded. Build the shaded
JAR first:

```bash
mvn -B -ntp package
```

Then build from the repository root:

```bash
# Linux x86_64; output under dist/
packaging/build-linux-appimage.sh 1.0.0

# Windows x64 (PowerShell 7)
pwsh -File packaging/build-windows-exe.ps1 1.0.0
```

The version argument is the Maven project version. The resulting filenames are:

```text
dist/LALR-Parser-1.0.0-windows-x64.exe
dist/LALR-Parser-1.0.0-linux-x86_64.AppImage
```

The Linux script uses `jlink` and `jpackage` to build a Linux app-image, adds an
`AppRun`, a desktop entry and the application icon, then builds the AppImage with
[a pinned appimagetool](https://github.com/AppImage/appimagetool/releases/tag/continuous).
The Windows script builds a Windows app-image with the same JDK tools and packs it
with [Warp 1.3.0](https://github.com/kirbylink/warp/releases/tag/v1.3.0). Both tools
are downloaded on demand and verified against recorded SHA-256 digests; the scripts
contain the recorded digests and URLs.

The source PNG and ICO icons are in
[`src/main/resources/branding/`](../src/main/resources/branding/). The icon is also
set on the application window by `MainFrame`.

## Runtime image

Both app-images are built from a minimal `jlink` runtime:

```text
java.base, java.desktop, java.logging, java.prefs
```

`jlink` resolves these modules' transitive requirements (for example
`java.datatransfer` and `java.xml`). The app-image includes the runtime's legal
notices, the shaded JAR, the project license, and the third-party notices. The
runtime is supplied by the JDK running the build, which is Eclipse Temurin 21 on
GitHub Actions.

On Linux the AWT/Swing native libraries still use the desktop's X11 libraries and
font configuration; a graphical session is required. Application preferences are
stored through the platform's Java Preferences mechanism.

## GitHub Actions release pipeline

[`.github/workflows/portable-builds.yml`](../.github/workflows/portable-builds.yml)
defines the packaging pipeline. It runs on pushes of version tags (`v*`) and by
manual `workflow_dispatch`; normal branch commits do not publish anything.

1. The `prepare` job reads the version from `pom.xml`. For a final tag it fails if
   the tag is not exactly `v<version>`. Tags containing a hyphen (for example
   `v1.0.0-rc.1`) are treated as pre-release build tags.
2. The `linux` job runs the Maven suite on `ubuntu-22.04`, builds the AppImage, starts
   it under Xvfb, and fails if it exits before the smoke-test window or reports a
   startup exception.
3. The `windows` job runs the Maven suite on `windows-latest`, builds the portable
   executable, and smoke-launches it before uploading the artifact.
4. On a final tag only, the `release` job downloads both artifacts, adds the license
   and third-party notices, generates `SHA256SUMS`, and publishes the release with
   the repository `GITHUB_TOKEN`.

A pre-release tag builds and uploads artifacts but does not publish a release.
`workflow_dispatch` builds without publishing.

To publish a release, commit the desired source, create a version tag matching the
POM, and push it:

```bash
git tag v1.0.0
git push origin v1.0.0
```

The workflow requires `contents: write` permission for the release job. The
workflow's build artifacts are available from the corresponding Actions run.

## Verification and checksums

The release job generates `SHA256SUMS` over the two binaries. To verify a download:

```bash
sha256sum --check SHA256SUMS
```

The Linux job exercises the built AppImage under Xvfb with
`APPIMAGE_EXTRACT_AND_RUN=1`; the Windows job starts the portable executable and
checks that it remains running. The Maven tests run separately in both jobs, which
also confirms that the application builds on both platforms.

## Limitations

- The builds are **unsigned**. Windows SmartScreen, antivirus products, and Linux
  desktop integration may warn. No code-signing certificate is included in this
  repository, so release artifacts are not Authenticode-signed or notarized.
- The Windows executable is a single self-extracting file, not a native-image
  executable. Its first launch extracts the bundled app-image to the per-user Warp
  cache; the AppImage uses the standard FUSE mount (or extraction) mechanism.
- The portable binaries do not package the whole Linux desktop stack. Swing/AWT
  still needs X11 and common font configuration libraries on the target desktop.
- Application preferences follow Java Preferences and are not stored beside the
  executable. The binaries themselves are portable, but user settings are per-user.
- Only Windows x64 and Linux x86_64 are built. macOS, ARM64, and 32-bit builds are not
  part of this issue.

## Licenses and notices

The project is MIT + NO CLAUDE (MITNC-1.0), see [`LICENSE`](../LICENSE). The
portable builds bundle the Eclipse Temurin/OpenJDK 21 runtime (GPLv2 with Classpath
Exception; legal files inside the app-image), the Warp 1.3.0 runner for Windows
(MIT), and the AppImage type-2 runtime for Linux (MIT, with statically linked
components). See [`packaging/THIRD-PARTY-NOTICES.md`](../packaging/THIRD-PARTY-NOTICES.md).
The application icon is composed from Lucide's ISC/MIT-licensed `git-merge` glyph;
see [`src/main/resources/branding/NOTICE.md`](../src/main/resources/branding/NOTICE.md).
