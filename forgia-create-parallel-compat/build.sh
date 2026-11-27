#!/bin/bash
set -euo pipefail
cd "$(dirname "$0")"

JAVA_HOME=${FORGIA_COMPAT_JAVA_HOME:-${JAVA_HOME:-}}
INSTALL=${1:-${FORGIA_INSTALL_DIR:-}}
CREATE_JAR=${2:-${FORGIA_CREATE_JAR:-}}
FORGIA_UNIVERSAL=${3:-$(ls -1 ../../projects/neoforge/build/libs/neoforge-*-universal.jar 2>/dev/null | sort -V | tail -1 || true)}
OUT=${4:-build/libs/forgia-create-parallel-compat-1.0.0.jar}

if [ -z "$JAVA_HOME" ] || [ -z "$INSTALL" ] || [ -z "$CREATE_JAR" ]; then
    echo "usage: JAVA_HOME=/path/to/jdk21 $0 <install-dir> <create-jar> [forgia-universal-jar] [out-jar]" >&2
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
BRIGADIER=$(pick "$INSTALL/libraries/com/mojang/brigadier/*/brigadier-*.jar")
GRADLE_HOME_DIR=${GRADLE_USER_HOME:-$HOME/.gradle}
MIXINEXTRAS=$(pick "$GRADLE_HOME_DIR/caches/modules-2/files-2.1/io.github.llamalad7/mixinextras-neoforge/*/*/mixinextras-neoforge-*.jar")
if [ -z "$MIXINEXTRAS" ]; then
    MIXINEXTRAS=$(pick "$INSTALL/libraries/io/github/llamalad7/mixinextras-neoforge/*/mixinextras-neoforge-*.jar")
fi

for jar in "$FORGIA_UNIVERSAL" "$SERVER" "$MIXIN" "$MIXINEXTRAS" "$BUS" "$FML" "$BRIGADIER" "$CREATE_JAR"; do
    [ -f "$jar" ] || { echo "missing compile dependency: '$jar'" >&2; exit 1; }
done

rm -rf build/classes
mkdir -p build/classes
"$JAVA_HOME/bin/javac" -proc:none -encoding UTF-8 --release 21 \
    -cp "$FORGIA_UNIVERSAL:$SERVER:$MIXIN:$MIXINEXTRAS:$BUS:$FML:$SLF4J:$BRIGADIER:$CREATE_JAR" \
    -d build/classes $(find src/main/java -name '*.java')
cp -r src/main/resources/. build/classes/
mkdir -p "$(dirname "$OUT")"
"$JAVA_HOME/bin/jar" --create --file "$OUT" -C build/classes .
echo "built $OUT"
"$JAVA_HOME/bin/jar" --list --file "$OUT"
