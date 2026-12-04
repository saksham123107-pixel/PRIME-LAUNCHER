# PRIME Launcher

A lightweight Android home launcher for Android 6.0–16 (API 23–36), designed for phones and Android emulators.

## Current features

- PRIME black and orange launcher identity with a custom legacy vector icon and Android 8+ adaptive icon.
- Registered as an Android HOME app and as a normal launchable app.
- Home screen with live system clock/date, app search entry and favourites dock.
- App drawer with searchable, alphabetically sorted installed apps.
- Long-press app actions: pin/unpin, app info and uninstall (where supported).
- Settings for app-grid columns, app labels, reduced motion and choosing Android's default home app.
- Favourites and preferences persist using SharedPreferences.
- Native Android Views and platform APIs only.

## Performance approach

- No Compose, AppCompat, network permission, analytics or telemetry.
- No background services, workers, scheduled tasks or polling.
- Uses a recyclable native GridView for the app drawer; only visible app tiles are created.
- Screen transitions are short and respect the system animator scale and the launcher's reduced-motion setting.
- Android 15+ system-bar insets are applied so launcher controls stay clear of status/navigation bars.
- App discovery runs when the launcher starts or returns to the foreground.

## Build

Requirements: JDK 17, Android SDK Platform 36 and Android Gradle Plugin 8.9.2.

```bash
gradle assembleDebug
```

## Compatibility

- Minimum SDK: 23 (Android 6.0)
- Target SDK: 36 (Android 16)

RAM and CPU usage must be measured on physical devices/emulators; no unmeasured performance claims are made.
