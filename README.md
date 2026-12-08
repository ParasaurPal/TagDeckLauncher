# TagDeckLauncher

A native Android launcher project inspired by the flexibility and customization of Total Launcher. This is an independent implementation; it does not include Total Launcher code, assets, or branding.

## Current foundation
- Android HOME/DEFAULT launcher entry point.
- Installed-app discovery and app launching.
- Searchable app drawer.
- Multi-page home surface and editable mode.
- Persistent launcher preferences and page count.
- Android widget-host foundation (AppWidgetHost).
- Material 3 Compose interface.

## Build
Open the project in Android Studio, or use a local Android SDK/Gradle installation:

```bash
gradle assembleDebug
```

The debug APK is produced at `app/build/outputs/apk/debug/app-debug.apk`.

## Requirements
- Android SDK 36
- JDK 17
- Android Gradle Plugin 8.9.1
- Kotlin 2.1.0

## Roadmap
Freeform canvas positioning, resize/overlap controls, widget configuration and resize UI, folders, docks, gesture mapping, icon packs, theme import/export, and backup/restore are planned as staged features.
