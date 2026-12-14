#!/usr/bin/env bash
# 在本机无界面模拟器上运行设备测试，避免向真机安装 APK 时需要用户确认。
set -euo pipefail

ROOT="$(cd "$(dirname "$0")/.." && pwd)"
SDK="${ANDROID_HOME:-$HOME/Library/Android/sdk}"
ADB="$SDK/platform-tools/adb"
EMULATOR="$SDK/emulator/emulator"
AVD="${AVD_NAME:-gallery_api37}"
SERIAL="${ANDROID_SERIAL:-emulator-5554}"
JBR="${ANDROID_STUDIO_JBR:-/Applications/Android Studio.app/Contents/jbr/Contents/Home}"

if ! "$ADB" devices | grep -qE "^${SERIAL}[[:space:]]+device"; then
  echo "启动模拟器 $AVD ..."
  "$EMULATOR" -avd "$AVD" -no-window -no-audio -no-snapshot-save \
    -gpu swiftshader_indirect >/dev/null 2>&1 &
  for _ in $(seq 1 90); do
    if "$ADB" -s "$SERIAL" shell getprop sys.boot_completed 2>/dev/null | grep -q 1; then
      break
    fi
    sleep 2
  done
fi

# 清掉模拟器上签名不同的旧包（只影响模拟器，不碰真机）。
"$ADB" -s "$SERIAL" uninstall io.github.shaoxianshi.gallery >/dev/null 2>&1 || true
"$ADB" -s "$SERIAL" uninstall io.github.shaoxianshi.gallery.test >/dev/null 2>&1 || true

cd "$ROOT"
ANDROID_SERIAL="$SERIAL" JAVA_HOME="$JBR" ./gradlew connectedDebugAndroidTest --no-daemon "$@"
