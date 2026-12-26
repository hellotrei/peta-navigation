#!/usr/bin/env bash
set -euo pipefail

# Static guardrail linter for Peta Navigation (zero extra dependencies).
# Enforces AGENTS.md rules: Zero-PII logging, DispatcherProvider, design tokens,
# banned third-party libs, manifest restrictions, and secret hygiene.

ROOT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)"
cd "$ROOT_DIR"

FAIL=0

check_pattern() {
  local label="$1"
  local pattern="$2"
  shift 2
  local matches
  matches="$(git grep -nE "$pattern" -- "$@" 2>/dev/null || true)"
  if [[ -n "$matches" ]]; then
    echo "FAIL [$label]:"
    echo "$matches"
    echo ""
    FAIL=1
  fi
}

# 1. Zero raw logging outside AndroidPlatformAdapters.kt (AndroidSafeLogger) and test files
check_pattern "raw-logging" \
  '(Log\.(v|d|i|w|e|wtf)\(|\bprintln\(|Crashlytics.*log\()' \
  '*.kt' ':!**/AndroidPlatformAdapters.kt' ':!**/*Test.kt'

# 2. Zero hardcoded Dispatchers.* outside AndroidDispatcherProvider and test files
check_pattern "hardcoded-dispatchers" \
  'Dispatchers\.(IO|Main|Default|Unconfined)' \
  '*.kt' ':!**/AndroidPlatformAdapters.kt' ':!**/*Test.kt'

# 3. Zero magic UI literals inside feature packages
check_pattern "magic-ui-literals" \
  '(Color\(0x|\b[0-9]+\.dp\b|\b[0-9]+\.sp\b)' \
  'androidApp/src/main/kotlin/**/feature/**'

# 4. Zero banned third-party dependencies
check_pattern "banned-deps" \
  '(guava|gson|rxjava|alamofire|rxandroidble)' \
  'gradle/libs.versions.toml' 'iosApp/CoreUI/Package.swift'

# 5. Zero restricted permissions/services in Phase 1A AndroidManifest (ignore comments)
manifest_hits="$(grep -nE '(ACCESS_FINE_LOCATION|AccessibilityService|BIND_ACCESSIBILITY_SERVICE)' androidApp/src/main/AndroidManifest.xml | grep -v '<!--' || true)"
if [[ -n "$manifest_hits" ]]; then
  echo "FAIL [manifest-restrictions]:"
  echo "$manifest_hits"
  echo ""
  FAIL=1
fi

# 6. Zero hardcoded Compose Text("...") literals in feature & wear screens
check_pattern "hardcoded-compose-text" \
  'Text\([[:space:]]*(text[[:space:]]*=[[:space:]]*)?"[^"]' \
  'androidApp/src/main/kotlin/**/feature/**' 'wearApp/src/main/kotlin/**'

# 7. Strict lightweight ShareExtension boundary (< 120 MB RAM)
check_pattern "ios-share-extension-boundary" \
  '^\s*import\s+(Ferrostar|CoreBluetooth|PetaShared)\b' \
  'iosApp/ShareExtension/**'

# 8. Zero raw Swift print() in iOS feature/share targets
check_pattern "ios-raw-print" \
  '\bprint\(' \
  'iosApp/Features/**' 'iosApp/ShareExtension/**'

# 9. Zero secret markers in tracked source files (excluding this script & docs)
check_pattern "secret-markers" \
  '(BEGIN (RSA|EC|OPENSSH|PRIVATE) KEY|ghp_[A-Za-z0-9]{20,}|AIza[0-9A-Za-z_-]{20,})' \
  ':!scripts/peta-guard.sh' ':!docs/**' ':!.agents/**'

if [[ "$FAIL" -ne 0 ]]; then
  echo "peta-guard: FAILED. Fix violations above before committing/opening PR."
  exit 1
fi

echo "peta-guard: PASSED."
