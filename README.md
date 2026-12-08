# TagDeckLauncher

[![Download Latest APK](https://img.shields.io/badge/Download-Latest%20APK-2ea44f?logo=android&logoColor=white)](https://github.com/ParasaurPal/TagDeckLauncher/releases/download/latest/app-debug.apk)

**[⬇ Download the latest TagDeckLauncher APK](https://github.com/ParasaurPal/TagDeckLauncher/releases/download/latest/app-debug.apk)** · [View release details](https://github.com/ParasaurPal/TagDeckLauncher/releases/tag/latest)

The APK link above is permanent. Every successful build from the `main` branch automatically updates the APK at that same link.

A native Android launcher project inspired by the flexibility and customization of Total Launcher. This is an independent implementation; it does not include Total Launcher code, assets, or branding.

## Implemented

- Android HOME/DEFAULT launcher entry point.
- Installed-app discovery and app launching.
- Searchable app drawer.
- Multi-page home workspace.
- Freeform app placement with drag positioning.
- Per-item icon sizing, layer ordering, and removal.
- App folders with multiple apps grouped under a single workspace item.
- Persistent five-slot dock with edit-mode pin and unpin controls.
- Persistent workspace positions and settings.
- Native Android AppWidgetHost integration.
- Installed-widget picker, system binding permission flow, and provider configuration flow.
- Embedded Android widget views on the freeform workspace.
- Material 3 Compose interface.
- GitHub Actions debug APK build and automatic latest-release publishing.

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

Widget resizing and robust drag interaction, gesture mapping, icon pack support, theme import/export, backup/restore, and compatibility polish.

## Automated builds

GitHub Actions builds the debug APK for pushes to `main` and pull requests. Pull requests produce a temporary workflow artifact; successful builds from `main` also publish or replace the APK in the permanent [Latest APK release](https://github.com/ParasaurPal/TagDeckLauncher/releases/tag/latest). Device testing is still required; a passing CI build confirms compilation and packaging, not on-device behavior.
