# TagDeckLauncher

[![Download Latest APK](https://img.shields.io/badge/Download-Latest%20Signed%20APK-2ea44f?logo=android&logoColor=white)](https://github.com/ParasaurPal/TagDeckLauncher/releases/download/latest/app-release.apk)

**[⬇ Download the latest signed TagDeckLauncher APK](https://github.com/ParasaurPal/TagDeckLauncher/releases/download/latest/app-release.apk)** · [View release details](https://github.com/ParasaurPal/TagDeckLauncher/releases/tag/latest)

The APK link above is permanent. Successful builds from the `main` branch update the signed APK at that same link once the repository signing secrets are configured.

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
- GitHub Actions debug builds and permanently signed release APK publishing.

## Release signing setup

The release APK is signed with a dedicated TagDeckLauncher keystore. The private keystore is not stored in this repository. Configure these repository Actions secrets before signed releases can be published:

- `TAGDECK_KEYSTORE_BASE64`: base64-encoded contents of the release JKS keystore.
- `TAGDECK_KEYSTORE_PASSWORD`: keystore password.
- `TAGDECK_KEY_ALIAS`: `tagdecklauncher`.
- `TAGDECK_KEY_PASSWORD`: private-key password.

If these secrets are not configured, CI still builds the debug APK but skips publishing a new Latest release.

## Build

Open the project in Android Studio and allow Gradle sync to complete. Then run the app or build the debug APK with:

```bash
gradle assembleDebug
```

The debug APK is produced at `app/build/outputs/apk/debug/app-debug.apk`. The signed release APK is produced at `app/build/outputs/apk/release/app-release.apk` when the signing environment is configured.

## Requirements

- Android SDK 36
- JDK 17
- Android Gradle Plugin 8.9.1
- Kotlin 2.1.0

## Next development stages

Widget resizing and robust drag interaction, gesture mapping, icon pack support, theme import/export, backup/restore, and compatibility polish.

## Automated builds

GitHub Actions builds the debug APK for pushes to `main` and pull requests. Successful builds from `main` also build and publish a permanently signed APK when the signing secrets are configured. Pull requests produce a temporary debug workflow artifact. Device testing is still required; a passing CI build confirms compilation and packaging, not on-device behavior.
