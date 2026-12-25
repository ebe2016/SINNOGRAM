#!/usr/bin/env bash
# File: tools/ui-check.sh
# Purpose: Runs the screen walk on the emulator of check-pr.yml and collects the pictures.
# What it does: Installs the app and its test, runs it in light and in dark, and pulls the PNG files into out/.
# Created: 2026-12-24 (SIN-A08, A099)
set -u
adb shell settings put global hide_error_dialogs 1
adb install -r -g app/build/outputs/apk/debug/app-debug.apk
adb install -r -g app/build/outputs/apk/androidTest/debug/app-debug-androidTest.apk
adb shell cmd uimode night no
adb shell am instrument -w -e look light tz.sinnovate.messenger.test/androidx.test.runner.AndroidJUnitRunner | tee out/ui-light.txt
adb shell cmd uimode night yes
adb shell am instrument -w -e look dark tz.sinnovate.messenger.test/androidx.test.runner.AndroidJUnitRunner | tee out/ui-dark.txt
adb pull /sdcard/Android/data/tz.sinnovate.messenger/files/ui-check out/shots
adb logcat -d -s AndroidRuntime:E | tail -60 > out/crash.txt
grep -q "^OK (" out/ui-light.txt && grep -q "^OK (" out/ui-dark.txt
