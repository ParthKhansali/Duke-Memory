#!/bin/bash
set -euo pipefail
cd "$(dirname "$0")/.."
mkdir -p build
temp=$(mktemp -d "$PWD/build/mac.XXXXXX")
trap 'rm -rf "$temp"' EXIT
swiftc -swift-version 5 macos/Profile.swift macos/Tests/main.swift -o "$temp/test"
"$temp/test"
if [[ "${1:-}" == test ]]; then exit 0; fi
bundle="$temp/Duke Memory.app"
mkdir -p "$bundle/Contents/MacOS" "$bundle/Contents/Resources" "$temp/Duke.iconset"
cp macos/Info.plist "$bundle/Contents/"
cp docs/icon.png "$bundle/Contents/Resources/Duke.png"
swift macos/Icon.swift "$temp/Duke.iconset"
iconutil -c icns -o "$bundle/Contents/Resources/Duke.icns" "$temp/Duke.iconset"
# A translated Terminal reports x86_64 even on Apple silicon. Keep local
# installs native, and always produce ARM64 for the public release.
arch=$(uname -m)
if [[ "${1:-}" == release || "$(sysctl -n hw.optional.arm64 2>/dev/null || true)" == 1 ]]; then
  arch=arm64
fi
swiftc -swift-version 5 -Osize -whole-module-optimization -target "${arch}-apple-macos13.0" \
  macos/{Profile,Audio,Views,main}.swift -o "$bundle/Contents/MacOS/DukeMemory"
built_arch=$(lipo -archs "$bundle/Contents/MacOS/DukeMemory")
if [[ "$built_arch" != "$arch" ]]; then
  echo "Expected $arch executable, found $built_arch" >&2
  exit 1
fi
echo "Verified native $arch executable"
codesign --force --sign "${DUKE_SIGN_IDENTITY:--}" "$bundle"
codesign --verify --strict "$bundle"
ditto -c -k --keepParent "$bundle" "$temp/Duke-Memory-macOS.zip"
mv "$temp/Duke-Memory-macOS.zip" build/
echo "Built build/Duke-Memory-macOS.zip"
if [[ "${1:-}" == install ]]; then
  destination="$HOME/Applications"
  mkdir -p "$destination"
  if [[ -e "$destination/Duke Memory.app" || -e "/Applications/Duke Memory.app" ]]; then
    echo "Duke Memory is already installed. Quit and archive the previous version before upgrading."
    exit 1
  fi
  mv "$bundle" "$destination/"
  open "$destination/Duke Memory.app"
fi
