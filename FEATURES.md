# Features

MetaShred strips hidden metadata from photos, videos, and audio files on Android before you share or save them.

## Media Privacy

- **Image scrubbing**: Uses a fast lossless JPEG segment stripper (removes APP1–APP15 and COM without re-encoding when orientation is normal) and pixel decode/re-encode for rotated or other image formats to remove EXIF, GPS, camera details, timestamps, XMP, MakerNotes, and embedded thumbnails.
- **Orientation preservation**: Reads the EXIF orientation tag and applies the rotation to pixels before stripping the tag.
- **Lossless audio strippers**: Pure-Kotlin zero-dependency strippers for **MP3** (ID3v1/ID3v2/APEv2), **FLAC** (keeps `STREAMINFO`, removes Vorbis comments/pictures/padding), and **WAV/RIFF** (keeps `fmt ` and `data`, removes `LIST`/`INFO`/`id3`/`bext`/`XMP`).
- **Video and audio remuxing**: Copies raw audio and video tracks into clean containers (`MP4`, `M4A`, `3GP`, `WebM`, `OGG`, `Opus`) using `MediaExtractor`, direct `ByteBuffer`, and `MediaMuxer`.
- **Parallel batch processing**: Cleans up to 4 files concurrently with bounded semaphore control.
- **Supported formats**: JPEG, PNG, WebP, HEIC/HEIF, AVIF (API 31+), BMP, GIF, MP4, MOV, MKV, M4V, 3GP, WebM, M4A, AAC, OGG, Opus, MP3, FLAC, and WAV.
- **Filename anonymization**: Replaces original names with random 8-character alphanumeric tokens by default. Users can toggle between random and sanitized original names.
- **Automatic cache cleanup**: Deletes temporary output files on app startup, session reset, and exit.

## Import, Review & Export

- **Share sheet integration**: Accepts `ACTION_SEND` and `ACTION_SEND_MULTIPLE` for images, videos, and audio.
- **In-app pickers**: Uses the Android Photo Picker for visual media and `OpenMultipleDocuments` for audio and mixed files.
- **Batch review carousel**: Shows each cleaned file, original vs. clean file size, video frame previews (`coil-video`), and the list of removed metadata tags.
- **Share or save**: Shares clean files through `FileProvider`, or saves copies to `Pictures/MetaShred`, `Movies/MetaShred`, and `Music/MetaShred`.

## Appearance & Motion

- **Signature lime theme**: Default palette with three modes: **Light**, **Dark**, and **Black (AMOLED)**. Follows the Android system setting by default.
- **Optional dynamic colors**: Off by default. Users on Android 12+ can enable wallpaper colors in Settings.
- **Offline font presets**:
  - `Google Sans Flex` (default)
  - `Plus Jakarta Sans + Inter`
  - `System Default`
  - `JetBrains Mono` for filenames, sizes, and metadata values
- **Material 3 Expressive UI**: Uses spring motion tokens, `CircularWavyProgressIndicator`, `LinearWavyProgressIndicator`, and quiet tonal surfaces.
- **Themed splash screen**: Matches the Light or Dark app background immediately on launch.
- **In-app changelog**: Displays parsed release notes from `CHANGELOG.md` inside Settings -> What's New.
- **High refresh rate support**: Requests the highest refresh rate mode matching the current display resolution.
