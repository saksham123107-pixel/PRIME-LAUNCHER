# PRIME Launcher

A lightweight Android home launcher for Android 6.0–16 (API 23–36), designed for phones and Android emulators.

## Current features

- Original PRIME P-and-lightning app identity, implemented as Android vector resources.
- Android 8+ adaptive launcher icon and legacy icon for earlier Android versions.
- Registered as both Android HOME and regular LAUNCHER activity.
- Home screen with live system clock/date, app search entry and favourites dock.
- App drawer with searchable, alphabetically sorted installed apps.
- Long-press app actions: pin/unpin, app info and uninstall (where supported).
- Settings for app-grid columns, app labels, reduced motion and Android default-home settings.
- Favourites and preferences persist with SharedPreferences.
- Native Android Views and platform APIs only.

## Performance approach

- No Compose, AppCompat, network permission, analytics or telemetry.
- No background services, workers, scheduled tasks or polling.
- Uses a recyclable native GridView for the app drawer.
- Screen transitions are short and respect the system animator scale and the launcher's reduced-motion setting.
- App discovery runs when the launcher starts or returns to the foreground.

## Build and emulator smoke test

Requirements: JDK 17, Android SDK Platform 36 and Android Gradle Plugin 8.9.2.

```bash
gradle assembleDebug
adb install -r app/build/outputs/apk/debug/app-debug.apk
adb shell am start -n com.primex.launcher/.MainActivity
```

GitHub Actions builds the APK and installs/launches it on an Android 6 (API 23) emulator before uploading the artifact.

## Compatibility

- Minimum SDK: 23 (Android 6.0)
- Target SDK: 36 (Android 16)

RAM and CPU usage must be measured on physical devices/emulators; no unmeasured performance claims are made.
