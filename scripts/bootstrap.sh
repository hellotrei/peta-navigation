#!/usr/bin/env bash
set -euo pipefail

ROOT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)"
cd "$ROOT_DIR"

echo "==> Configuring git hooks (.githooks)"
git config core.hooksPath .githooks

echo "==> Checking Java toolchain"
if [[ -z "${JAVA_HOME:-}" && -d "$HOME/Applications/Android Studio.app/Contents/jbr/Contents/Home" ]]; then
  export JAVA_HOME="$HOME/Applications/Android Studio.app/Contents/jbr/Contents/Home"
fi
if [[ -n "${JAVA_HOME:-}" && -x "$JAVA_HOME/bin/java" ]]; then
  JAVA_BIN="$JAVA_HOME/bin/java"
else
  JAVA_BIN="$(command -v java || true)"
fi
if [[ -z "$JAVA_BIN" ]]; then
  echo "WARN: java not found. Install JDK 21+ or Android Studio."
else
  JAVA_VER="$("$JAVA_BIN" -version 2>&1 | head -n 1)"
  echo "    Using: $JAVA_VER"
fi

echo "==> Checking Android SDK (local.properties)"
if [[ ! -f local.properties ]]; then
  if [[ -n "${ANDROID_HOME:-}" && -d "$ANDROID_HOME" ]]; then
    echo "sdk.dir=$ANDROID_HOME" > local.properties
    echo "    Created local.properties from ANDROID_HOME"
  elif [[ -d "$HOME/Library/Android/sdk" ]]; then
    echo "sdk.dir=$HOME/Library/Android/sdk" > local.properties
    echo "    Created local.properties from ~/Library/Android/sdk"
  else
    echo "WARN: Android SDK not found. Set ANDROID_HOME or create local.properties manually."
  fi
else
  echo "    local.properties already exists."
fi

echo "==> Running peta-guard static linter"
./scripts/peta-guard.sh

echo "==> Bootstrap complete. Next: git checkout -b <type>/<slug>"
