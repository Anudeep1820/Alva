# Alva for Android

A standalone native Android music player designed after **REFEL for macOS** (Apple Music aesthetic), built with **Jetpack Compose + Material 3**.

## Features

- **macOS-inspired UI** with `#FA233B` crimson-rose accent, frosted dark/light surfaces, and adaptive layouts:
  - **Tablets / Foldables / Landscape (`≥ 720dp`):** 3-pane layout with left frosted sidebar, unified top transport bar with centered LCD track display, and sliding Lyrics / Playing Next panel.
  - **Phones (`< 720dp`):** Frosted sidebar drawer, floating LCD mini-player capsule, and bottom navigation bar.
- **Full-Screen Now Playing Player** with blurred ambient artwork backdrop, scaling album art, in-window **Sleep Timer** modal, **time-synced LRCLIB lyrics** (click any line to seek), and **Playing Next** queue.
- **Instant Playback** via a keep-alive YouTube IFrame Player bridge (`AlvaWebPlayerHost`) with zero HTTP 403 / PO-token blocks.
- **Lock Screen & Control Center Controls** via a native foreground `MediaSession` (`AlvaPlaybackService`) with album artwork, title, artist, progress bar, and Play/Pause/Previous/Next/Seek.
- **Live Home, New, Radio & Search** powered by YouTube Music InnerTube.
- **Persistent Local Library** (Favorites, Recently Played, and User Playlists) saved to `alva_library.json`.
- **Automatic In-App Update Checker** — checks `Anudeep1820/Alva` GitHub Releases on launch and shows an in-app popup when a newer version is available, giving users the choice to **Update Now** or **Later**.

## Build

```bash
./gradlew assembleDebug
```

## Releasing a New Version

1. Bump `versionCode` and `versionName` in `app/build.gradle.kts`.
2. Build the APK (`./gradlew assembleDebug`).
3. Create a GitHub Release with tag `v<versionName>` and attach the new `.apk`.
4. All older versions of Alva will automatically notify users on launch.
