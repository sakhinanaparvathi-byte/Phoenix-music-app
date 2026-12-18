#!/usr/bin/env bash
set -euo pipefail

APP_ID="com.phoenix.musicplayer"
LAUNCH_ACTIVITY="com.phoenix.musicplayer/com.example.MainActivity"
ROOT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"

echo "=== PHOENIX USB Installer ==="

# 1. Locate existing APK or build it via Gradle
APK_PATH=""
if [[ -f "$ROOT_DIR/.build-outputs/app-debug.apk" ]]; then
  APK_PATH="$ROOT_DIR/.build-outputs/app-debug.apk"
elif [[ -f "$ROOT_DIR/app/build/outputs/apk/debug/app-debug.apk" ]]; then
  APK_PATH="$ROOT_DIR/app/build/outputs/apk/debug/app-debug.apk"
else
  echo "No pre-built APK found. Building debug APK with Gradle..."
  if [[ -x "$ROOT_DIR/gradlew" ]]; then
    (cd "$ROOT_DIR" && ./gradlew :app:assembleDebug)
  else
    echo "ERROR: gradlew not found. Open this project in Android Studio and run Build > Build APK(s)."
    exit 1
  fi
  APK_PATH="$ROOT_DIR/app/build/outputs/apk/debug/app-debug.apk"
fi

if [[ ! -f "$APK_PATH" ]]; then
  echo "ERROR: Expected APK not found at: $APK_PATH"
  exit 1
fi
echo "Using APK: $APK_PATH"

# 2. Check adb availability
if ! command -v adb >/dev/null 2>&1; then
  echo ""
  echo "ERROR: 'adb' (Android Platform Tools) is not installed or not in PATH."
  echo "Either:"
  echo "  1) Copy '$APK_PATH' to your phone's Download folder via USB (File Transfer mode) and tap it to install."
  echo "  2) Install Android Platform Tools (https://developer.android.com/tools/releases/platform-tools) and re-run this script."
  exit 1
fi

# 3. Check connected USB device
DEVICE_SERIAL="$(adb devices | awk 'NR>1 && $2=="device" {print $1; exit}')"
if [[ -z "$DEVICE_SERIAL" ]]; then
  echo ""
  echo "ERROR: No authorized Android device detected over USB."
  echo "On your Android 12 phone:"
  echo "  1) Settings > About phone > tap 'Build number' 7 times"
  echo "  2) Settings > System > Developer options > enable 'USB debugging'"
  echo "  3) Connect with a USB data cable and tap 'Allow' on the prompt."
  exit 1
fi

echo "Installing PHOENIX onto $DEVICE_SERIAL..."
adb -s "$DEVICE_SERIAL" install -r "$APK_PATH"

echo "Launching PHOENIX..."
adb -s "$DEVICE_SERIAL" shell am start -n "$LAUNCH_ACTIVITY" >/dev/null 2>&1 || true

echo "Done! PHOENIX ($APP_ID) is installed on your phone."
