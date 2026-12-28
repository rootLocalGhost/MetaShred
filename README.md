<p align="center">
  <img src="./assets/logo.svg" alt="MetaShred logo" width="144" height="144" />
</p>

<h1 align="center">MetaShred</h1>

<p align="center">
  On-device metadata shredder for Android photos, videos, and audio files.
</p>

---

## Features

- **Local metadata removal**: Strips EXIF tags, GPS coordinates, camera serial numbers, timestamps, XMP packets, MakerNotes, embedded thumbnails, and MP4/WebM container metadata atoms.
- **No network access**: Runs 100% on the device. The manifest requests no internet permission.
- **Automatic cache cleanup**: Purges temporary output files on startup, reset, and exit.
- **Signature lime theme**: Uses a lime accent theme by default with **Light**, **Dark**, **Black (AMOLED)**, and **System** modes.
- **Optional dynamic colors**: Users can enable Android 12+ wallpaper colors in Settings.
- **Typography presets**: Choose **Google Sans Flex** (default), **Plus Jakarta Sans + Inter**, or **System Default** in Settings. **JetBrains Mono** displays filenames, sizes, and metadata values.
- **Material 3 Expressive motion**: Uses spring physics, wavy progress indicators, and quiet tonal surfaces.
- **In-app changelog**: View release notes directly from Settings -> What's New.
- **High refresh rate support**: Requests the highest refresh rate mode that matches the current display resolution.

## Project History

- **v2.0.0**: Introduced the redesigned media shredding flow, batch review carousel, animated splash screen, and CI signing checks.
- **v2.1.0**: Corrected the package ID (`com.rootlocalghost.metashred`), added the signature lime theme with 3 modes, bundled offline fonts, added Settings and Changelog sheets, redesigned the logo and animated hero SVG, hardened media processing against memory and path issues, added unit tests, and automated version and dependency management.

See [CHANGELOG.md](./CHANGELOG.md) for full release notes.

## Repository Layout

```text
MetaShred/
|-- .agents/              Agent guides, memory, and project history
|-- .github/workflows/    CI test, lint, and signed release pipelines
|-- app/
|   |-- src/main/
|   |   |-- assets/       Synced CHANGELOG.md and animated logo SVG
|   |   |-- java/         Kotlin source (data, domain, ui, util)
|   |   `-- res/          Adaptive icons, offline fonts, colors, XML config
|   `-- src/test/         JVM unit tests
|-- assets/               Brand logo SVG, PNG, and app screenshots
|-- gradle/               Version catalog and Gradle wrapper
|-- scripts/              One-command dependency update scripts
|-- CHANGELOG.md          Single source of truth for release notes
|-- version.properties    Centralized app versionCode and versionName
`-- README.md
```

## Build & Verify

### Prerequisites
- JDK 17 or newer
- Android SDK 36/37
- Gradle wrapper (included)

### Commands
```powershell
# Run unit tests
.\gradlew.bat testDebugUnitTest

# Run Android Lint
.\gradlew.bat lintDebug

# Build debug APK
.\gradlew.bat assembleDebug

# Build release APK
.\gradlew.bat assembleRelease
```

## Manage Versions

Edit `version.properties` at the repository root:

```properties
versionMajor=2
versionMinor=1
versionPatch=0
appVersionCode=3
```

`app/build.gradle.kts` reads this file automatically and computes `versionName` and `versionCode`.

## Update All Dependencies

Run one command to update libraries, plugins, and the Gradle wrapper:

```powershell
# Windows (PowerShell)
.\scripts\update-deps.ps1
```

```bash
# macOS / Linux
./scripts/update-deps.sh
```

## Feedback

To report a bug, ask a question, or suggest a feature, open an issue on GitHub:
https://github.com/rootLocalGhost/MetaShred/issues

Include your Android version, device model, media format, and steps to reproduce the issue.

## License

Released under the PolyForm Noncommercial License 1.0.0. See [LICENSE](./LICENSE).
