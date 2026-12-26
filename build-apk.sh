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

echo "== zipalign + assinatura =="
"$BT/zipalign" -f -p 4 "$BUILD/unsigned.apk" "$BUILD/aligned.apk"
# Assinatura de release (desde a v1.6): defina RELEASE_KEYSTORE,
# RELEASE_KEY_ALIAS, RELEASE_KEYSTORE_PASS e RELEASE_KEY_PASS no
# ambiente. A chave fica FORA do repositório — nunca suba .jks/.keystore
# nem senhas para o GitHub. Sem essas variáveis, assina com a chave de
# debug local (só para teste; o Android recusa atualizar um APK de
# release com um de debug e vice-versa).
if [ -n "${RELEASE_KEYSTORE:-}" ]; then
  : "${RELEASE_KEY_ALIAS:?defina RELEASE_KEY_ALIAS}"
  : "${RELEASE_KEYSTORE_PASS:?defina RELEASE_KEYSTORE_PASS}"
  : "${RELEASE_KEY_PASS:?defina RELEASE_KEY_PASS}"
  "$BT/apksigner" sign --ks "$RELEASE_KEYSTORE" \
    --ks-pass "pass:$RELEASE_KEYSTORE_PASS" \
    --ks-key-alias "$RELEASE_KEY_ALIAS" \
    --key-pass "pass:$RELEASE_KEY_PASS" \
    --out zecnero-miner.apk "$BUILD/aligned.apk"
  echo "assinado com a chave de release ($RELEASE_KEY_ALIAS)"
else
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
  echo "AVISO: assinado com chave DEBUG (defina RELEASE_KEYSTORE para release)"
fi

"$BT/apksigner" verify --verbose zecnero-miner.apk | head -5
ls -lh zecnero-miner.apk
echo "OK: $(pwd)/zecnero-miner.apk"
