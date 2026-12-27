#!/usr/bin/env bash
set -euo pipefail

# Static guardrail linter for Peta Navigation (zero extra dependencies).
# Enforces AGENTS.md & docs/LIGHTWEIGHT_GUARDRAILS.md: Zero-PII logging,
# DispatcherProvider, design tokens, banned/budgeted deps, manifest limits,
# runtime efficiency, asset caps, file size ceiling, and secret hygiene.

ROOT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)"
cd "$ROOT_DIR"

FAIL=0
MAX_NON_TEST_DEPS=25
MAX_FILE_LINES=400
MOBILE_ASSET_MAX_BYTES=$((200 * 1024))   # 200 KB
WEAR_ASSET_MAX_BYTES=$((30 * 1024))      # 30 KB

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

file_size_bytes() {
  local path="$1"
  if stat -f%z "$path" >/dev/null 2>&1; then
    stat -f%z "$path"
  else
    stat -c%s "$path"
  fi
}

# 1. Zero raw logging outside AndroidPlatformAdapters.kt (AndroidSafeLogger) and test files
check_pattern "raw-logging" \
  '(Log\.(v|d|i|w|e|wtf)\(|(^|[^[:alnum:]_])println\(|Crashlytics.*log\()' \
  '*.kt' ':!.agents/**' ':!**/AndroidPlatformAdapters.kt' ':!**/*Test.kt'

# 2. Zero hardcoded Dispatchers.* outside AndroidDispatcherProvider and test files
check_pattern "hardcoded-dispatchers" \
  'Dispatchers\.(IO|Main|Default|Unconfined)' \
  '*.kt' ':!.agents/**' ':!**/AndroidPlatformAdapters.kt' ':!**/*Test.kt'

# 3. Zero magic UI literals inside feature packages
check_pattern "magic-ui-literals" \
  '(Color\(0x|(^|[^[:alnum:]_])[0-9]+\.(dp|sp)([^[:alnum:]_]|$))' \
  'androidApp/src/main/kotlin/**/feature/**' 'feature-*/**/src/main/kotlin/**'

# 4. Zero banned heavy third-party dependencies
check_pattern "banned-deps" \
  '(guava|gson|rxjava|alamofire|rxandroidble|lottie|material-icons-extended|jackson|retrofit|glide|picasso|eventbus|dagger|hilt)' \
  'gradle/libs.versions.toml' 'iosApp/CoreUI/Package.swift'

# 5. Zero restricted permissions/services in Phase 1A AndroidManifest (ignore comments)
manifest_hits="$(grep -nE '(ACCESS_FINE_LOCATION|ACCESS_BACKGROUND_LOCATION|AccessibilityService|BIND_ACCESSIBILITY_SERVICE|REQUEST_IGNORE_BATTERY_OPTIMIZATIONS|SYSTEM_ALERT_WINDOW)' androidApp/src/main/AndroidManifest.xml | grep -v '<!--' || true)"
if [[ -n "$manifest_hits" ]]; then
  echo "FAIL [manifest-restrictions]:"
  echo "$manifest_hits"
  echo ""
  FAIL=1
fi

# 6. Zero hardcoded Compose Text("...") literals in feature & wear screens
check_pattern "hardcoded-compose-text" \
  'Text\([[:space:]]*(text[[:space:]]*=[[:space:]]*)?"[^"]' \
  'androidApp/src/main/kotlin/**/feature/**' 'feature-*/**/src/main/kotlin/**' 'wearApp/src/main/kotlin/**'

# 7. Strict lightweight ShareExtension boundary (< 120 MB RAM)
check_pattern "ios-share-extension-boundary" \
  '^[[:space:]]*import[[:space:]]+(Ferrostar|CoreBluetooth|PetaShared)([^[:alnum:]_]|$)' \
  'iosApp/ShareExtension/**'

# 8. Zero raw Swift print() in iOS feature/share targets
check_pattern "ios-raw-print" \
  '(^|[^[:alnum:]_])print\(' \
  'iosApp/Features/**' 'iosApp/ShareExtension/**'

# 9. Dependency count budget in gradle/libs.versions.toml [libraries] (non-test <= 25)
non_test_deps="$(awk '
  /^\[libraries\]/ { in_libs=1; next }
  /^\[/ { in_libs=0 }
  in_libs && /^[[:space:]]*[a-zA-Z0-9._-]+[[:space:]]*=/ {
    if ($0 !~ /(junit|kotlinx-coroutines-test|-test[[:space:]]*=)/) count++
  }
  END { print count + 0 }
' gradle/libs.versions.toml)"
if (( non_test_deps > MAX_NON_TEST_DEPS )); then
  echo "FAIL [dep-count-budget]: Found $non_test_deps non-test libraries (max $MAX_NON_TEST_DEPS)."
  echo ""
  FAIL=1
fi

# 10. Zero hardcoded dependency versions in module build.gradle.kts (must use libs.*)
check_pattern "hardcoded-dep-version" \
  '(implementation|api|compileOnly|testImplementation)\("[^"]+:[^"]+:[^"]+"\)' \
  '**/build.gradle.kts'

# 11. Heavy or wasteful raster assets check
asset_hits=""
while IFS= read -r f; do
  [[ -z "$f" ]] && continue
  if [[ "$f" =~ \.(bmp|tiff|tif|gif)$ ]]; then
    asset_hits+="$f (disallowed format)"$'\n'
    continue
  fi
  sz="$(file_size_bytes "$f")"
  if [[ "$f" == wearApp/* ]] && (( sz > WEAR_ASSET_MAX_BYTES )); then
    asset_hits+="$f (${sz}B > ${WEAR_ASSET_MAX_BYTES}B wear limit)"$'\n'
  elif (( sz > MOBILE_ASSET_MAX_BYTES )); then
    asset_hits+="$f (${sz}B > ${MOBILE_ASSET_MAX_BYTES}B mobile limit)"$'\n'
  fi
done < <(find androidApp/src/main/res core-ui/src/main/res wearApp/src/main/res -type f 2>/dev/null | sort)
if [[ -n "$asset_hits" ]]; then
  echo "FAIL [heavy-assets]:"
  printf '%s' "$asset_hits"
  echo ""
  FAIL=1
fi

# 12. Runtime efficiency & anti-battery-drain rules (POSIX-portable boundaries)
check_pattern "runtime-global-scope" '(^|[^[:alnum:]_])GlobalScope([^[:alnum:]_]|$)' '*.kt' ':!.agents/**' ':!**/*Test.kt'
check_pattern "runtime-run-blocking" '(^|[^[:alnum:]_])runBlocking([^[:alnum:]_]|$)' '*.kt' ':!.agents/**' ':!**/*Test.kt'
check_pattern "runtime-thread-sleep" 'Thread\.sleep\(' '*.kt' ':!.agents/**' ':!**/*Test.kt'
check_pattern "runtime-wall-clock" 'System\.currentTimeMillis\(' \
  'shared/src/commonMain/**' '**/*Throttler*.kt' '**/*Engine*.kt' '**/*Service*.kt'
check_pattern "runtime-unsafe-collect" '\.collectAsState\(' \
  'androidApp/src/main/kotlin/**' 'core-navigation/src/main/kotlin/**' 'feature-*/**/src/main/kotlin/**'
check_pattern "wear-no-marquee" 'basicMarquee' 'wearApp/src/main/kotlin/**'

# 13. Production source file size ceiling (<= 400 lines)
oversized_hits=""
while IFS= read -r f; do
  [[ -z "$f" ]] && continue
  lines="$(wc -l < "$f" | tr -d ' ')"
  if (( lines > MAX_FILE_LINES )); then
    oversized_hits+="$f ($lines lines > $MAX_FILE_LINES)"$'\n'
  fi
done < <(find shared/src/commonMain core-ui/src/main core-platform/src/main core-navigation/src/main feature-*/*/src/main androidApp/src/main wearApp/src/main iosApp -type f \( -name "*.kt" -o -name "*.swift" \) 2>/dev/null | sort)
if [[ -n "$oversized_hits" ]]; then
  echo "FAIL [oversized-file]:"
  printf '%s' "$oversized_hits"
  echo ""
  FAIL=1
fi

# 14. Zero secret markers in tracked source files (excluding this script & docs)
check_pattern "secret-markers" \
  '(BEGIN (RSA|EC|OPENSSH|PRIVATE) KEY|ghp_[A-Za-z0-9]{20,}|AIza[0-9A-Za-z_-]{20,})' \
  ':!scripts/peta-guard.sh' ':!docs/**' ':!.agents/**'

if [[ "$FAIL" -ne 0 ]]; then
  echo "peta-guard: FAILED. Fix violations above before committing/opening PR."
  exit 1
fi

echo "peta-guard: PASSED. (non-test deps: $non_test_deps/$MAX_NON_TEST_DEPS)"
