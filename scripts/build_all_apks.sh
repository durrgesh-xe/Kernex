#!/usr/bin/env bash
set -euo pipefail

# -----------------------------------------------------------------------------
# Kernex APK Build & Output Packager
# Builds universal ARM (arm64-v8a + armeabi-v7a) or ARM64-only (--arm64-only).
# -----------------------------------------------------------------------------

SCRIPT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"
ROOT_DIR="$(cd "${SCRIPT_DIR}/.." && pwd)"
OUTPUT_DIR="${ROOT_DIR}/output"

MODE="debug"
ABI="arm64"
ARM64_ONLY=""
CHROOT=""
for arg in "$@"; do
    case "$arg" in
        --release|-r) MODE="release" ;;
        --x86_64) ABI="x86_64" ;;
        --arm64-only) ARM64_ONLY="true" ;;
        --chroot) CHROOT="true" ;;
    esac
done

SUFFIX=""
ARCHIVE="kernex"
BRIDGE_ARCH="arm64"
GRADLE_ARGS=(-Pabi="${ABI}" -Pnetcap=bundle)
if [[ "${ABI}" == "x86_64" ]]; then
    SUFFIX="-x86_64"
    ARCHIVE="kernex-x86_64"
    BRIDGE_ARCH="amd64"
elif [[ "${CHROOT}" == "true" ]]; then
    SUFFIX="-chroot"
    ARCHIVE="kernex-chroot"
    GRADLE_ARGS+=(-Pchroot=true)
elif [[ "${ARM64_ONLY}" == "true" ]]; then
    SUFFIX="-arm64"
    ARCHIVE="kernex-arm64"
    GRADLE_ARGS+=(-Parm64Only=true)
fi

VERSION_NAME=$(python3 "${SCRIPT_DIR}/release_version.py" name "${ROOT_DIR}/version.json")
mkdir -p "${OUTPUT_DIR}"

APKS_SRC="${ROOT_DIR}/app/build/outputs/apk"
if [[ "${MODE}" == "release" ]]; then
    "${ROOT_DIR}/gradlew" -p "${ROOT_DIR}" :app:assembleRelease "${GRADLE_ARGS[@]}"
    cp "${APKS_SRC}/release/${ARCHIVE}-release.apk" "${OUTPUT_DIR}/Kernex-${VERSION_NAME}${SUFFIX}.apk"
else
    "${ROOT_DIR}/gradlew" -p "${ROOT_DIR}" :app:assembleDebug "${GRADLE_ARGS[@]}"
    cp "${APKS_SRC}/debug/${ARCHIVE}-debug.apk" "${OUTPUT_DIR}/Kernex-${VERSION_NAME}${SUFFIX}-debug.apk"
fi

ls -lh "${OUTPUT_DIR}"/* 2>/dev/null || true
