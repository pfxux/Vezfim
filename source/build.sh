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

echo "== 1/8 clean build dir"
BUILD="build.$(date +%s)"
mkdir -p "$BUILD/gen" "$BUILD/classes" "$BUILD/dex" "$BUILD/res"
echo "BUILD=$BUILD"

echo "== 2/8 aapt2 compile"
"$BT/aapt2" compile --dir res -o build/res.zip

echo "== 3/8 aapt2 link"
"$BT/aapt2" link \
  -o build/base.apk \
  -I "$PLATFORM" \
  --manifest AndroidManifest.xml \
  --java build/gen \
  --min-sdk-version 26 \
  --target-sdk-version 34 \
  --version-code 1 \
  --version-name 0.0.1 \
  build/res.zip

echo "== 4/8 javac"
find src build/gen -name "*.java" > build/sources.txt
javac -encoding UTF-8 -source 11 -target 11 -nowarn \
  -classpath "$PLATFORM" \
  -d build/classes \
  @build/sources.txt 2> build/javac.log || { tail -60 build/javac.log; exit 1; }

echo "== 5/8 d8"
find build/classes -name "*.class" > build/classes.txt
"$BT/d8" --release --min-api 26 --lib "$PLATFORM" \
  --output build/dex \
  @build/classes.txt

echo "== 6/8 package dex"
cp build/base.apk build/unsigned.apk
( cd build/dex && zip -q -X "$ROOT/build/unsigned.apk" classes.dex )

echo "== 7/8 zipalign"
"$BT/zipalign" -f -p 4 build/unsigned.apk build/aligned.apk

echo "== 8/8 sign"
KS="$ROOT/keys/vezfim.jks"
if [ ! -f "$KS" ]; then
  mkdir -p "$ROOT/keys"
  keytool -genkeypair -v -keystore "$KS" -storepass vezfim123 -keypass vezfim123 \
    -alias vezfim -keyalg RSA -keysize 2048 -validity 10000 \
    -dname "CN=Vezfim, OU=Vezfim, O=Vezfim, L=NA, ST=NA, C=CN" > build/keytool.log 2>&1
fi
"$BT/apksigner" sign --ks "$KS" --ks-pass pass:vezfim123 \
  --key-pass pass:vezfim123 --ks-key-alias vezfim \
  --out "$OUT_DIR/Vezfim-0.0.1.apk" build/aligned.apk

"$BT/apksigner" verify --print-certs "$OUT_DIR/Vezfim-0.0.1.apk" | head -5
echo "== DONE"
ls -lh "$OUT_DIR/Vezfim-0.0.1.apk"
