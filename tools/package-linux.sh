#!/usr/bin/env bash
# Linux packaging for Amateurfunk Training (desktop/JVM port). Run on Linux.
#
# The Compose plugin's :desktop:packageDeb / :desktop:packageRpm work on Linux, and jpackage gives
# a module-complete runtime (the plugin's jlink image drops java.sql, which sqlite-jdbc needs at
# runtime). Both paths are supported here; jpackage is the default.
#
# Usage:
#   tools/package-linux.sh              # jpackage deb + rpm (needs dpkg for deb, rpmbuild for rpm)
#   tools/package-linux.sh compose      # Gradle :desktop:packageDeb :desktop:packageRpm
set -euo pipefail
cd "$(dirname "$0")/.."

VERSION="${VERSION:-1.0.0}"
MODULES="java.base,java.datatransfer,java.desktop,java.logging,java.naming,java.prefs,java.sql,java.sql.rowset,java.xml,jdk.crypto.ec,jdk.unsupported"

./gradlew :desktop:stageForJpackage --console=plain

INPUT="desktop/build/staging/jpackage"
OUT="dist"
mkdir -p "$OUT"

if [[ "${1:-jpackage}" == "compose" ]]; then
  ./gradlew :desktop:packageDeb :desktop:packageRpm --console=plain
  find desktop/build/compose/binaries -name '*.deb' -o -name '*.rpm' | sed 's/^/artifact: /'
  exit 0
fi

command -v jpackage >/dev/null || { echo "jpackage not found (need JDK 17+ on PATH)"; exit 1; }
command -v dpkg >/dev/null || echo "warning: dpkg missing, --type deb will fail"
command -v rpmbuild >/dev/null || echo "warning: rpmbuild missing, --type rpm will fail"

common=(
  --name "Amateurfunk Training"
  --app-version "$VERSION"
  --input "$INPUT"
  --main-jar desktop-1.0.jar
  --main-class com.spacemishka.app.amateurfunktraining.MainKt
  --add-modules "$MODULES"
  --java-options "-Dfile.encoding=UTF-8"
  --dest "$OUT"
)
[[ -f LICENSE.md ]] && common+=(--license-file LICENSE.md)

for t in deb rpm; do
  if jpackage --type "$t" "${common[@]}"; then
    ls -la "$OUT"/*."$t" 2>/dev/null | sed 's/^/artifact: /'
  else
    echo "jpackage --type $t failed (install dpkg for deb / rpm-build for rpm, or use tools/package-appimage-linux.sh)"
  fi
done
