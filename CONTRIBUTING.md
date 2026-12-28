# Contributing

Thank you for helping improve MetaShred.

## Ground Rules

1. **Stay 100% on-device**: Do not add network permissions, remote analytics, or cloud SDKs.
2. **Use ASD-STE100 Simplified Technical English**: Write short, clear sentences in active voice for code comments, commit messages, UI text, and docs.
3. **Keep theme defaults intact**: Signature lime is the default theme. Dynamic colors stay off by default. `Google Sans Flex` stays the default font preset.
4. **Build APK only**: Do not add AAB (`bundleRelease`) build steps to CI or docs.

## Local Setup

### Prerequisites
- JDK 17 or newer
- Android SDK 36/37
- Android Studio (optional)

### Verification Commands

Run all checks before you open a pull request:

```powershell
# Windows (PowerShell)
.\gradlew.bat testDebugUnitTest lintDebug assembleDebug
```

```bash
# macOS / Linux
./gradlew testDebugUnitTest lintDebug assembleDebug
```

To build a release APK locally:

```powershell
.\gradlew.bat assembleRelease
```

## Versioning and Release Notes

- Update `versionMajor`, `versionMinor`, `versionPatch`, and `appVersionCode` in `version.properties`.
- Do not hardcode versions in `app/build.gradle.kts`.
- Add release notes to root `CHANGELOG.md`. Gradle copies the file to `app/src/main/assets/CHANGELOG.md` automatically during `preBuild`.

## Commit Style

Use small, focused conventional commits:
- `feat(...)`: New user-facing feature
- `fix(...)`: Bug or security fix
- `docs(...)`: Documentation updates
- `test(...)`: Unit tests
- `build(...)`: Gradle, versioning, or dependency changes
- `refactor(...)`: Code cleanup with no behavior change
