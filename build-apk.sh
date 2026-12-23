#!/bin/bash
# Build manual do APK (sem Gradle): aapt2 + javac + d8 + zipalign + apksigner.
# Requer: JDK 17 e Android SDK (build-tools 34, platform android-34).
# Variáveis: JAVA_HOME, ANDROID_HOME (padrões abaixo apontam para ~/workspace/tools).
set -euo pipefail
cd "$(dirname "$0")"

JAVA_HOME="${JAVA_HOME:-$HOME/workspace/tools/jdk}"
ANDROID_HOME="${ANDROID_HOME:-$HOME/workspace/tools/android-sdk}"
BT="$ANDROID_HOME/build-tools/34.0.0"
ANDROID_JAR="$ANDROID_HOME/platforms/android-34/android.jar"
export JAVA_HOME
export PATH="$JAVA_HOME/bin:$PATH"

APP=app/src/main
BUILD=build
rm -rf "$BUILD"
mkdir -p "$BUILD/gen" "$BUILD/classes" "$BUILD/dex" "$BUILD/apk/lib/arm64-v8a"

echo "== aapt2 compile/link =="
"$BT/aapt2" compile --dir "$APP/res" -o "$BUILD/res.zip"
"$BT/aapt2" link -o "$BUILD/base.apk" \
  -I "$ANDROID_JAR" \
  --manifest "$APP/AndroidManifest.xml" \
  --java "$BUILD/gen" \
  "$BUILD/res.zip"

echo "== javac =="
find "$APP/java" "$BUILD/gen" -name '*.java' > "$BUILD/sources.txt"
"$JAVA_HOME/bin/javac" -encoding UTF-8 -source 8 -target 8 \
  -bootclasspath "$ANDROID_JAR" \
  -d "$BUILD/classes" @"$BUILD/sources.txt" 2>/dev/null || \
"$JAVA_HOME/bin/javac" -encoding UTF-8 --release 8 \
  -classpath "$ANDROID_JAR" \
  -d "$BUILD/classes" @"$BUILD/sources.txt"

echo "== d8 =="
"$BT/d8" --lib "$ANDROID_JAR" --min-api 26 \
  --output "$BUILD/dex" $(find "$BUILD/classes" -name '*.class')

echo "== montar APK =="
cp "$BUILD/base.apk" "$BUILD/unsigned.apk"
cd "$BUILD/dex" && zip -q ../unsigned.apk classes.dex && cd ../..
if [ -f "$APP/jniLibs/arm64-v8a/libxmrig.so" ]; then
  mkdir -p "$BUILD/apk/lib/arm64-v8a"
  cp "$APP/jniLibs/arm64-v8a/libxmrig.so" "$BUILD/apk/lib/arm64-v8a/"
  cd "$BUILD/apk" && zip -q -0 ../unsigned.apk lib/arm64-v8a/libxmrig.so && cd ../..
  echo "libxmrig.so incluído ($(stat -c%s "$APP/jniLibs/arm64-v8a/libxmrig.so") bytes)"
else
  echo "AVISO: libxmrig.so ausente — APK sem binário do minerador."
fi

echo "== zipalign + assinatura (debug) =="
"$BT/zipalign" -f -p 4 "$BUILD/unsigned.apk" "$BUILD/aligned.apk"
KEYSTORE="${KEYSTORE:-$HOME/workspace/tools/debug.keystore}"
if [ ! -f "$KEYSTORE" ]; then
  "$JAVA_HOME/bin/keytool" -genkeypair -keystore "$KEYSTORE" \
    -storepass android -keypass android -alias androiddebugkey \
    -keyalg RSA -keysize 2048 -validity 10000 \
    -dname "CN=Android Debug,O=Android,C=US" >/dev/null 2>&1
fi
"$BT/apksigner" sign --ks "$KEYSTORE" --ks-pass pass:android \
  --ks-key-alias androiddebugkey --key-pass pass:android \
  --out zecnero-miner.apk "$BUILD/aligned.apk"

"$BT/apksigner" verify --verbose zecnero-miner.apk | head -5
ls -lh zecnero-miner.apk
echo "OK: $(pwd)/zecnero-miner.apk"
