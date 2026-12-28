# Agent Memory

## Confirmed Project Decisions

- **Package & Application ID**: `com.rootlocalghost.metashred` (renamed from typo `metashread` in v2.0.0).
- **Logo**: Keep the previous logo design (`assets/logo.svg` shield + bolt, adaptive icon media frame + wave + strips) with the signature lime palette.
- **Theme Defaults**: Signature lime theme is default. Dynamic color toggle is OFF by default.
- **System Mode Mapping**: System Light -> Light palette; System Dark -> Dark palette; Black (AMOLED) is a manual selection.
- **Fonts**: All fonts are bundled offline in `app/src/main/res/font/`. Default is `google_sans_flex_rounded.ttf`. User can switch to `Plus Jakarta Sans + Inter` or `System Default`. `JetBrains Mono` is used for monospace data.
- **Changelog Source of Truth**: Root `CHANGELOG.md`, copied to `app/src/main/assets/CHANGELOG.md` by the Gradle `syncChangelogAsset` task.
- **Versioning**: Managed via root `version.properties` (`versionMajor`, `versionMinor`, `versionPatch`, `appVersionCode`).
- **Dependency Updates**: `nl.littlerobots.version-catalog-update` plugin (`1.1.2`) plus `scripts/update-deps.ps1` and `scripts/update-deps.sh`.

## Security Guardrails

- Cap `MediaMuxer` buffer size to `16 MiB` (`MAX_MUXER_BUFFER_BYTES`).
- Decode image bounds first and downsample images above `8192 px` or `36 MP`.
- Validate output file paths with `resolveSafeOutputFile` canonical path checks.
- Purge `cacheDir/shredded` on app startup, reset, and exit.
