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
