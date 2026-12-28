# Project History

## 2026-12-28 — v2.1.0 Production Polish

- Audited repository structure, security, performance, and M3 Expressive UI.
- Fixed package typo from `com.rootlocalghost.metashread` to `com.rootlocalghost.metashred`.
- Added `version.properties` for simple version management in `app/build.gradle.kts`.
- Updated dependencies (`core-ktx`, `activity-compose`, `lifecycle`, `exifinterface`, `coil`, `coroutines`).
- Added `version-catalog-update` plugin and single-command scripts in `scripts/`.
- Bundled `plus_jakarta_sans.ttf`, `inter.ttf`, and `jetbrains_mono.ttf` offline alongside `google_sans_flex_rounded.ttf`.
- Implemented signature lime theme with Light, Dark, Black, and System modes, plus optional dynamic colors.
- Added `SettingsSheet` and `ChangelogSheet` backed by root `CHANGELOG.md`.
- Redesigned logo, adaptive launcher icons, and animated hero SVG (`assets/logo.svg`).
- Hardened `MetadataShredder` against oversized buffers, image decompression bombs, and path traversal.
- Fixed `RefreshRateUnlocker` resolution matching and audio `MediaStore` save location.
- Added `OpenMultipleDocuments` picker for audio files and `coil-video` thumbnails.
- Added JVM unit tests for `MetadataShredder` helpers and `ChangelogParser`.
- Updated `README.md`, `CHANGELOG.md`, and `.agents/` documentation.
- Added `values-night/themes.xml` and updated `values/themes.xml` + `values-v31/colors.xml` so the system splash screen matches the signature lime theme.
- Removed unused `app/src/main/assets/logo.png`.
- Cleared all unused `runCatching` Kotlin compiler warnings.
- Added `ARCHITECTURE.md`, `FEATURES.md`, `PRIVACY_AND_SECURITY.md`, and `CONTRIBUTING.md`.
- Added `.github/ISSUE_TEMPLATE/bug_report.yml`, `.github/ISSUE_TEMPLATE/feature_request.yml`, and `.github/PULL_REQUEST_TEMPLATE.md`.
- Embedded real app screenshots in `README.md` and verified APK-only release build (`assembleRelease`, no AAB).
