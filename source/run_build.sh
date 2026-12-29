#!/usr/bin/env bash
set -euo pipefail

ROOT="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"
cd "$ROOT"

export JAVA_HOME=/home/marvis/opt/jdk17
export PATH="$JAVA_HOME/bin:$PATH"
SDK=/home/marvis/opt/android-sdk
BT="$SDK/build-tools/34.0.0"
PLATFORM="$SDK/platforms/android-34/android.jar"
OUT_DIR="$ROOT/../output"
mkdir -p "$OUT_DIR"

BUILD="$ROOT/build.$(date +%s)"
mkdir -p "$BUILD/gen" "$BUILD/classes" "$BUILD/dex"
echo "BUILD_DIR=$BUILD"

echo "== 1/8 aapt2 compile"
"$BT/aapt2" compile --dir res -o "$BUILD/res.zip"

echo "== 2/8 aapt2 link"
"$BT/aapt2" link \
  -o "$BUILD/base.apk" \
  -I "$PLATFORM" \
  --manifest AndroidManifest.xml \
  --java "$BUILD/gen" \
  --min-sdk-version 26 \
  --target-sdk-version 34 \
  --version-code 2 \
  --version-name 0.0.2 \
  "$BUILD/res.zip"

echo "== 3/8 javac"
find src "$BUILD/gen" -name "*.java" > "$BUILD/sources.txt"
javac -encoding UTF-8 -source 11 -target 11 -nowarn \
  -classpath "$PLATFORM" \
  -d "$BUILD/classes" \
  @"$BUILD/sources.txt" 2> "$BUILD/javac.log" || { echo "JAVAC FAILED"; tail -60 "$BUILD/javac.log"; exit 1; }

echo "== 4/8 d8"
find "$BUILD/classes" -name "*.class" > "$BUILD/classlist.txt"
"$BT/d8" --release --min-api 26 --lib "$PLATFORM" \
  --output "$BUILD/dex" \
  @"$BUILD/classlist.txt"

echo "== 5/8 package dex"
cp "$BUILD/base.apk" "$BUILD/unsigned.apk"
( cd "$BUILD/dex" && zip -q -X "$BUILD/unsigned.apk" classes.dex )

echo "== 6/8 zipalign"
"$BT/zipalign" -f -p 4 "$BUILD/unsigned.apk" "$BUILD/aligned.apk"

echo "== 7/8 keystore"
KS="$ROOT/keys/vezfim.jks"
if [ ! -f "$KS" ]; then
  mkdir -p "$ROOT/keys"
  keytool -genkeypair -v -keystore "$KS" -storepass vezfim123 -keypass vezfim123 \
    -alias vezfim -keyalg RSA -keysize 2048 -validity 10000 \
    -dname "CN=Vezfim, OU=Vezfim, O=Vezfim, L=NA, ST=NA, C=CN" > "$BUILD/keytool.log" 2>&1
fi

echo "== 8/8 apksigner"
"$BT/apksigner" sign --ks "$KS" --ks-pass pass:vezfim123 \
  --key-pass pass:vezfim123 --ks-key-alias vezfim \
  --out "$OUT_DIR/Vezfim-0.0.2.apk" "$BUILD/aligned.apk"

"$BT/apksigner" verify --print-certs "$OUT_DIR/Vezfim-0.0.2.apk" | head -3
echo "== DONE"
ls -lh "$OUT_DIR/Vezfim-0.0.2.apk"
