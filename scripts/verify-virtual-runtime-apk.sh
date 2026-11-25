#!/usr/bin/env bash
set -euo pipefail

apk="${1:-app/build/outputs/apk/debug/app-debug.apk}"
[[ -f "$apk" ]] || { echo "Private Space APK not found: $apk" >&2; exit 1; }

sdk_root="${ANDROID_HOME:-${ANDROID_SDK_ROOT:-}}"
aapt=""
if [[ -n "$sdk_root" ]]; then
  for candidate in "$sdk_root"/build-tools/*/aapt; do
    if [[ -x "$candidate" ]]; then aapt="$candidate"; fi
  done
fi
if [[ -z "$aapt" ]]; then aapt="$(command -v aapt || true)"; fi
[[ -n "$aapt" ]] || { echo "aapt not found in Android SDK build-tools or PATH" >&2; exit 1; }

tmp="$(mktemp)"
trap 'rm -f "$tmp"' EXIT
"$aapt" dump permissions "$apk" > "$tmp"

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
    "android.permission.USE_BIOMETRIC",
}
unexpected = sorted(found - allowed)
if unexpected:
    print("Unexpected permissions in Private Space APK:", *unexpected, sep="\n  ", file=sys.stderr)
    raise SystemExit(1)
print("Private Space APK permission allowlist verified:")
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
