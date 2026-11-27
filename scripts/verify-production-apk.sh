#!/usr/bin/env bash
set -euo pipefail

apk="${1:-app/build/outputs/apk/release/app-release.apk}"
[[ -f "$apk" ]] || { echo "Private Space production APK not found: $apk" >&2; exit 1; }

sdk_root="${ANDROID_HOME:-${ANDROID_SDK_ROOT:-}}"
aapt=""
if [[ -n "$sdk_root" ]]; then
  for candidate in "$sdk_root"/build-tools/*/aapt; do
    if [[ -x "$candidate" ]]; then aapt="$candidate"; fi
  done
fi
if [[ -z "$aapt" ]]; then aapt="$(command -v aapt || true)"; fi
[[ -n "$aapt" ]] || { echo "aapt not found in Android SDK build-tools or PATH" >&2; exit 1; }

apksigner=""
if [[ -n "$sdk_root" ]]; then
  for candidate in "$sdk_root"/build-tools/*/apksigner; do
    if [[ -x "$candidate" ]]; then apksigner="$candidate"; fi
  done
fi
if [[ -z "$apksigner" ]]; then apksigner="$(command -v apksigner || true)"; fi
[[ -n "$apksigner" ]] || { echo "apksigner not found in Android SDK build-tools or PATH" >&2; exit 1; }
"$apksigner" verify --verbose "$apk"

permissions="$(mktemp)"
badging="$(mktemp)"
trap 'rm -f "$permissions" "$badging"' EXIT

"$aapt" dump permissions "$apk" > "$permissions"
"$aapt" dump badging "$apk" > "$badging"

python3 - "$permissions" "$badging" <<'PY'
import re
import sys
from pathlib import Path

permission_text, badging_text = (Path(path).read_text() for path in sys.argv[1:])
found = set(re.findall(r"uses-permission(?:-sdk-\w+)?: name='([^']+)'", permission_text))
allowed = {
    "android.permission.INTERNET",
    "android.permission.ACCESS_NETWORK_STATE",
    "android.permission.WAKE_LOCK",
    "android.permission.FOREGROUND_SERVICE",
    "android.permission.FOREGROUND_SERVICE_SPECIAL_USE",
    "android.permission.USE_BIOMETRIC",
    "android.permission.POST_NOTIFICATIONS",
}
unexpected = sorted(found - allowed)
if unexpected:
    print("Unexpected permissions in production APK:", *unexpected, sep="\n  ", file=sys.stderr)
    raise SystemExit(1)
match = re.search(r"^package: name='([^']+)'", badging_text, re.MULTILINE)
package = match.group(1) if match else None
if package != "com.loopguy.privatespace":
    raise SystemExit("Unexpected production applicationId: " + str(package))
print("Production APK permission allowlist verified:")
for permission in sorted(found):
    print("  " + permission)
if "application-debuggable" in badging_text:
    raise SystemExit("Production APK is marked debuggable")
print("Production applicationId verified.")
print("Production APK is not marked debuggable.")
PY

entries="$(unzip -Z1 "$apk")"
for abi in arm64-v8a armeabi-v7a; do
  if ! grep -Fxq "lib/$abi/libblackbox.so" <<< "$entries"; then
    echo "Missing BlackBox native library for $abi" >&2
    exit 1
  fi
done
echo "BlackBox native libraries verified for ARM64 and ARMv7."
