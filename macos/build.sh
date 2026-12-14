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
swiftc -swift-version 5 -Osize -whole-module-optimization -target "$(uname -m)-apple-macos13.0" \
  macos/{Profile,Audio,Views,main}.swift -o "$bundle/Contents/MacOS/DukeMemory"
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
