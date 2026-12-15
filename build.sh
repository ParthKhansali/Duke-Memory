#!/usr/bin/env bash
# Minimal SDK build. No network access, wrapper downloads or runtime libraries.
set -euo pipefail
export TZ=UTC
cd "$(dirname "$0")"
if [[ -n "${JAVA_HOME:-}" ]]; then export PATH="$JAVA_HOME/bin:$PATH"; fi
mkdir -p build
out=$(mktemp -d "$PWD/build/job.XXXXXX")
src=app/src/main
java_dir=java/local/duke/memory
javac --release 11 -d "$out" "$src/$java_dir/Rule.java" "app/src/test/$java_dir/Test.java"
java -ea -cp "$out" local.duke.memory.Test
if [[ "${1:-}" = test ]]; then exit 0; fi
sdk="${ANDROID_HOME:-${ANDROID_SDK_ROOT:-$HOME/Library/Android/sdk}}"
export PATH="$sdk/build-tools/36.0.0:$PATH"
api="$sdk/platforms/android-36/android.jar"
[[ -r "$api" ]] || { echo "Set ANDROID_HOME and install platform 36 and Build Tools 36.0.0"; exit 1; }
mkdir -p "$out/classes" "$out/dex"
aapt2 compile --dir "$src/res" -o "$out/res.zip"
aapt2 link -I "$api" --manifest "$src/AndroidManifest.xml" --java "$out" "$out/res.zip" -o "$out/raw.apk"
javac --release 11 -encoding UTF-8 -classpath "$api" -d "$out/classes" "$src/$java_dir/"*.java "$out/local/duke/memory/R.java"
d8 --min-api 33 --lib "$api" --output "$out/dex" "$out"/classes/local/duke/memory/*.class
(cd "$out/dex" && touch -t 200001010000 classes.dex && zip -Xq ../raw.apk classes.dex)
zipalign -f 4 "$out/raw.apk" "$out/aligned.apk"
if [[ -n "${DUKE_KEYSTORE:-}" ]]; then
  : "${DUKE_PASS_FILE:?Provide a password file outside this checkout}"
  key=$DUKE_KEYSTORE
  password="file:$DUKE_PASS_FILE"
else
  key=build/debug.p12
  password=pass:android
  if [[ ! -f "$key" ]]; then
    keytool -genkeypair -keystore "$key" -storepass android -keyalg RSA -keysize 2048 -validity 10000 -alias debug -dname 'CN=Local debug'
  fi
fi
apksigner sign --ks "$key" --ks-pass "$password" --out "$out/Duke-Memory.apk" "$out/aligned.apk"
apksigner verify --print-certs "$out/Duke-Memory.apk"
./app/check-permissions.sh "$out/Duke-Memory.apk"
cp "$out/Duke-Memory.apk" build/Duke-Memory.apk
