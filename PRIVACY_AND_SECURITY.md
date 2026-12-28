# Privacy and Security

## Privacy Guarantee

- **No network access**: `AndroidManifest.xml` declares zero internet or network permissions.
- **On-device processing**: Every file is read, cleaned, and written inside local storage on your phone.
- **No analytics or tracking**: The app includes no telemetry SDKs, crash reporters, or ads.
- **No cloud backup**: `android:allowBackup="false"` and `android:fullBackupContent="false"` prevent Android backup services from uploading app preferences or cache files.

## Cache & File Handling

- Cleaned files live temporarily in `cacheDir/shredded/`.
- `FileProvider` exports only the `shredded/` cache directory with `android:exported="false"` and temporary read URI grants (`FLAG_GRANT_READ_URI_PERMISSION`).
- The app deletes all files inside `cacheDir/shredded/` on startup, when the user taps **Clear**, and when the activity finishes.

## Security Hardening

- **MediaMuxer buffer cap**: Caps sample buffer allocation at `16 MiB` (`MAX_MUXER_BUFFER_BYTES`) so malformed container headers cannot exhaust memory.
- **Image decompression protection**: Reads image bounds with `inJustDecodeBounds` first and downsamples images larger than `8192 px` per side or `36 MP`.
- **Path traversal prevention**: `resolveSafeOutputFile` checks that every output file canonical path stays inside `cacheDir/shredded/`.
- **Filename sanitization**: Removes directory separators, `..` segments, and invalid filename characters before writing to disk or `MediaStore`.
- **Random token generation**: Uses `java.security.SecureRandom` to generate anonymous filenames.

## Known Limits

- Formats unsupported by Android's native `MediaMuxer` (such as MKV, AVI, MOV, MP3, WAV, FLAC, and OGG) are rejected with an error instead of returning uncleaned copies.
- Image re-encoding removes embedded metadata by redrawing pixel data. HEIC/HEIF images are saved as JPEG.

## Report a Security Issue

If you find a security vulnerability, open an issue with the details at:
https://github.com/rootLocalGhost/MetaShred/issues

Include the Android version, file format, and steps to reproduce the problem. Do not attach private media files.
