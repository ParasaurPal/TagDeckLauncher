# TagDeckLauncher

A native Android launcher project inspired by the flexibility and customization of Total Launcher. This is an independent implementation; it does not include Total Launcher code, assets, or branding.

## Implemented

- Android HOME/DEFAULT launcher entry point.
- Installed-app discovery and app launching.
- Searchable app drawer.
- Multi-page home workspace.
- Freeform app placement with drag positioning.
- Per-item icon sizing, layer ordering, and removal.
- Persistent workspace positions and settings.
- Native Android AppWidgetHost integration.
- Installed-widget picker, system binding permission flow, and provider configuration flow.
- Embedded Android widget views on the freeform workspace.
- Material 3 Compose interface.

## Build

Open the project in Android Studio and allow Gradle sync to complete. Then run the app or build the debug APK with the Gradle task:

```bash
gradle assembleDebug
```

The debug APK is produced at `app/build/outputs/apk/debug/app-debug.apk`.

## Requirements

- Android SDK 36
- JDK 17
- Android Gradle Plugin 8.9.1
- Kotlin 2.1.0

## Next development stages

Widget resizing and robust drag interaction, folders, customizable docks, gesture mapping, icon packs, theme import/export, backup/restore, and compatibility polish.
