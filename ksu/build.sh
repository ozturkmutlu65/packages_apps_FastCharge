#!/bin/sh
# Builds a KernelSU module zip from the release APK: ./ksu/build.sh
set -e
cd "$(dirname "$0")/.."
APK=$(ls app/build/outputs/apk/release/app-release*.apk 2>/dev/null | head -n1)
[ -n "$APK" ] && [ -f "$APK" ] || { echo "Önce derle: ./gradlew assembleRelease"; exit 1; }
OUT=build/ksu
rm -rf "$OUT"
mkdir -p "$OUT/system/system_ext/priv-app/FastCharge"
cp ksu/module.prop ksu/sepolicy.rule ksu/service.sh ksu/customize.sh "$OUT/"
cp "$APK" "$OUT/system/system_ext/priv-app/FastCharge/FastCharge.apk"
rm -f FastCharge-KernelSU.zip
(cd "$OUT" && zip -qr ../../FastCharge-KernelSU.zip .)
echo "Hazır: $(pwd)/FastCharge-KernelSU.zip"
