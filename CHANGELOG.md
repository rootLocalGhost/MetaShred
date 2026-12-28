# Changelog

All notable changes to MetaShred are listed in this file.

## [2.1.0] - 2026-12-28

### Added
- Signature lime theme as the default look across Light, Dark, and Black (AMOLED) modes.
- Optional Material You dynamic colors switch in Settings (off by default).
- Font switcher in Settings: Google Sans Flex (default), Plus Jakarta Sans + Inter, and System font.
- JetBrains Mono font for filenames, file sizes, and removed metadata values.
- In-app Changelog viewer in Settings so users can read notes for each release.
- Audio and document picker (`Browse Audio & Files`) in the main screen.
- Video frame previews using `coil-video`.
- Centralized version management in `version.properties`.
- Single-command dependency update scripts (`scripts/update-deps.ps1` and `scripts/update-deps.sh`).
- Unit tests for filename sanitization, media classification, image downsampling, and changelog parsing.
- Agent documentation and history inside `.agents/`.

### Changed
- Renamed package and `applicationId` from `com.rootlocalghost.metashread` to `com.rootlocalghost.metashred`.
- Redesigned the logo, adaptive launcher icons, and animated hero SVG with the signature lime palette.
- Applied Material 3 Expressive motion, wavy progress indicators, and quiet tonal surfaces.
- Updated AndroidX, Coil, Coroutines, and lifecycle libraries to newer versions.

### Fixed
- Capped `MediaMuxer` sample buffer allocation to 16 MiB to prevent memory exhaustion on malformed media.
- Added image bounds decoding and `inSampleSize` downsampling to prevent crashes on oversized images.
- Added canonical path validation before writing or renaming output files.
- Fixed `RefreshRateUnlocker` to keep the current display resolution when selecting high refresh rate modes.
- Saved cleaned audio files to `MediaStore.Audio` (`Music/MetaShred`) instead of `Downloads`.
- Cleared leftover cache files on app startup in case the system stopped the previous process.
- Preserved splash completion across screen rotation with `rememberSaveable`.

## [2.0.0] - 2026-12-03

### Added
- Redesigned media shredding flow with batch review carousel.
- Random filename toggle and clean copy saving via MediaStore.
- Animated splash screen and high refresh rate helper.

### Fixed
- Resolved lint issues in `MetadataShredder` and `ShredderScreen`.
- Improved CI release signing checks with keystore validation.
