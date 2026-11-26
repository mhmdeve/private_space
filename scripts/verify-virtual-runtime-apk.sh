#!/usr/bin/env bash
set -euo pipefail

host_apk="${1:-app/build/outputs/apk/debug/app-debug.apk}"
guest_apk="${2:-guest-probe/build/outputs/apk/debug/guest-probe-debug.apk}"
[[ -f "$host_apk" ]] || { echo "Private Space APK not found: $host_apk" >&2; exit 1; }
[[ -f "$guest_apk" ]] || { echo "Guest probe APK not found: $guest_apk" >&2; exit 1; }

sdk_root="${ANDROID_HOME:-${ANDROID_SDK_ROOT:-}}"
aapt=""
if [[ -n "$sdk_root" ]]; then
  for candidate in "$sdk_root"/build-tools/*/aapt; do
    if [[ -x "$candidate" ]]; then aapt="$candidate"; fi
  done
fi
if [[ -z "$aapt" ]]; then aapt="$(command -v aapt || true)"; fi
[[ -n "$aapt" ]] || { echo "aapt not found in Android SDK build-tools or PATH" >&2; exit 1; }

host_permissions="$(mktemp)"
guest_permissions="$(mktemp)"
host_badging="$(mktemp)"
guest_badging="$(mktemp)"
trap 'rm -f "$host_permissions" "$guest_permissions" "$host_badging" "$guest_badging"' EXIT

"$aapt" dump permissions "$host_apk" > "$host_permissions"
"$aapt" dump permissions "$guest_apk" > "$guest_permissions"
"$aapt" dump badging "$host_apk" > "$host_badging"
"$aapt" dump badging "$guest_apk" > "$guest_badging"

python3 - "$host_permissions" "$guest_permissions" "$host_badging" "$guest_badging" <<'PY'
import re
import sys
from pathlib import Path

host_permissions, guest_permissions, host_badging, guest_badging = (
    Path(path).read_text() for path in sys.argv[1:]
)

def permissions(text):
    return set(re.findall(r"uses-permission(?:-sdk-\w+)?: name='([^']+)'", text))

allowed = {
    "android.permission.INTERNET",
    "android.permission.ACCESS_NETWORK_STATE",
    "android.permission.WAKE_LOCK",
    "android.permission.FOREGROUND_SERVICE",
    "android.permission.FOREGROUND_SERVICE_SPECIAL_USE",
    "android.permission.USE_BIOMETRIC",
    "android.permission.POST_NOTIFICATIONS",
}
host_found = permissions(host_permissions)
unexpected = sorted(host_found - allowed)
if unexpected:
    print("Unexpected permissions in Private Space APK:", *unexpected, sep="\n  ", file=sys.stderr)
    raise SystemExit(1)

guest_found = permissions(guest_permissions)
if guest_found:
    print("Guest probe must remain permission-free:", *sorted(guest_found), sep="\n  ", file=sys.stderr)
    raise SystemExit(1)

def package_name(text):
    match = re.search(r"^package: name='([^']+)'", text, re.MULTILINE)
    return match.group(1) if match else None

if package_name(host_badging) != "com.loopguy.privatespace":
    raise SystemExit("Unexpected host APK applicationId: " + str(package_name(host_badging)))
if package_name(guest_badging) != "com.loopguy.privatespace.guestprobe":
    raise SystemExit("Unexpected guest probe applicationId: " + str(package_name(guest_badging)))

print("Private Space host permission allowlist verified:")
for permission in sorted(host_found):
    print("  " + permission)
print("Guest probe has no declared permissions.")
print("Host and guest probe application IDs verified.")
PY

entries="$(unzip -Z1 "$host_apk")"
for abi in arm64-v8a armeabi-v7a; do
  if ! grep -Fxq "lib/$abi/libblackbox.so" <<< "$entries"; then
    echo "Missing BlackBox native library for $abi" >&2
    exit 1
  fi
done
echo "BlackBox native libraries verified for ARM64 and ARMv7."
