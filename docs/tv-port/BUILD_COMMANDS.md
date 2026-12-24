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

# Formatting gate
.\gradlew.bat :app:spotlessCheck --console=plain
.\gradlew.bat :app:spotlessApply --console=plain   # fix violations
```

## APK outputs (flavor + ABI split)

```text
TV:
  app\build\outputs\apk\tv\debug\app-tv-x86-debug.apk        <- Television_720p AVD (x86 32-bit!)
  app\build\outputs\apk\tv\debug\app-tv-x86_64-debug.apk     <- x86_64 emulator
  app\build\outputs\apk\tv\debug\app-tv-arm64-v8a-debug.apk  <- real Android TV device
Phone:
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

## Phone smoke test (Medium_Phone, emulator-5554, x86_64)

```powershell
& $adb -s emulator-5554 install -r app\build\outputs\apk\mobile\debug\app-mobile-x86_64-debug.apk
& $adb -s emulator-5554 shell am start -W -n xyz.Quickdev.Animiru.mi.dev/eu.kanade.tachiyomi.ui.main.MainActivity
```
