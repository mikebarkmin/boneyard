#!/usr/bin/env bash
# Builds the Codebude release: a zip of the flat project that Codebude imports directly.
# The repository layout (src/boneyard/, assets/) already is the Codebude project format;
# this script just packs the right files. The zip lands in dist/.
#
#   tools/release.sh [version]     (default version: from pom.xml)
#
# Import in Codebude: open https://codebude.openpatch.org/, New project, Java,
# then drop the zip into the file tree (or use the import button).
set -euo pipefail
cd "$(dirname "$0")/.."

VERSION="${1:-$(grep -m1 '<version>' pom.xml | sed -e 's/.*<version>//' -e 's!</version>.*!!' | tr -d ' \t')}"
VERSION="${VERSION%-SNAPSHOT}"
OUT="dist/boneyard-codebude-${VERSION}.zip"

# Make sure the code compiles and tests pass before packing a release.
mvn -q clean install

rm -rf dist
mkdir -p dist
STAGING=$(mktemp -d)
trap 'rm -rf "$STAGING"' EXIT

# Java sources and language files: src/boneyard/** -> boneyard/**
cp -r src/boneyard "$STAGING/boneyard"
# Remove anything that is not a source or language file (none expected, but be safe)
find "$STAGING/boneyard" -type f ! -name "*.java" ! -name "*.properties" -delete

# Assets: assets/** -> assets/**
cp -r assets "$STAGING/assets"

# The license travels with the source.
cp LICENSE "$STAGING/LICENSE"

# A short readme so the project explains itself inside Codebude.
cat > "$STAGING/README.md" <<'EOF'
# Boneyard

A roguelite about dominoes, built with Scratch for Java. Place stones on the grid, build
patterns, multiply them with charms and reach the score line. Eight crypts, a visit to the
bone artist after every table, and ten bosses that twist the rules.

Run it: open `boneyard/game/Main.java` and press Run. The entry point is
`boneyard.game.Main` (`public static void main`).

- `boneyard/core/` — the rules as plain Java: grid, legal moves, patterns, scoring, house
  rules, bosses, shop, runs. No graphics.
- `boneyard/game/` — the Scratch for Java front end: stages (screens), sprites, shaders,
  sounds.
- `boneyard/lang/` — the English and German texts.
- `assets/` — pictures, sounds, music and shaders.

Saves (profile, settings, the run in progress) go to the project's `saves/` folder as JSON.

License: GPLv3 or later, see LICENSE.
EOF

cd "$STAGING"
if command -v zip >/dev/null 2>&1; then
  zip -qr "$OLDPWD/$OUT" boneyard assets README.md LICENSE
else
  python3 -c "
import zipfile, os
with zipfile.ZipFile('$OLDPWD/$OUT', 'w', zipfile.ZIP_DEFLATED) as z:
    for root, _, files in os.walk('.'):
        for f in files:
            p = os.path.join(root, f)
            z.write(p, os.path.relpath(p, '.'))
"
fi
cd "$OLDPWD"

echo "Built $OUT"
FILES=$(unzip -l "$OUT" 2>/dev/null | grep -cE "  [^ ]+\.[a-z]+$" || python3 -c "import zipfile; print(len(zipfile.ZipFile('$OUT').namelist()))")
echo "  $FILES files"
echo "Import it into Codebude at https://codebude.openpatch.org/"
