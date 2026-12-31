#!/usr/bin/env bash
set -euo pipefail

# Reproducible CPU-only Android ARM64 build of stable-diffusion.cpp.
# Network access is used only to fetch source at build time; the app runtime is offline.
ROOT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")/../../.." && pwd)"
WORK_DIR="${WORK_DIR:-$ROOT_DIR/.native-build}"
SOURCE_DIR="$WORK_DIR/stable-diffusion.cpp"
BUILD_DIR="$WORK_DIR/build-arm64"
UPSTREAM_COMMIT="400a53052b71177602590abfb33f8a39829d7d0a"
ANDROID_NDK_HOME="${ANDROID_NDK_HOME:-${ANDROID_HOME:-}/ndk/27.2.12479018}"

if [[ ! -f "$ANDROID_NDK_HOME/build/cmake/android.toolchain.cmake" ]]; then
  echo "Android NDK not found at $ANDROID_NDK_HOME" >&2
  exit 2
fi

mkdir -p "$WORK_DIR"
if [[ ! -d "$SOURCE_DIR/.git" ]]; then
  git clone https://github.com/leejet/stable-diffusion.cpp.git "$SOURCE_DIR"
fi
git -C "$SOURCE_DIR" fetch --depth 1 origin "$UPSTREAM_COMMIT"
git -C "$SOURCE_DIR" checkout --detach "$UPSTREAM_COMMIT"
git -C "$SOURCE_DIR" submodule update --init --depth 1 ggml

cmake -S "$SOURCE_DIR" -B "$BUILD_DIR" -G Ninja \
  -DCMAKE_TOOLCHAIN_FILE="$ANDROID_NDK_HOME/build/cmake/android.toolchain.cmake" \
  -DANDROID_ABI=arm64-v8a \
  -DANDROID_PLATFORM=android-26 \
  -DCMAKE_BUILD_TYPE=Release \
  -DSD_OPENCL=OFF \
  -DSD_WEBP=OFF \
  -DSD_WEBM=OFF \
  -DSD_OPENSSL=OFF \
  -DSD_BUILD_EXAMPLES=ON \
  -DSD_BUILD_SHARED_LIBS=OFF \
  -DGGML_OPENMP=OFF

cmake --build "$BUILD_DIR" --target sd-cli --parallel "${BUILD_JOBS:-2}"

OUTPUT_DIR="$ROOT_DIR/android/native/out/arm64-v8a"
mkdir -p "$OUTPUT_DIR"
cp "$BUILD_DIR/bin/sd-cli" "$OUTPUT_DIR/sd-cli"
"$ANDROID_NDK_HOME/toolchains/llvm/prebuilt/linux-x86_64/bin/llvm-strip" "$OUTPUT_DIR/sd-cli"

cp "$SOURCE_DIR/LICENSE" "$OUTPUT_DIR/LICENSE-stable-diffusion.cpp"
cp "$SOURCE_DIR/ggml/LICENSE" "$OUTPUT_DIR/LICENSE-ggml"
cp "$SOURCE_DIR/thirdparty/oniguruma/COPYING" "$OUTPUT_DIR/LICENSE-oniguruma" 2>/dev/null || true
cp "$SOURCE_DIR/thirdparty/utf8proc/LICENSE.md" "$OUTPUT_DIR/LICENSE-utf8proc" 2>/dev/null || true
sha256sum "$OUTPUT_DIR/sd-cli" > "$OUTPUT_DIR/SHA256SUMS"
file "$OUTPUT_DIR/sd-cli"
