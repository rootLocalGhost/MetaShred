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

### 🔤 Google Sans Flex Typography
- Custom `google_sans_flex_rounded.ttf` typography placed under `res/font/google_sans_flex_rounded.ttf`.
- Applied across all Material 3 typography tokens while preserving original font weight specifications (`FontWeight.Normal`, `FontWeight.Medium`, `FontWeight.SemiBold`).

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
- **Actions**:
  - Runs unit tests (`./gradlew testDebugUnitTest`).
  - Runs Android Lint (`./gradlew lintDebug`).
  - Builds Debug APK (`./gradlew assembleDebug`) and uploads it as an artifact.

### 2. `release.yml` (Automated Signed Release Publishing)
- **Triggers**: Automatically on new tag push (e.g. `v1.0.0`, `v1.1.0`) or manually via `workflow_dispatch`.
- **Actions**:
  - Decodes base64 Android keystore from GitHub secrets.
  - Builds signed Release APK & Android App Bundle (AAB).
  - Automatically creates a GitHub Release with full release notes and attached binaries.
  - Securely deletes temporary keystore files upon completion.

---

## 📋 What You Need To Do On Your Side (GitHub Repository Setup)

The following GitHub Repository Secrets have already been configured or are required in your GitHub repository settings (**Settings > Secrets and variables > Actions**):

| Secret Name | Description |
| :--- | :--- |
| `KEYSTORE_BASE64` | Base64-encoded representation of your release `.jks` or `.keystore` file. |
| `KEY_ALIAS` | Alias name of your signing key inside the keystore. |
| `KEY_PASSWORD` | Password for your signing key. |
| `STORE_PASSWORD` | Password for your keystore file. |

### How to Trigger a Release:
1. **Automatic Tag Release**:
   ```bash
   git tag v1.0.0
   git push origin v1.0.0
   ```
   This will automatically run `.github/workflows/release.yml`, build the signed APK & AAB, and publish a new GitHub Release.

2. **Manual Release Run**:
   - Go to your GitHub Repository -> **Actions** tab.
   - Select **Build & Publish Signed Release** from the left sidebar.
   - Click **Run workflow**, enter the version tag (e.g., `v1.0.0`), and hit **Run workflow**.

---

## 📄 License
Released under the PolyForm Noncommercial License 1.0.0 License. See the [LICENSE](./LICENSE) file for full details.
