# Raga Radio

100% standalone, serverless native Android internet radio app (`in.satishyadav.ragaradio`) built with Jetpack Compose, Material 3, AndroidX Media3, Room, DataStore, Retrofit, and Coil 3, configured for cloud compilation via GitHub Actions.

## Key Features
- **Media3 Streaming Engine (`1.11.1`):** `RadioPlaybackService` (`MediaSessionService`) with ExoPlayer + HLS (`media3-exoplayer-hls`), background playback, notification controls, ICY metadata display, sleep timer, and cleartext HTTP stream support (`network_security_config.xml`).
- **5-Family Paired Day/Night Theme Engine:**
  1. **Coffee** (Default) — *Latte* / *Espresso*
  2. **Aquatic Blue** — *Mist* / *Abyss*
  3. **Lavender** — *Lilac* / *Velvet*
  4. **Emerald Sage** — *Mint* / *Forest*
  5. **Crimson Slate** — *Alabaster* / *Obsidian*
- **Automatic 06:00 / 18:00 Scheduler + Manual Controls:** Switches automatically between Daylight (06:00–17:59) and Night (18:00–05:59), with an instant top-bar Day/Night toggle and a DataStore-persisted Theme Palette Picker.
- **Discovery & Local Persistence:** Radio Browser API integration (`Retrofit 2.11` + `Kotlinx Serialization 1.8`) with curated offline fallback stations, custom stream support, Room `2.7.1` (KSP) favorites & recently played history, and Coil `3.1.0` station favicons.

## Cloud Build (GitHub Actions)
Every push or pull request to `main` runs `.github/workflows/build-apk.yml` on `ubuntu-latest` with Temurin JDK 21:
1. `./gradlew testDebugUnitTest --no-daemon`
2. `./gradlew assembleDebug --no-daemon`
3. Packages `raga-radio.apk` and `raga-radio.apk.sha256` as downloadable workflow artifacts.
