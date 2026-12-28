# Changelog

All notable changes to MetaShred are listed in this file.

## [2.0.0] - 2026-12-28

### Added
- Signature lime theme as the default look across Light, Dark, and Black (AMOLED) modes.
- Optional Material You dynamic colors switch in Settings (off by default).
- Font switcher in Settings: Google Sans Flex (default), Plus Jakarta Sans + Inter, and System font.
- JetBrains Mono font for filenames, file sizes, and removed metadata values.
- In-app Changelog viewer in Settings -> What's New.
- Audio and document picker (`Browse Audio & Files`) in the main screen.
- Video frame previews using `coil-video`.
- Support for more formats: **MP3**, **FLAC**, **WAV**, **OGG**, **Opus**, **MOV**, **MKV**, **AVIF**, **BMP**, and **GIF**.
- Fast lossless metadata strippers for JPEG (segment stripping), MP3 (ID3v1/ID3v2/APEv2), FLAC (metadata blocks), and WAV/RIFF (chunks).
- Parallel batch shredding (up to 4 concurrent files) and direct `ByteBuffer` remuxing for higher throughput.
- Themed system splash screen matching Light (`#F7F9F4`) and Dark (`#0D110A`) modes.
- Centralized version management in `version.properties`.
- Single-command dependency update scripts (`scripts/update-deps.ps1` and `scripts/update-deps.sh`).
- Project documentation (`ARCHITECTURE.md`, `FEATURES.md`, `PRIVACY_AND_SECURITY.md`, `CONTRIBUTING.md`) and GitHub issue/PR templates.
- Unit tests for filename sanitization, media classification, image downsampling, changelog parsing, and lossless binary strippers.

### Changed
- Renamed package and `applicationId` from `com.rootlocalghost.metashread` to `com.rootlocalghost.metashred`.
- Kept the previous MetaShred logo and adaptive launcher icon design, updated with the signature lime palette.
- Applied Material 3 Expressive motion, wavy progress indicators, and quiet tonal surfaces.
- Updated AndroidX, Kotlin (`2.5.0`), Coil (`3.7.0`), Coroutines (`1.11.0`), and Lifecycle (`2.11.1`) libraries.

### Fixed
- Capped `MediaMuxer` sample buffer allocation to 16 MiB to prevent memory exhaustion on malformed media.
- Added in-place MP4/MOV/M4A/3GP `meta`, `udta`, and `uuid` box wiping to remove `com.android.version`, `com.android.manufacturer`, `com.android.model`, and `com.android.capture.fps` tags.
- Added image bounds decoding and `inSampleSize` downsampling to prevent crashes on oversized images.
- Added canonical path validation before writing or renaming output files.
- Fixed `RefreshRateUnlocker` to keep the current display resolution when selecting high refresh rate modes.
- Saved cleaned audio files to `MediaStore.Audio` (`Music/MetaShred`) instead of `Downloads`.
- Cleared leftover cache files on app startup in case the system stopped the previous process.
- Preserved splash completion across screen rotation with `rememberSaveable`.
- Removed unused duplicate `app/src/main/assets/logo.png`.

## [1.0.0] - 2026-12-03

### Added
- Initial on-device media shredding flow with batch review carousel.
- Random filename toggle and clean copy saving via MediaStore.
- Animated splash screen and high refresh rate helper.
