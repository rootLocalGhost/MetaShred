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

## 📄 License
Released under the PolyForm Noncommercial License 1.0.0 License. See the [LICENSE](./LICENSE) file for full details.
