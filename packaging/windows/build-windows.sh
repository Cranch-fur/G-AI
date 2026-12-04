#!/usr/bin/env bash
# Cross-builds the Windows app on Linux: portable "G AI" folder (G AI.exe + app + runtime) and a zip.
# Needs: JDK 17 (JAVA_HOME), mingw-w64 (x86_64-w64-mingw32-gcc/windres), zip, and an unpacked
# Windows x64 JDK 17 of the SAME version as the Linux one's jlink-compatible release, e.g. Temurin:
#   WIN_JDK=/path/to/jdk-17.0.x+y  ./packaging/windows/build-windows.sh
set -euo pipefail
ROOT="$(cd "$(dirname "$0")/../.." && pwd)"
: "${WIN_JDK:?set WIN_JDK to an unpacked Windows x64 JDK 17}"
: "${JAVA_HOME:=/usr/lib/jvm/java-17-openjdk}"; export JAVA_HOME
B="$ROOT/desktop/build/windows"; OUT="$ROOT/dist"

cd "$ROOT"
./gradlew --no-daemon -q :desktop:stageWindowsApp -PtargetOs=windows

rm -rf "$B/runtime"
"$JAVA_HOME/bin/jlink" --module-path "$WIN_JDK/jmods" \
  --add-modules java.base,java.desktop,java.prefs,java.logging,java.management,java.naming,java.net.http,java.sql,java.datatransfer,jdk.unsupported,jdk.accessibility,jdk.crypto.ec,jdk.zipfs,jdk.charsets,jdk.localedata \
  --strip-debug --no-header-files --no-man-pages --compress=2 --output "$B/runtime"

cd "$ROOT/packaging/windows"
x86_64-w64-mingw32-windres gai.rc -O coff -o "$B/gai_res.o"
x86_64-w64-mingw32-gcc -O2 -municode -mwindows -Wall -I"$WIN_JDK/include" -I"$WIN_JDK/include/win32" \
  launcher.c "$B/gai_res.o" -o "$B/G AI.exe" -lshell32 -static -s

D="$OUT/G AI"; rm -rf "$D"; mkdir -p "$D"
cp -r "$B/app" "$B/runtime" "$B/G AI.exe" "$D/"
(cd "$OUT" && rm -f G-AI-windows-portable.zip && zip -qr9 G-AI-windows-portable.zip "G AI")
echo "Windows build: $D  +  $OUT/G-AI-windows-portable.zip"
