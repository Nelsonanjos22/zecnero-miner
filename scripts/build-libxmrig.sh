#!/bin/bash
# Cross-compile libxmrig.so (Android arm64) from a pinned xmrig-zecnero commit.
# Static libuv + OpenSSL, hwloc off, TLS on, donate default 0.
#
# The published v1.6 binary was built from:
#   xmrig-zecnero 4b7e89dffcbd8a28c22aeee35fd18308784f2c84
#   plus scripts/xmrig-zecnero-android-extra-libs.patch
#   NDK r26d, arm64-v8a, android-26, Release, WITH_HWLOC=OFF, WITH_TLS=ON,
#   OpenSSL 3.3.2, libuv 1.48.0.
#
# Required:
#   ANDROID_NDK_HOME  (or ANDROID_NDK_ROOT) pointing at Android NDK r26d
#
# Optional:
#   WORK_DIR   build tree (default: <repo>/build-libxmrig)
#   JOBS       parallel jobs (default: nproc)
#   OUT_SO     destination .so (default: app/src/main/jniLibs/arm64-v8a/libxmrig.so)
#
# Usage:
#   ANDROID_NDK_HOME=/path/to/android-ndk-r26d ./scripts/build-libxmrig.sh
set -euo pipefail

ROOT="$(cd "$(dirname "$0")/.." && pwd)"
cd "$ROOT"

# Pinned sources. Change these only together with README.md.
XMRIG_REPO="https://gitlab.com/zecnero/xmrig-zecnero.git"
XMRIG_COMMIT="4b7e89dffcbd8a28c22aeee35fd18308784f2c84"
XMRIG_PATCH="$ROOT/scripts/xmrig-zecnero-android-extra-libs.patch"
LIBUV_REPO="https://github.com/libuv/libuv.git"
LIBUV_TAG="v1.48.0"
LIBUV_COMMIT="e9f29cb984231524e3931aa0ae2c5dae1a32884e"
OPENSSL_REPO="https://github.com/openssl/openssl.git"
OPENSSL_TAG="openssl-3.3.2"
OPENSSL_COMMIT="fb7fab9fa6f4869eaa8fbb97e0d593159f03ffe4"

ABI="arm64-v8a"
ANDROID_PLATFORM="android-26"
ANDROID_API="26"
NDK_RELEASE="r26d"
NDK_REVISION="26.3.11579264"

# Keep this outside ./build: build-apk.sh deletes ./build on every APK run.
WORK_DIR="${WORK_DIR:-$ROOT/build-libxmrig}"
SRC_DIR="$WORK_DIR/src"
BUILD_DIR="$WORK_DIR/build"
PREFIX_DIR="$WORK_DIR/prefix"
JOBS="${JOBS:-$(getconf _NPROCESSORS_ONLN 2>/dev/null || echo 4)}"
OUT_SO="${OUT_SO:-$ROOT/app/src/main/jniLibs/arm64-v8a/libxmrig.so}"

NDK_DIR="${ANDROID_NDK_HOME:-${ANDROID_NDK_ROOT:-}}"
if [ -z "$NDK_DIR" ]; then
  echo "ERRO: defina ANDROID_NDK_HOME para o Android NDK $NDK_RELEASE." >&2
  exit 1
fi
if [ ! -f "$NDK_DIR/build/cmake/android.toolchain.cmake" ]; then
  echo "ERRO: ANDROID_NDK_HOME não parece um NDK: $NDK_DIR" >&2
  exit 1
fi
if [ ! -f "$NDK_DIR/source.properties" ]; then
  echo "ERRO: $NDK_DIR/source.properties ausente." >&2
  exit 1
fi
ndk_rev="$(awk -F' = ' '/Pkg.Revision/ {print $2}' "$NDK_DIR/source.properties")"
ndk_rel="$(awk -F' = ' '/Pkg.ReleaseName/ {print $2}' "$NDK_DIR/source.properties")"
if [ "$ndk_rev" != "$NDK_REVISION" ] || [ "$ndk_rel" != "$NDK_RELEASE" ]; then
  echo "ERRO: este script exige Android NDK $NDK_RELEASE ($NDK_REVISION)." >&2
  echo "  encontrado: ${ndk_rel:-?} (${ndk_rev:-?}) em $NDK_DIR" >&2
  exit 1
fi
if [ ! -f "$XMRIG_PATCH" ]; then
  echo "ERRO: patch ausente: $XMRIG_PATCH" >&2
  exit 1
fi

HOST_TAG="linux-x86_64"
LLVM_BIN="$NDK_DIR/toolchains/llvm/prebuilt/$HOST_TAG/bin"
TOOLCHAIN="$NDK_DIR/build/cmake/android.toolchain.cmake"
if [ ! -x "$LLVM_BIN/clang" ]; then
  echo "ERRO: toolchain LLVM do NDK não encontrada em $LLVM_BIN" >&2
  exit 1
fi

for cmd in git cmake ninja make perl python3 sha256sum; do
  command -v "$cmd" >/dev/null || { echo "ERRO: comando necessário ausente: $cmd" >&2; exit 1; }
done

echo "== pins =="
echo "xmrig-zecnero  $XMRIG_COMMIT"
echo "patch          $XMRIG_PATCH"
echo "libuv          $LIBUV_TAG ($LIBUV_COMMIT)"
echo "OpenSSL        $OPENSSL_TAG ($OPENSSL_COMMIT)"
echo "NDK            $NDK_RELEASE ($NDK_REVISION)"
echo "ABI / API      $ABI / $ANDROID_API"
echo "jobs           $JOBS"

mkdir -p "$SRC_DIR" "$BUILD_DIR" "$PREFIX_DIR" "$(dirname "$OUT_SO")"

clone_pin() {
  local repo="$1" ref="$2" dir="$3" expect="$4"
  if [ ! -d "$dir/.git" ]; then
    git clone "$repo" "$dir"
  else
    git -C "$dir" fetch --tags origin
  fi
  git -C "$dir" reset --hard
  git -C "$dir" checkout --detach "$ref"
  local got
  got="$(git -C "$dir" rev-parse HEAD)"
  if [ -n "$expect" ] && [ "$got" != "$expect" ]; then
    echo "ERRO: $dir está em $got, esperado $expect" >&2
    exit 1
  fi
  echo "checked out $dir @ $got"
}

echo "== fetch sources =="
clone_pin "$XMRIG_REPO" "$XMRIG_COMMIT" "$SRC_DIR/xmrig-zecnero" "$XMRIG_COMMIT"
clone_pin "$LIBUV_REPO" "$LIBUV_TAG" "$SRC_DIR/libuv" "$LIBUV_COMMIT"
clone_pin "$OPENSSL_REPO" "$OPENSSL_TAG" "$SRC_DIR/openssl" "$OPENSSL_COMMIT"

echo "== apply Android EXTRA_LIBS patch =="
git -C "$SRC_DIR/xmrig-zecnero" apply --verbose "$XMRIG_PATCH"
if ! grep -q 'set(EXTRA_LIBS dl log)' "$SRC_DIR/xmrig-zecnero/CMakeLists.txt"; then
  echo "ERRO: o patch Android EXTRA_LIBS não ficou aplicado." >&2
  exit 1
fi

echo "== libuv $LIBUV_TAG =="
rm -rf "$BUILD_DIR/libuv" "$PREFIX_DIR/libuv"
cmake -G Ninja -S "$SRC_DIR/libuv" -B "$BUILD_DIR/libuv" \
  -DCMAKE_TOOLCHAIN_FILE="$TOOLCHAIN" \
  -DANDROID_ABI="$ABI" \
  -DANDROID_PLATFORM="$ANDROID_PLATFORM" \
  -DCMAKE_BUILD_TYPE=Release \
  -DCMAKE_INSTALL_PREFIX="$PREFIX_DIR/libuv" \
  -DCMAKE_INSTALL_LIBDIR=lib \
  -DBUILD_TESTING=OFF \
  -DLIBUV_BUILD_SHARED=OFF
cmake --build "$BUILD_DIR/libuv" --target install --parallel "$JOBS"
test -s "$PREFIX_DIR/libuv/lib/libuv.a"

echo "== OpenSSL $OPENSSL_TAG =="
rm -rf "$PREFIX_DIR/openssl"
mkdir -p "$PREFIX_DIR/openssl"
(
  cd "$SRC_DIR/openssl"
  export ANDROID_NDK_ROOT="$NDK_DIR"
  export ANDROID_NDK_HOME="$NDK_DIR"
  export PATH="$LLVM_BIN:$PATH"
  if [ -f Makefile ]; then
    make distclean >/dev/null
  fi
  perl Configure android-arm64 no-shared no-tests no-apps \
    --prefix="$PREFIX_DIR/openssl" \
    --openssldir="$PREFIX_DIR/openssl/ssl" \
    "-D__ANDROID_API__=${ANDROID_API}"
  make -j "$JOBS"
  make install_sw
)
test -s "$PREFIX_DIR/openssl/lib/libssl.a"
test -s "$PREFIX_DIR/openssl/lib/libcrypto.a"

echo "== xmrig-zecnero $XMRIG_COMMIT =="
rm -rf "$BUILD_DIR/xmrig"
cmake -G Ninja -S "$SRC_DIR/xmrig-zecnero" -B "$BUILD_DIR/xmrig" \
  -DCMAKE_TOOLCHAIN_FILE="$TOOLCHAIN" \
  -DANDROID_ABI="$ABI" \
  -DANDROID_PLATFORM="$ANDROID_PLATFORM" \
  -DANDROID_STL=c++_static \
  -DCMAKE_BUILD_TYPE=Release \
  -DWITH_HWLOC=OFF \
  -DWITH_TLS=ON \
  -DWITH_OPENCL=OFF \
  -DWITH_CUDA=OFF \
  -DWITH_HTTP=ON \
  -DBUILD_STATIC=OFF \
  -DXMRIG_DEPS="$PREFIX_DIR/openssl" \
  -DUV_INCLUDE_DIR="$PREFIX_DIR/libuv/include" \
  -DUV_LIBRARY="$PREFIX_DIR/libuv/lib/libuv.a" \
  -DOPENSSL_ROOT_DIR="$PREFIX_DIR/openssl" \
  -DOPENSSL_USE_STATIC_LIBS=TRUE \
  -DOPENSSL_INCLUDE_DIR="$PREFIX_DIR/openssl/include" \
  -DOPENSSL_SSL_LIBRARY="$PREFIX_DIR/openssl/lib/libssl.a" \
  -DOPENSSL_CRYPTO_LIBRARY="$PREFIX_DIR/openssl/lib/libcrypto.a"
cmake --build "$BUILD_DIR/xmrig" --parallel "$JOBS"

BUILT="$(find "$BUILD_DIR/xmrig" -type f \( -name xmrig-zecnero -o -name xmrig \) | head -n 1)"
if [ -z "$BUILT" ] || [ ! -s "$BUILT" ]; then
  echo "ERRO: o binário xmrig-zecnero não foi gerado." >&2
  exit 1
fi

STRIPPED="$BUILD_DIR/xmrig/libxmrig.so"
cp "$BUILT" "$STRIPPED"
"$LLVM_BIN/llvm-strip" --strip-unneeded "$STRIPPED"
cp "$STRIPPED" "$OUT_SO"
chmod 755 "$OUT_SO"

echo "== verify =="
file "$OUT_SO"
if ! grep -a -q "XMRig 6.26.0-zmr" "$OUT_SO"; then
  echo "ERRO: o binário não contém a versão XMRig 6.26.0-zmr." >&2
  exit 1
fi
if ! grep -a -q -- "--donate-level=N" "$OUT_SO"; then
  echo "ERRO: o binário não contém a opção --donate-level." >&2
  exit 1
fi
if ! grep -a -q "rx/zecnero2" "$OUT_SO"; then
  echo "ERRO: o binário não contém o algoritmo rx/zecnero2." >&2
  exit 1
fi
if ! grep -a -q -- "--tls-fingerprint" "$OUT_SO"; then
  echo "ERRO: o binário não contém --tls-fingerprint." >&2
  exit 1
fi

SHA="$(sha256sum "$OUT_SO" | awk '{print $1}')"
echo "libxmrig.so: $OUT_SO"
echo "SHA-256: $SHA"
echo "Published v1.6 SHA-256: 9c67cc175c6185e37f14684292d4db6e71702668f3d52bf6de31dc40dc393976"
if [ "$SHA" = "9c67cc175c6185e37f14684292d4db6e71702668f3d52bf6de31dc40dc393976" ]; then
  echo "Rebuild is byte-identical to the published v1.6 libxmrig.so."
else
  echo "Rebuild differs from the published v1.6 libxmrig.so (builds may not be bit-for-bit reproducible)."
fi
echo "OK"
