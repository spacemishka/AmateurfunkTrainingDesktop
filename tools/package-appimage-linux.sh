#!/usr/bin/env bash
# Portable Linux app-image for Amateurfunk Training (desktop/JVM port).
# jpackage --type app-image needs no dpkg/rpmbuild, only JDK 17+, so it also works in minimal CI
# containers. Output: dist/Amateurfunk Training/ (launcher + bundled runtime) and a .tar.gz.
#
# Usage: tools/package-appimage-linux.sh [version]
set -euo pipefail
cd "$(dirname "$0")/.."

VERSION="${1:-${VERSION:-1.0.0}}"
MODULES="java.base,java.datatransfer,java.desktop,java.logging,java.naming,java.prefs,java.sql,java.sql.rowset,java.xml,jdk.crypto.ec,jdk.unsupported"

./gradlew :desktop:stageForJpackage --console=plain
command -v jpackage >/dev/null || { echo "jpackage not found (need JDK 17+ on PATH)"; exit 1; }

mkdir -p dist
rm -rf "dist/Amateurfunk Training"
common=(
  --type app-image
  --name "Amateurfunk Training"
  --app-version "$VERSION"
  --input desktop/build/staging/jpackage
  --main-jar desktop-1.0.jar
  --main-class com.spacemishka.app.amateurfunktraining.MainKt
  --add-modules "$MODULES"
  --java-options "-Dfile.encoding=UTF-8"
  --dest dist
)
# --license-file ist nur fuer Installer (deb/rpm/msi) erlaubt: jpackage bricht bei
# --type app-image mit "Option [--license-file] is not valid with type [app-image]" ab.
# (Windows-Skript macht dieselbe Unterscheidung.)

jpackage "${common[@]}"
tar -czf "dist/AmateurfunkTraining-${VERSION}-linux-x64-portable.tar.gz" -C dist "Amateurfunk Training"

# jpackage legt das Startprogramm auf Linux unter bin/ ab (Windows: direkt im App-Ordner).
# Vorher stand hier der Windows-Pfad -> Schritt brach mit "No such file or directory" ab (Exit 2),
# obwohl tar.gz und deb/rpm gebaut waren.
BIN="dist/Amateurfunk Training/bin/Amateurfunk Training"
if [ ! -x "$BIN" ]; then
  echo "Startprogramm nicht gefunden: $BIN" >&2
  ls -la "dist/Amateurfunk Training" >&2 || true
  exit 1
fi
ls -la "$BIN" "dist/AmateurfunkTraining-${VERSION}-linux-x64-portable.tar.gz"
