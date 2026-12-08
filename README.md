# TagDeckLauncher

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
- GitHub Actions debug APK build and artifact upload on pushes and pull requests.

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

GitHub Actions runs a debug build for pushes and pull requests targeting `main`. Download the generated `tagdecklauncher-debug` artifact from the workflow run's Artifacts section. A passing CI build confirms compilation only; device testing is still required.
