#!/bin/bash
set -euo pipefail
cd "$(dirname "$0")"

JAVA_HOME=${FORGIA_COMPAT_JAVA_HOME:-${JAVA_HOME:-}}
INSTALL=${1:-${FORGIA_INSTALL_DIR:-}}
GUI_JAR=${2:-${FORGIA_REDSTONELINK_JAR:-}}
FORGIA_UNIVERSAL=${3:-$(ls -1 ../../projects/neoforge/build/libs/neoforge-*-universal.jar 2>/dev/null | sort -V | tail -1 || true)}
OUT=${4:-build/libs/forgia-redstonelink-compat-1.0.0.jar}

if [ -z "$JAVA_HOME" ] || [ -z "$INSTALL" ] || [ -z "$GUI_JAR" ]; then
    echo "usage: JAVA_HOME=/path/to/jdk21 $0 <install-dir> <redstonelink-gui-jar> [forgia-universal-jar] [out-jar]" >&2
    exit 1
fi

pick() {
    local pattern="$1"
    local found
    found=$(ls $pattern 2>/dev/null | sort -V | tail -1 || true)
    printf '%s' "$found"
}

SERVER=$(pick "$INSTALL/libraries/net/minecraft/server/*/server-*-srg.jar")
MIXIN=$(pick "$INSTALL/libraries/net/fabricmc/sponge-mixin/*/sponge-mixin-*.jar")
BUS=$(pick "$INSTALL/libraries/net/neoforged/bus/*/bus-*.jar")
FML=$(pick "$INSTALL/libraries/net/neoforged/fancymodloader/loader/*/loader-*.jar")
SLF4J=$(pick "$INSTALL/libraries/org/slf4j/slf4j-api/*/slf4j-api-*.jar")

for jar in "$FORGIA_UNIVERSAL" "$SERVER" "$MIXIN" "$BUS" "$FML" "$GUI_JAR"; do
    [ -f "$jar" ] || { echo "missing compile dependency: '$jar'" >&2; exit 1; }
done

rm -rf build/classes
mkdir -p build/classes
"$JAVA_HOME/bin/javac" -proc:none -encoding UTF-8 --release 21 \
    -cp "$FORGIA_UNIVERSAL:$SERVER:$MIXIN:$BUS:$FML:$SLF4J:$GUI_JAR" \
    -d build/classes $(find src/main/java -name '*.java')
cp -r src/main/resources/. build/classes/
mkdir -p "$(dirname "$OUT")"
"$JAVA_HOME/bin/jar" --create --file "$OUT" -C build/classes .
echo "built $OUT"
"$JAVA_HOME/bin/jar" --list --file "$OUT"
