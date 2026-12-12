#!/usr/bin/env bash
set -e

SCRIPT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"

if [ ! -f "$SCRIPT_DIR/out/Main.class" ]; then
    mkdir -p "$SCRIPT_DIR/out"
    javac -d "$SCRIPT_DIR/out" "$SCRIPT_DIR"/src/*.java
fi

exec java -cp "$SCRIPT_DIR/out" Main
