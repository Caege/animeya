# TV Build Commands — Quick Note

Copy-paste cheat sheet for Windows / PowerShell. Run from the repo root
(`C:\Users\mrcap\StudioProjects\AnimiruTV`). Full context lives in `README.md`.

## Every shell: point Gradle at Studio's bundled JDK

```powershell
$env:JAVA_HOME = "C:\Program Files\Android\Android Studio\jbr"
$adb = "$env:LOCALAPPDATA\Android\Sdk\platform-tools\adb.exe"
```

## Build (AGP pinned to 9.4.1 — do not bump)

```powershell
# TV variant
.\gradlew.bat :app:assembleTvDebug --console=plain

# Phone variant (regression check)
.\gradlew.bat :app:assembleMobileDebug --console=plain

# Test formatting gate
.\gradlew.bat :app:spotlessCheck --console=plain
.\gradlew.bat :app:spotlessApply --console=plain   # fix violations

# TV release build (R8 + resource shrink; outputs per-ABI release APKs)
# Tip: stop running emulators first if the host is low on memory, or cap Gradle heap (quoted for PowerShell):
# .\gradlew.bat "-Dorg.gradle.jvmargs=-Xmx3g -Dfile.encoding=UTF-8" :app:assembleTvRelease --console=plain
.\gradlew.bat :app:assembleTvRelease --console=plain
```

## Release signing note

Release builds use the repository signing config (`debug`/`keystore.properties`/`ANIMIRU_GITHUB_RELEASE`);
by default that is the debug/store key. For distribution, provide your own release keystore before building.
See `TV-README.md` for the user-facing install/signing notes.

## APK outputs (flavor + ABI split)

```text
TV debug:
  app\build\outputs\apk\tv\debug\app-tv-x86-debug.apk        <- Television_720p AVD (x86 32-bit!)
  app\build\outputs\apk\tv\debug\app-tv-x86_64-debug.apk     <- x86_64 emulator
  app\build\outputs\apk\tv\debug\app-tv-arm64-v8a-debug.apk  <- real Android TV device
TV release (R8 + resource shrink + baseline profile):
  app\build\outputs\apk\tv\release\app-tv-arm64-v8a-release.apk  <- physical Android TV devices (recommended)
  app\build\outputs\apk\tv\release\app-tv-x86-release.apk        <- Television_720p AVD
  app\build\outputs\apk\tv\release\app-tv-x86_64-release.apk     <- x86_64 emulator
  app\build\outputs\apk\tv\release\app-tv-universal-release.apk  <- sideload fallback (large)
Phone debug:
  app\build\outputs\apk\mobile\debug\app-mobile-x86_64-debug.apk
```

## Start headless TV emulator (port 5556)

```powershell
& "$env:LOCALAPPDATA\Android\Sdk\emulator\emulator.exe" -avd Television_720p -port 5556 -no-window -no-snapshot-save -no-boot-anim
# wait until boot completes:
& $adb -s emulator-5556 shell getprop sys.boot_completed   # -> 1
```

## Install + launch TV app

```powershell
& $adb -s emulator-5556 install -r app\build\outputs\apk\tv\debug\app-tv-x86-debug.apk

# direct activity launch
& $adb -s emulator-5556 shell am start -W -n xyz.Quickdev.Animiru.mi.tv.dev/eu.kanade.tachiyomi.ui.tv.TvMainActivity

# simulate launch from TV launcher (LEANBACK_LAUNCHER)
& $adb -s emulator-5556 shell monkey -p xyz.Quickdev.Animiru.mi.tv.dev -c android.intent.category.LEANBACK_LAUNCHER 1
```

## Verify

```powershell
& $adb -s emulator-5556 shell "dumpsys activity activities | grep topResumedActivity"
& $adb -s emulator-5556 shell pidof xyz.Quickdev.Animiru.mi.tv.dev
& $adb -s emulator-5556 shell uiautomator dump /sdcard/ui.xml
& $adb -s emulator-5556 shell cat /sdcard/ui.xml   # look for focused="true"
```

## D-pad / remote keys

```powershell
& $adb -s emulator-5556 shell input keyevent 19   # UP
& $adb -s emulator-5556 shell input keyevent 20   # DOWN
& $adb -s emulator-5556 shell input keyevent 21   # LEFT
& $adb -s emulator-5556 shell input keyevent 22   # RIGHT
& $adb -s emulator-5556 shell input keyevent 23   # OK / CENTER
& $adb -s emulator-5556 shell input keyevent 4    # BACK
& $adb -s emulator-5556 shell input keyevent 3    # HOME
```

## Stop the headless TV emulator

```powershell
& $adb -s emulator-5556 emu kill
```

## QA helpers (C7)

```powershell
# Low-end memory profile emulator (1GB RAM; same Television_720p AVD data)
& "$env:LOCALAPPDATA\Android\Sdk\emulator\emulator.exe" -avd Television_720p -port 5554 -no-window -no-snapshot-save -no-boot-anim -memory 1024

# Simulate network loss on emulator (system HTTP proxy; restore with :0)
& $adb -s emulator-5554 shell settings put global http_proxy 127.0.0.1:9
& $adb -s emulator-5554 shell settings put global http_proxy :0

# Sleep/wake and background trim/kill
& $adb -s emulator-5554 shell input keyevent 26   # power/sleep; again to wake
& $adb -s emulator-5554 shell input keyevent 3    # HOME (background)
$tvPid = (& $adb -s emulator-5554 shell pidof xyz.Quickdev.Animiru.mi.tv).Trim()
& $adb -s emulator-5554 shell am send-trim-memory $tvPid COMPLETE   # background process only
& $adb -s emulator-5554 shell am kill xyz.Quickdev.Animiru.mi.tv
```

## Phone smoke test (Medium_Phone, emulator-5554, x86_64)

```powershell
& $adb -s emulator-5554 install -r app\build\outputs\apk\mobile\debug\app-mobile-x86_64-debug.apk
& $adb -s emulator-5554 shell am start -W -n xyz.Quickdev.Animiru.mi.dev/eu.kanade.tachiyomi.ui.main.MainActivity
```
