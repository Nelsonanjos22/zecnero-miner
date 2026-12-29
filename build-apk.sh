#!/bin/bash
# Build manual do APK (sem Gradle): aapt2 + javac + d8 + zipalign + apksigner.
# Requer: JDK 17 e Android SDK (build-tools 34, platform android-34).
# Variáveis: JAVA_HOME, ANDROID_HOME (padrões abaixo apontam para ~/workspace/tools).
#
# Uso:
#   ./build-apk.sh --debug     APK de teste, chave de debug, nome distinto
#   ./build-apk.sh --unsigned  APK de publicação SEM assinatura, para o
#                              dono assinar no celular. Exige libxmrig.so
#                              e LIBXMRIG_SHA256. Não pede chave.
#   ./build-apk.sh --release   APK de publicação assinado; falha se faltar
#                              chave, senha, libxmrig.so ou LIBXMRIG_SHA256.
#                              Nunca cai no modo debug.
set -euo pipefail
cd "$(dirname "$0")"

MODE=""
for arg in "$@"; do
  case "$arg" in
    --release) MODE=release ;;
    --unsigned) MODE=unsigned ;;
    --debug) MODE=debug ;;
    -h|--help)
      echo "Uso: $0 --release | --unsigned | --debug"
      exit 0
      ;;
    *)
      echo "ERRO: argumento desconhecido: $arg" >&2
      echo "Uso: $0 --release | --unsigned | --debug" >&2
      exit 1
      ;;
  esac
done

if [ -z "$MODE" ]; then
  echo "ERRO: informe --release, --unsigned ou --debug." >&2
  echo "  --release   exige RELEASE_KEYSTORE, RELEASE_KEY_ALIAS," >&2
  echo "              RELEASE_KEYSTORE_PASS, RELEASE_KEY_PASS," >&2
  echo "              LIBXMRIG_SHA256 e libxmrig.so." >&2
  echo "  --unsigned  exige LIBXMRIG_SHA256 e libxmrig.so;" >&2
  echo "              gera APK alinhado sem assinatura." >&2
  echo "  --debug     assina com a chave de debug local (somente teste)." >&2
  exit 1
fi

JAVA_HOME="${JAVA_HOME:-$HOME/workspace/tools/jdk}"
ANDROID_HOME="${ANDROID_HOME:-$HOME/workspace/tools/android-sdk}"
BT="$ANDROID_HOME/build-tools/34.0.0"
ANDROID_JAR="$ANDROID_HOME/platforms/android-34/android.jar"
export JAVA_HOME
export PATH="$JAVA_HOME/bin:$PATH"

VERSION_NAME="1.6.1"
RELEASE_APK="zecnero-miner-v${VERSION_NAME}.apk"
UNSIGNED_APK="zecnero-miner-v${VERSION_NAME}-unsigned.apk"
DEBUG_APK="zecnero-miner-v${VERSION_NAME}-debug.apk"
LIBXMRIG="app/src/main/jniLibs/arm64-v8a/libxmrig.so"

require_libxmrig() {
  if [ -z "${LIBXMRIG_SHA256:-}" ]; then
    echo "ERRO: modo --$MODE exige a variável LIBXMRIG_SHA256." >&2
    exit 1
  fi
  if [ ! -f "$LIBXMRIG" ]; then
    echo "ERRO: modo --$MODE exige $LIBXMRIG (binário do minerador)." >&2
    exit 1
  fi
  actual_lib_sha="$(sha256sum "$LIBXMRIG" | awk '{print $1}')"
  expected_lib_sha="$(printf '%s' "$LIBXMRIG_SHA256" | tr 'A-F' 'a-f' | tr -d '[:space:]')"
  if [ -z "$expected_lib_sha" ]; then
    echo "ERRO: modo --$MODE exige a variável LIBXMRIG_SHA256." >&2
    exit 1
  fi
  if [ "$actual_lib_sha" != "$expected_lib_sha" ]; then
    echo "ERRO: SHA-256 de libxmrig.so não confere." >&2
    echo "  esperado: $expected_lib_sha" >&2
    echo "  obtido:   $actual_lib_sha" >&2
    exit 1
  fi
  echo "libxmrig.so SHA-256 conferido: $actual_lib_sha"
}

if [ "$MODE" = "release" ]; then
  missing=0
  for var in RELEASE_KEYSTORE RELEASE_KEY_ALIAS RELEASE_KEYSTORE_PASS RELEASE_KEY_PASS LIBXMRIG_SHA256; do
    if [ -z "${!var:-}" ]; then
      echo "ERRO: modo --release exige a variável $var." >&2
      missing=1
    fi
  done
  if [ "$missing" -ne 0 ]; then
    echo "O build de release NÃO cai na chave de debug. Defina as variáveis de assinatura e LIBXMRIG_SHA256 e tente de novo." >&2
    exit 1
  fi
  if [ ! -f "$RELEASE_KEYSTORE" ]; then
    echo "ERRO: RELEASE_KEYSTORE não encontrado: $RELEASE_KEYSTORE" >&2
    exit 1
  fi
  require_libxmrig
  OUT_APK="$RELEASE_APK"
elif [ "$MODE" = "unsigned" ]; then
  require_libxmrig
  OUT_APK="$UNSIGNED_APK"
else
  OUT_APK="$DEBUG_APK"
fi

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
if [ -f "$LIBXMRIG" ]; then
  mkdir -p "$BUILD/apk/lib/arm64-v8a"
  cp "$LIBXMRIG" "$BUILD/apk/lib/arm64-v8a/"
  cd "$BUILD/apk" && zip -q -0 ../unsigned.apk lib/arm64-v8a/libxmrig.so && cd ../..
  echo "libxmrig.so incluído ($(stat -c%s "$LIBXMRIG") bytes)"
else
  echo "AVISO: libxmrig.so ausente — APK de debug sem binário do minerador."
fi

echo "== zipalign =="
"$BT/zipalign" -f -p 4 "$BUILD/unsigned.apk" "$BUILD/aligned.apk"
# Assinatura de release: defina RELEASE_KEYSTORE, RELEASE_KEY_ALIAS,
# RELEASE_KEYSTORE_PASS e RELEASE_KEY_PASS no ambiente. A chave fica
# FORA do repositório — nunca suba .jks/.keystore nem senhas para o
# GitHub. As senhas vão ao apksigner via env:, não na linha de comando.
# --unsigned para depois do zipalign: o dono assina o APK no celular.
if [ "$MODE" = "unsigned" ]; then
  cp "$BUILD/aligned.apk" "$OUT_APK"
  echo "APK alinhado e NÃO assinado: $OUT_APK"
  echo "Assine este arquivo com a chave de release do projeto. Este script não lê chave nenhuma no modo --unsigned."
elif [ "$MODE" = "release" ]; then
  "$BT/apksigner" sign --ks "$RELEASE_KEYSTORE" \
    --ks-pass "env:RELEASE_KEYSTORE_PASS" \
    --ks-key-alias "$RELEASE_KEY_ALIAS" \
    --key-pass "env:RELEASE_KEY_PASS" \
    --out "$OUT_APK" "$BUILD/aligned.apk"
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
    --out "$OUT_APK" "$BUILD/aligned.apk"
  echo "AVISO: assinado com chave DEBUG — não publique este APK."
fi

if [ "$MODE" != "unsigned" ]; then
  echo "== verificar assinatura =="
  "$BT/apksigner" verify --verbose --print-certs "$OUT_APK"
  CERT_SHA256="$("$BT/apksigner" verify --print-certs "$OUT_APK" \
    | awk -F': ' '/SHA-256 digest:/ {print $2; exit}')"
  if [ -z "$CERT_SHA256" ]; then
    echo "ERRO: não foi possível ler a impressão digital SHA-256 do certificado." >&2
    exit 1
  fi
  echo "Certificado SHA-256: $CERT_SHA256"
  if [ "$MODE" = "release" ] && [ -n "${RELEASE_CERT_SHA256:-}" ]; then
    expected_cert="$(printf '%s' "$RELEASE_CERT_SHA256" | tr 'A-F' 'a-f' | tr -d '[:space:]:')"
    actual_cert="$(printf '%s' "$CERT_SHA256" | tr 'A-F' 'a-f' | tr -d '[:space:]:')"
    if [ "$actual_cert" != "$expected_cert" ]; then
      echo "ERRO: impressão digital do certificado de release não confere." >&2
      echo "  esperado: $expected_cert" >&2
      echo "  obtido:   $actual_cert" >&2
      exit 1
    fi
    echo "Impressão digital do certificado de release conferida."
  fi
fi

if [ "$MODE" = "release" ] || [ "$MODE" = "unsigned" ]; then
  sha256sum "$OUT_APK" | tee "${OUT_APK}.sha256"
  echo "SHA-256 gravado em ${OUT_APK}.sha256"
fi

ls -lh "$OUT_APK"
echo "OK: $(pwd)/$OUT_APK"
