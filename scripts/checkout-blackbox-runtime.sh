#!/usr/bin/env bash
set -euo pipefail

mkdir -p third_party
if [[ -d third_party/Blacks-BlackBox/.git ]]; then
  git -C third_party/Blacks-BlackBox fetch --depth 1 origin 40282a7bf4500948cfd598fc67e6e63114b26dd9
else
  git clone --filter=blob:none --no-checkout https://github.com/Black00Z/Blacks-BlackBox.git third_party/Blacks-BlackBox
fi

git -C third_party/Blacks-BlackBox checkout --detach 40282a7bf4500948cfd598fc67e6e63114b26dd9
git -C third_party/Blacks-BlackBox reset --hard 40282a7bf4500948cfd598fc67e6e63114b26dd9
actual="$(git -C third_party/Blacks-BlackBox rev-parse HEAD)"
if [[ "$actual" != "40282a7bf4500948cfd598fc67e6e63114b26dd9" ]]; then
  echo "BlackBox source pin mismatch: $actual" >&2
  exit 1
fi

echo "Checked out pinned Blacks-BlackBox source: $actual"

# The upstream script uses the pre-AGP-9 Groovy method-call form. AGP 9 exposes
# aidlPackagedList as a LibraryExtension collection property instead.
python3 - <<'PY'
from pathlib import Path

build_file = Path("third_party/Blacks-BlackBox/Bcore/build.gradle")
source = build_file.read_text()
replacements = {
    '    aidlPackagedList "android/app/IServiceConnection.aidl"':
        '    aidlPackagedList.add("android/app/IServiceConnection.aidl")',
    '    aidlPackagedList "android/accounts/IAccountManagerResponse.aidl"':
        '    aidlPackagedList.add("android/accounts/IAccountManagerResponse.aidl")',
}
for old, new in replacements.items():
    if old not in source:
        raise SystemExit(f"Expected upstream AGP compatibility line not found: {old}")
    source = source.replace(old, new)
build_file.write_text(source)
PY

mkdir -p blackbox-prototype/src/main/assets/third_party
cp third_party/Blacks-BlackBox/LICENSE \
  blackbox-prototype/src/main/assets/third_party/Blacks-BlackBox-LICENSE.txt
cp third_party/Blacks-BlackBox/README.md \
  blackbox-prototype/src/main/assets/third_party/Blacks-BlackBox-README.md
