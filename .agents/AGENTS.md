# MetaShred Agent Guide

Use this directory to keep instructions, memory, and history consistent across agent sessions.

## Language Rule

- Use **ASD-STE100 Simplified Technical English** in chat messages, comments, commit messages, and UI text.
- Write short, direct sentences in active voice.

## Architecture Overview

- `app/src/main/java/com/rootlocalghost/metashred/data/`: Local preference storage (`ThemeMode`, `FontChoice`, `dynamicColor`).
- `app/src/main/java/com/rootlocalghost/metashred/domain/`: Media shredding logic (`MetadataShredder`) and release note parser (`ChangelogParser`).
- `app/src/main/java/com/rootlocalghost/metashred/ui/`: Jetpack Compose screens, modal sheets (`SettingsSheet`, `ChangelogSheet`), `AnimatedSplashScreen`, and `ShredderViewModel`.
- `app/src/main/java/com/rootlocalghost/metashred/ui/theme/`: Signature lime theme (`Light`, `Dark`, `Black`), optional dynamic colors, and typography presets.
- `app/src/main/java/com/rootlocalghost/metashred/util/`: `RefreshRateUnlocker`.

## Key Rules

1. Never add network permissions. MetaShred must stay 100% on-device.
2. Edit `version.properties` to bump `versionCode` or `versionName`. Do not hardcode versions in `app/build.gradle.kts`.
3. Edit root `CHANGELOG.md` for release notes. Gradle copies it into `app/src/main/assets/CHANGELOG.md` during `preBuild`.
4. Keep the signature lime palette as the default theme. Keep dynamic color disabled by default.
5. Keep `Google Sans Flex` as the default font preset. Support `Plus Jakarta Sans + Inter` and `System Default`. Use `JetBrains Mono` for filenames, sizes, and metadata values.
6. Run `.\gradlew.bat testDebugUnitTest lintDebug assembleDebug` before you commit code changes.
7. Make small, focused conventional commits grouped logically.
