#!/bin/bash
set -euo pipefail
cd "$(dirname "$0")/.."
mode=${1:-build}
identity=${DUKE_SIGN_IDENTITY:--}
output=build
case "$mode" in
  test|build|install|release) ;;
  notarize)
    if [[ "$identity" != "Developer ID Application: "* || -z "${DUKE_NOTARY_PROFILE:-}" ]]; then
      echo "Set DUKE_SIGN_IDENTITY to a Developer ID Application name and DUKE_NOTARY_PROFILE to a Keychain profile. See macos/README.md." >&2
      exit 1
    fi
    if ! security find-identity -v -p codesigning | grep -F "\"$identity\"" >/dev/null; then
      echo "No matching Developer ID Application identity with a private key in Keychain." >&2
      exit 1
    fi
    xcrun --find notarytool >/dev/null
    xcrun --find stapler >/dev/null
    output=build/notarized
    ;;
  *) echo "Usage: $0 [test|build|install|release|notarize]" >&2; exit 2 ;;
esac
mkdir -p build
temp=$(mktemp -d "$PWD/build/mac.XXXXXX")
trap 'rm -rf "$temp"' EXIT
swiftc -swift-version 5 macos/Profile.swift macos/Tests/main.swift -o "$temp/test"
"$temp/test"
if [[ "$mode" == test ]]; then exit 0; fi
bundle="$temp/Duke Memory.app"
mkdir -p "$bundle/Contents/MacOS" "$bundle/Contents/Resources" "$temp/Duke.iconset"
cp macos/Info.plist "$bundle/Contents/"
cp docs/icon.png "$bundle/Contents/Resources/Duke.png"
swift macos/Icon.swift "$temp/Duke.iconset"
iconutil -c icns -o "$bundle/Contents/Resources/Duke.icns" "$temp/Duke.iconset"
# A translated Terminal reports x86_64 even on Apple silicon. Keep local
# installs native, and always produce ARM64 for the public release.
arch=$(uname -m)
if [[ "$mode" == release || "$mode" == notarize || "$(sysctl -n hw.optional.arm64 2>/dev/null || true)" == 1 ]]; then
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
if [[ "$mode" == notarize ]]; then
  codesign --force --options runtime --timestamp --sign "$identity" "$bundle"
else
  codesign --force --sign "$identity" "$bundle"
fi
codesign --verify --strict "$bundle"
name=Duke-Memory-macOS.zip
if [[ "$mode" == notarize ]]; then
  signature=$(codesign -dv --verbose=4 "$bundle" 2>&1)
  if ! grep -Fxq "Authority=$identity" <<<"$signature" ||
     ! grep -q '^Timestamp=' <<<"$signature" || ! grep -q '(runtime)' <<<"$signature"; then
    echo "Expected Developer ID, hardened runtime and a secure timestamp. Nothing submitted." >&2
    exit 1
  fi
  ditto -c -k --keepParent "$bundle" "$temp/submission.zip"
  result="$temp/result.json"
  xcrun notarytool submit "$temp/submission.zip" --keychain-profile "$DUKE_NOTARY_PROFILE" \
    --wait --output-format json > "$result"
  id=$(plutil -extract id raw -o - "$result")
  status=$(plutil -extract status raw -o - "$result")
  echo "Apple submission $id returned $status"
  if [[ "$status" != Accepted ]]; then
    echo "Check xcrun notarytool log $id with the same Keychain profile." >&2
    exit 1
  fi
  xcrun stapler staple "$bundle"
fi
# A ticket attaches to the .app. Check the exact archive users will extract.
ditto -c -k --keepParent "$bundle" "$temp/$name"
if [[ "$mode" == notarize ]]; then
  ditto -x -k "$temp/$name" "$temp/check"
  extracted="$temp/check/Duke Memory.app"
  codesign --verify --strict "$extracted"
  xcrun stapler validate "$extracted"
  spctl --assess --type execute --verbose=4 "$extracted"
  if command -v syspolicy_check >/dev/null; then
    syspolicy_check distribution "$extracted"
  fi
fi
(cd "$temp" && shasum -a 256 "$name" > "$name.sha256")
mkdir -p "$output"
mv "$temp/$name" "$temp/$name.sha256" "$output/"
echo "Built $output/$name"
if [[ "$mode" == install ]]; then
  destination="$HOME/Applications"
  mkdir -p "$destination"
  if [[ -e "$destination/Duke Memory.app" || -e "/Applications/Duke Memory.app" ]]; then
    echo "Duke Memory is already installed. Quit and archive the previous version before upgrading."
    exit 1
  fi
  mv "$bundle" "$destination/"
  open "$destination/Duke Memory.app"
fi
