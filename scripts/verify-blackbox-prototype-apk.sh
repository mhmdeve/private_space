#!/usr/bin/env bash
set -euo pipefail

apk="${1:-blackbox-prototype/build/outputs/apk/debug/blackbox-prototype-debug.apk}"
[[ -f "$apk" ]] || { echo "Prototype APK not found: $apk" >&2; exit 1; }

tmp="$(mktemp)"
trap 'rm -f "$tmp"' EXIT

aapt dump permissions "$apk" > "$tmp"

python3 - "$tmp" <<'PY'
import re
import sys
from pathlib import Path

text = Path(sys.argv[1]).read_text()
found = set(re.findall(r"uses-permission(?:-sdk-\w+)?: name='([^']+)'", text))
allowed = {
    "android.permission.INTERNET",
    "android.permission.ACCESS_NETWORK_STATE",
    "android.permission.WAKE_LOCK",
    "android.permission.FOREGROUND_SERVICE",
    "android.permission.FOREGROUND_SERVICE_SPECIAL_USE",
}
unexpected = sorted(found - allowed)
missing = sorted(allowed - found)
if unexpected:
    print("Unexpected permissions in BlackBox prototype APK:", *unexpected, sep="\n  ", file=sys.stderr)
    raise SystemExit(1)
if missing:
    print("Expected runtime permissions missing from APK:", *missing, sep="\n  ", file=sys.stderr)
    raise SystemExit(1)
print("Prototype APK permission allowlist verified:")
for permission in sorted(found):
    print("  " + permission)
PY

entries="$(unzip -Z1 "$apk")"
for abi in arm64-v8a armeabi-v7a; do
  if ! grep -Fxq "lib/$abi/libblackbox.so" <<< "$entries"; then
    echo "Missing BlackBox native library for $abi" >&2
    exit 1
  fi
done

echo "BlackBox native libraries verified for ARM64 and ARMv7."
