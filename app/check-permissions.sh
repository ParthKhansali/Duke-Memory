#!/usr/bin/env bash
set -euo pipefail
sdk="${ANDROID_HOME:-${ANDROID_SDK_ROOT:-$HOME/Library/Android/sdk}}"
export LC_ALL=C
# Check the packaged manifest before publication, including sdk-specific entries.
"$sdk/build-tools/36.0.0/aapt" dump permissions "${1:?Provide the APK path}" |
  awk -F"'" '/^uses-permission/ {print $2}' |
  sort | diff -u "$(dirname "$0")/permissions.txt" -
echo "Verified Android permission list"
