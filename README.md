# PRIME-LAUNCHER

A lightweight Android home launcher designed for Android 6.0–16 (API 23–36), with emulator-friendly controls.

## Performance-first principles

- Native Kotlin and Android Views; no Compose or AppCompat dependency.
- No network permission, analytics SDK, telemetry, or background polling.
- No permanent service, worker, or scheduled task in the core launcher.
- App discovery happens when the home screen is rendered; the list is refreshed when the launcher returns to the foreground.
- Small dependency surface: the first version uses Android platform APIs only.

## Build

- JDK 17
- Android SDK Platform 36
- Android Gradle Plugin 8.9.2

Open the project in Android Studio and let Gradle sync, or run:

```bash
gradle assembleDebug
```

The first milestone is a minimal HOME activity with a launchable-app grid. Performance must be measured on real emulators/devices before making RAM or CPU claims.

## Compatibility

- Minimum SDK: 23 (Android 6.0)
- Target SDK: 36 (Android 16)

## License

TBD
