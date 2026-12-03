# MetaShred ⚡

**MetaShred** is a privacy-first, zero-knowledge metadata shredder for Android (Images, Videos, and Audio) designed with Jetpack Compose, Material 3 Expressive UI, and dynamic system color integration.

---

## 🌟 Key Features

### 🔒 Zero-Knowledge Metadata Removal
- Strips EXIF tags, GPS locations, camera parameters, device identifiers, and metadata headers from photos, videos, and audio files.
- Purges temporary shredded cache on application exit.

---

### 🎨 Dynamic System-Themed Icons & Modern Launching Animation
- **Dynamic System Colors**: The launcher icon, adaptive vector layers (`ic_launcher_monochrome`, `ic_launcher_foreground`, `ic_launcher_background`), and launch screens dynamically adapt to the user's Android Monet / Material You theme (Android 12+).
- **Modern Launching Animation**: `AnimatedSplashScreen` features a fluid multi-stage entrance:
  - Spring-animated dynamic shredder badge scale-in.
  - Expressive dynamic glow pulse and aura.
  - Clean brand title and tagline fade-in powered by `GoogleSansFlex` typography.
  - Smooth physics-based scale & fade exit into `ShredderScreen`.

---

### 🚀 Highest Performance Unlocked (Universal Vendor Bypass)
Many Android OEMs (such as **Infinix / Transsion XOS / HiOS**, Xiaomi, Oppo, Vivo, and Samsung) enforce system-level frame rate governors that lock unlisted apps to **60Hz or 90Hz**, even on 120Hz or 144Hz displays.

MetaShred includes `RefreshRateUnlocker`, which directly interfaces with the `WindowManager` and hardware `Display` APIs:
- Queries `display.supportedModes` for the maximum refresh rate hardware mode (120Hz/144Hz).
- Sets `window.attributes.preferredDisplayModeId` to force the display controller into 120Hz mode.
- Locks `preferredMaxRefreshRate` and `preferredMinRefreshRate` to the maximum supported frame rate.
- Re-enforces frame rate settings during `onResume()` and `onWindowFocusChanged(hasFocus = true)` to prevent OS dynamic scaling from throttling frame rate back to 90Hz.

---

## ⚙️ Building & Running Locally

### Prerequisites
- JDK 17 or higher
- Android SDK 35/37
- Gradle 8.x+ / AGP 9.5+

### Commands
```bash
# Run unit tests
./gradlew testDebugUnitTest

# Run Android Lint
./gradlew lintDebug

# Build Debug APK
./gradlew assembleDebug

# Build Release APK
./gradlew assembleRelease
```

---

## 🚀 GitHub Actions CI/CD Workflows

The repository contains two separate workflow files under `.github/workflows/`:

### 1. `test.yml` (CI & Automated Testing)
- **Triggers**: On push to `main`/`master`, on pull requests, on tag pushes (`v*`), or manually (`workflow_dispatch`).
- **Actions**: Runs unit tests (`./gradlew testDebugUnitTest`), Android Lint (`./gradlew lintDebug`), and builds Debug APK (`./gradlew assembleDebug`).

### 2. `release.yml` (Automated Signed Release Publishing)
- **Triggers**: Automatically on new tag push (e.g. `v1.0.0`, `v1.1.0`) or manually via `workflow_dispatch`.
- **Actions**: Builds the release APK with Gradle, decodes the base64 Android keystore from GitHub secrets, signs the APK using Android SDK's `apksigner`, verifies the signature, and publishes the signed APK (`MetaShred-signed-release.apk`) directly to GitHub Releases.

---

## 📋 Keystore & GitHub Secrets Setup

Ensure the following 4 secrets are set in your GitHub repository (**Settings > Secrets and variables > Actions**):

| Secret Name | Description | Example / Command to generate |
| :--- | :--- | :--- |
| `KEYSTORE_BASE64` | Base64-encoded binary content of your release `.jks` file | `base64 -w 0 release.keystore` (Linux/macOS) or `[Convert]::ToBase64String([IO.File]::ReadAllBytes("release.keystore"))` (PowerShell) |
| `KEY_ALIAS` | Alias name of the key entry in your keystore | `my-release-key` |
| `KEY_PASSWORD` | Password for the key entry | `yourKeyPassword` |
| `STORE_PASSWORD` | Password for the keystore file | `yourStorePassword` |

> 💡 **Troubleshooting Keystore Errors**:
> If a build fails with `keystore password was incorrect`, verify:
> 1. `KEYSTORE_BASE64` was encoded cleanly without extra line wraps.
> 2. `STORE_PASSWORD` matches the keystore password, and `KEY_PASSWORD` matches the alias entry password.

---

## 📄 License
Released under the PolyForm Noncommercial License 1.0.0 License. See the [LICENSE](./LICENSE) file for full details.
