#!/usr/bin/env bash
# File: tools/release_gate.sh
# Purpose: runs tools/release_gate.py on GitHub with everything it needs, so that no check is skipped there.
# What it does: fetches the Kotlin compiler when the machine has none, and org.json (Android has it built in, Java does not), then runs the gate.
# Run: bash tools/release_gate.sh <git ref to compare the list with>
# Created: 2026-12-29
set -euo pipefail
D=$(mktemp -d)
if ! command -v kotlinc >/dev/null; then
  curl -fsSL --retry 3 -o "$D/k.zip" https://github.com/JetBrains/kotlin/releases/download/v2.0.21/kotlin-compiler-2.0.21.zip
  unzip -q "$D/k.zip" -d "$D"; export PATH="$PATH:$D/kotlinc/bin"
fi
if [ -z "${ORG_JSON:-}" ]; then
  curl -fsSL --retry 3 -o "$D/json.jar" https://repo1.maven.org/maven2/org/json/json/20240303/json-20240303.jar
  export ORG_JSON="$D/json.jar"
fi
python3 "$(dirname "$0")/release_gate.py" --base "$1"
