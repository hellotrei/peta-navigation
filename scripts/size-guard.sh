#!/usr/bin/env bash
set -euo pipefail

# Binary size gate for Peta Navigation (zero extra dependencies).
# Usage: ./scripts/size-guard.sh [--require-android]

ROOT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)"
cd "$ROOT_DIR"

REQUIRE_ANDROID=0
if [[ "${1:-}" == "--require-android" ]]; then
  REQUIRE_ANDROID=1
fi

FAIL=0
FOUND_ANDROID=0
FOUND_WEAR=0

ANDROID_MAX=$((35 * 1024 * 1024))     # 35 MB
ANDROID_WARN=$((20 * 1024 * 1024))    # 20 MB
WEAR_MAX=$((5 * 1024 * 1024))         # 5 MB
WEAR_WARN=$((3584 * 1024))            # 3.5 MB
GARMIN_MAX=$((200 * 1024))            # 200 KB

file_size_bytes() {
  local path="$1"
  if stat -f%z "$path" >/dev/null 2>&1; then
    stat -f%z "$path"
  else
    stat -c%s "$path"
  fi
}

format_size() {
  local bytes="$1"
  awk -v b="$bytes" 'BEGIN {
    if (b >= 1048576) printf "%.2f MB", b / 1048576;
    else if (b >= 1024) printf "%.1f KB", b / 1024;
    else printf "%d B", b;
  }'
}

check_artifact() {
  local label="$1"
  local file="$2"
  local warn="$3"
  local max="$4"

  local size pct status
  size="$(file_size_bytes "$file")"
  pct="$(awk -v s="$size" -v m="$max" 'BEGIN { printf "%.1f%%", (s * 100.0) / m }')"

  if (( size > max )); then
    status="FAIL"
    FAIL=1
  elif (( size > warn )); then
    status="WARN"
  else
    status="OK"
  fi

  printf "| %-18s | %-10s | %-10s | %-6s | %-6s | %s |\n" \
    "$label" "$(format_size "$size")" "$(format_size "$max")" "$pct" "$status" "$file"
}

echo "| Target             | Actual     | Budget     | Used   | Status | Artifact |"
echo "| :---               | :---       | :---       | :---   | :---   | :---     |"

while IFS= read -r f; do
  [[ -z "$f" ]] && continue
  FOUND_ANDROID=1
  check_artifact "androidApp" "$f" "$ANDROID_WARN" "$ANDROID_MAX"
done < <(find androidApp/build/outputs -type f \( -name "*-release*.apk" -o -name "*-release*.aab" \) 2>/dev/null | sort)

while IFS= read -r f; do
  [[ -z "$f" ]] && continue
  FOUND_WEAR=1
  check_artifact "wearApp" "$f" "$WEAR_WARN" "$WEAR_MAX"
done < <(find wearApp/build/outputs -type f \( -name "*-release*.apk" -o -name "*-release*.aab" \) 2>/dev/null | sort)

while IFS= read -r f; do
  [[ -z "$f" ]] && continue
  check_artifact "garmin-ciq" "$f" "$((160 * 1024))" "$GARMIN_MAX"
done < <(find wearables/garmin-ciq -type f -name "*.prg" 2>/dev/null | sort)

if (( REQUIRE_ANDROID == 1 )); then
  if (( FOUND_ANDROID == 0 )); then
    echo "size-guard: FAIL — No androidApp release artifact found."
    FAIL=1
  fi
  if (( FOUND_WEAR == 0 )); then
    echo "size-guard: FAIL — No wearApp release artifact found."
    FAIL=1
  fi
elif (( FOUND_ANDROID == 0 && FOUND_WEAR == 0 )); then
  echo "size-guard: No release artifacts built yet (skipped)."
fi

if (( FAIL != 0 )); then
  echo "size-guard: FAILED — Release binary exceeded budget or missing required artifact."
  exit 1
fi

echo "size-guard: PASSED."
