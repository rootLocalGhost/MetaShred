# Architecture

MetaShred is a single-module Android app built with Kotlin, Jetpack Compose, and Material 3 Expressive. All media processing runs on the device.

## High-Level Flow

```text
Incoming Intent / Picker
        |
        v
   MainActivity
        |
        v
 ShredderViewModel  <--->  AppPreferencesRepository (SharedPreferences)
        |           <--->  ChangelogParser (assets/CHANGELOG.md)
        v
 MetadataShredder (Dispatchers.IO)
   |-- Images: ExifInterface + bounded Bitmap decode + re-encode
   `-- Video / Audio: MediaMetadataRetriever + MediaExtractor + MediaMuxer
        |
        v
 cacheDir/shredded/  --->  FileProvider share intent
                     --->  MediaStore copy (Pictures / Movies / Music)
```

## Package Layout

Base package: `com.rootlocalghost.metashred`

| Package | Responsibility |
| --- | --- |
| `data/` | Stores `ThemeMode`, `FontChoice`, and `dynamicColor` in local `SharedPreferences`. |
| `domain/` | Strips metadata in `MetadataShredder` and parses release notes in `ChangelogParser`. |
| `ui/` | Compose UI screens (`ShredderScreen`, `AnimatedSplashScreen`), modal sheets (`SettingsSheet`, `ChangelogSheet`), and `ShredderViewModel`. |
| `ui/theme/` | Signature lime `ColorScheme` definitions (`Light`, `Dark`, `Black`), optional dynamic color bridge, shapes, and offline font typography. |
| `util/` | `RefreshRateUnlocker` selects the highest display refresh rate at the current resolution. |

## State Model

`ShredderUiState` is a sealed interface with three states:

1. `Idle`: No files loaded. Shows media and document pickers.
2. `Processing`: Holds `totalCount` and `completedCount`. Displays wavy progress indicators.
3. `Review`: Holds processed `ShreddedItemResult` items, filename randomization toggle, and save status message.

## Build & Release Design

- Version numbers live in `version.properties` at the repository root.
- `app/build.gradle.kts` reads `version.properties` and sets `versionCode` and `versionName`.
- Gradle copies root `CHANGELOG.md` into `app/src/main/assets/CHANGELOG.md` during `preBuild`.
- Release builds produce an APK only (`assembleRelease`). The project does not build an AAB.
