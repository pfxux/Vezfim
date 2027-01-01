#!/usr/bin/env bash
set -euo pipefail

ROOT="$(cd "$(dirname "$0")" && pwd)"
SDK="${ANDROID_HOME:-${ANDROID_SDK_ROOT:-}}"
if [[ -z "$SDK" ]]; then
  echo "请设置 ANDROID_HOME 指向 Android SDK" >&2
  exit 1
fi
BT="$SDK/build-tools/34.0.0"
JAR="$SDK/platforms/android-34/android.jar"
BUILD="$ROOT/build"
rm -rf "$BUILD/gen" "$BUILD/classes" "$BUILD/dex"
mkdir -p "$BUILD/gen" "$BUILD/classes" "$BUILD/dex"
"$BT/aapt2" compile --dir "$ROOT/res" -o "$BUILD/compiled.zip"
"$BT/aapt2" link -o "$BUILD/unsigned.apk" --manifest "$ROOT/AndroidManifest.xml" \
  -I "$JAR" --java "$BUILD/gen" --min-sdk-version 26 --target-sdk-version 28 \
  -A "$ROOT/assets" -0 tgz "$BUILD/compiled.zip"
find "$ROOT/src" "$BUILD/gen" -name '*.java' > "$BUILD/sources.txt"
javac -source 8 -target 8 -encoding UTF-8 -cp "$JAR" -d "$BUILD/classes" @"$BUILD/sources.txt"
jar cf "$BUILD/classes.jar" -C "$BUILD/classes" .
"$BT/d8" --lib "$JAR" --min-api 26 --output "$BUILD/dex" "$BUILD/classes.jar"
cp "$BUILD/unsigned.apk" "$BUILD/app-unsigned.apk"
(cd "$BUILD/dex" && zip -q "$BUILD/app-unsigned.apk" classes.dex)
mkdir -p "$BUILD/lib"
cp -r "$ROOT/lib/arm64-v8a" "$BUILD/lib/"
(cd "$BUILD" && zip -qr app-unsigned.apk lib)
"$BT/zipalign" -f -p 4 "$BUILD/app-unsigned.apk" "$BUILD/app-aligned.apk"
if [[ -f "$ROOT/vezfim-release.keystore" ]]; then
  "$BT/apksigner" sign --ks "$ROOT/vezfim-release.keystore" --ks-key-alias vezfim \
    --ks-pass pass:vezfim2026 --key-pass pass:vezfim2026 --out "$ROOT/Vezfim_0.4.0.apk" "$BUILD/app-aligned.apk"
else
  cp "$BUILD/app-aligned.apk" "$ROOT/Vezfim_0.4.0.apk"
fi
"$BT/apksigner" verify --verbose "$ROOT/Vezfim_0.4.0.apk"
echo "Built: $ROOT/Vezfim_0.4.0.apk"
