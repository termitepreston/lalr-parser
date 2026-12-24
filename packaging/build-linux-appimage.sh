#!/usr/bin/env bash
# Build the Linux x86_64 portable AppImage with a bundled Java runtime.
# Usage: packaging/build-linux-appimage.sh <version>
set -euo pipefail

VERSION="${1:?usage: packaging/build-linux-appimage.sh <version>}"
ROOT="$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)"
cd "$ROOT"

APP_NAME="LALR-Parser"
JAR="target/lalr-parser-$VERSION.jar"
if [[ ! -f "$JAR" ]]; then
  echo "missing $JAR; run: mvn -B -ntp package" >&2
  exit 1
fi

WORK="target/portable"
TOOLS="$WORK/tools"
INPUT="$WORK/input"
RUNTIME="$WORK/runtime"
APP_IMAGE_DEST="$WORK/app-image"
APP_DIR="$WORK/AppDir"
TEMP="$WORK/tmp"
DIST="$ROOT/dist"
OUTPUT="$DIST/LALR-Parser-$VERSION-linux-x86_64.AppImage"

rm -rf "$INPUT" "$RUNTIME" "$APP_IMAGE_DEST" "$APP_DIR" "$TEMP"
mkdir -p "$INPUT" "$APP_IMAGE_DEST" "$TEMP" "$DIST" "$TOOLS"

cp "$JAR" "$INPUT/"
cp LICENSE "$INPUT/LICENSE"
cp packaging/THIRD-PARTY-NOTICES.md "$INPUT/THIRD-PARTY-NOTICES.md"

echo "Building the Java runtime ..."
jlink \
  --add-modules java.base,java.desktop,java.logging,java.prefs \
  --strip-debug --no-header-files --no-man-pages \
  --output "$RUNTIME"

echo "Building the jpackage app-image ..."
jpackage \
  --type app-image \
  --name "$APP_NAME" \
  --app-version "$VERSION" \
  --vendor "Group 9" \
  --description "LALR(1) grammar analysis and LR parser workbench" \
  --copyright "Copyright (c) 2026 Alazar Gebremedhin" \
  --input "$INPUT" \
  --main-jar "$(basename "$JAR")" \
  --main-class lalr.ui.Main \
  --runtime-image "$RUNTIME" \
  --icon src/main/resources/branding/lalr-parser-icon.png \
  --dest "$APP_IMAGE_DEST" \
  --temp "$TEMP"

echo "Building the AppDir ..."
mkdir -p "$APP_DIR"
cp -a "$APP_IMAGE_DEST/$APP_NAME/." "$APP_DIR/"
install -m 0755 packaging/linux/AppRun "$APP_DIR/AppRun"
install -m 0644 packaging/linux/lalr-parser.desktop "$APP_DIR/lalr-parser.desktop"
install -m 0644 src/main/resources/branding/lalr-parser-icon.png "$APP_DIR/lalr-parser.png"
cp "$APP_DIR/lalr-parser.png" "$APP_DIR/.DirIcon"

# AppImage tooling is pinned by both URL and digest. Update both when upgrading.
APPIMAGE_TOOL="$TOOLS/appimagetool-x86_64.AppImage"
APPIMAGE_TOOL_URL="https://github.com/AppImage/appimagetool/releases/download/continuous/appimagetool-x86_64.AppImage"
APPIMAGE_TOOL_SHA256="e8c1169c4af66c3184d7ee110713d4be04befe671fa358e2c1591ee840553b03"
if [[ ! -x "$APPIMAGE_TOOL" ]]; then
  curl -L --fail --retry 3 --output "$APPIMAGE_TOOL" "$APPIMAGE_TOOL_URL"
  chmod +x "$APPIMAGE_TOOL"
fi
if ! printf '%s  %s\n' "$APPIMAGE_TOOL_SHA256" "$APPIMAGE_TOOL" | sha256sum --check --status; then
  echo "appimagetool digest mismatch; remove $APPIMAGE_TOOL and retry" >&2
  exit 1
fi

echo "Building the AppImage ..."
rm -f "$OUTPUT"
ARCH=x86_64 APPIMAGE_EXTRACT_AND_RUN=1 VERSION="$VERSION" \
  "$APPIMAGE_TOOL" "$APP_DIR" "$OUTPUT"

echo "$OUTPUT"
