# 🐋 KWhale Client

**Native Android music player with KWhale API integration**

[![License: MIT](https://img.shields.io/badge/License-MIT-yellow.svg)](https://opensource.org/licenses/MIT)
[![Android](https://img.shields.io/badge/Android-minSdk%2030-blue.svg?logo=android)](https://developer.android.com)

KWhale Client is a fork of [PixelPlayer](https://github.com/PixelPlayerHQ/PixelPlayer)
that adds KWhale API integration for online search, AI-powered recommendations,
and track acquisition from multiple streaming services.

Warning: This is experimental software, primarily built with AI.

## ✨ Features

### From PixelPlayer (upstream)
- Material 3 Expressive design system
- Jetpack Compose UI with dynamic color
- Media3 ExoPlayer + FFmpeg audio engine
- Subsonic API compatibility (works with Gonic, Navidrome, etc.)
- Multi-value artist tag support
- Lyrics (LRCLIB + Subsonic)
- Equalizer
- Tag editor (chip-based multi-artist)
- Android Auto
- Glance widgets
- Backup/restore
- Sleep timer
- Crossfade transitions

### KWhale additions
- **Online Search** — Search across ICM, Yandex Music, SoundCloud
- **Track Acquire** — Download tracks from online sources to your library
- **AI Recommendations** — "For You" screen with prompt-based playlist generation
- **KWhale Login** — Separate account connection for KWhale API
- **Source Badges** — Visual indicators for track origin (ICM/YM/SC)
- **Download Progress** — Real-time progress bars during acquisition
- **Bluetooth Tag Override** — Custom metadata sent to Bluetooth devices
- **Russian Localization** — Full Russian UI for all KWhale features
- **Tag Override** — Local tag overrides for cloud tracks (no file modification needed)

## 🚀 Installation

### Download APK

Download the latest release from [GitHub Releases](https://github.com/Atte149/kwhale-client/releases).

### Build from source

```bash
git clone https://github.com/Atte149/kwhale-client.git
cd kwhale-client

# Requires JDK 21
JAVA_HOME=/usr/lib/jvm/java-21-openjdk-amd64 ./gradlew assembleRelease

# APK: app/build/outputs/apk/release/app-release.apk
```

### Setup

1. Install KWhale server ([github.com/Atte149/kwhale](https://github.com/Atte149/kwhale))
2. Open KWhale app → Settings → Accounts → Subsonic → Connect
   - Server URL: `https://music.your-domain.com`
   - Username/Password: your Gonic credentials
3. Settings → Accounts → KWhale API → Connect
   - Same server URL, same credentials
4. Library syncs automatically, For You screen loads recommendations

## 🛠 Tech Stack

| Component | Technology |
|-----------|-----------|
| Language | Kotlin 100% |
| UI | Jetpack Compose + Material 3 Expressive |
| Architecture | MVVM + StateFlow/SharedFlow |
| DI | Hilt |
| Database | Room |
| Network | Retrofit + OkHttp + Gson |
| Audio | Media3 ExoPlayer + FFmpeg |
| Images | Coil |
| Async | Kotlin Coroutines & Flow |
| Background | WorkManager |
| Widgets | Glance |

## 🏗 Architecture

```
┌─────────────────────────────────────────────────────────┐
│  KWhale Client (Android, Kotlin/Compose)                  │
├──────────────┬──────────────────────────────────────────┤
│  Subsonic API │  KWhale REST API                          │
│  (Gonic)      │  (FastAPI backend)                        │
│  • Browse     │  • Online search (ICM/Yandex/SoundCloud)  │
│  • Stream     │  • Acquire (download to library)           │
│  • Cover art  │  • Recommendations (AI-powered)            │
│  • Playlists  │  • Lyrics fallback                         │
│  • Scrobble   │  • Playback events                         │
└──────────────┴──────────────────────────────────────────┘
```

## 🔧 Configuration

### KWhale API Service

The KWhale API integration uses a `KwhaleUrlInterceptor` that dynamically
rewrites request URLs based on the saved server URL. This means:

- **Base URL** is a placeholder (`http://localhost:19000/`)
- **Interceptor** reads `base_url` and `token` from SharedPreferences
- **Auth** — Bearer token, obtained via `POST /api/auth/login`
- **Session** — Cached health check (5 min), auto re-login on failure

### ProGuard

KWhale model classes are kept from R8 stripping:
```proguard
-keep class com.theveloper.pixelplay.data.network.kwhale.** { *; }
```

## 📱 Screens

| Screen | Description |
|--------|-------------|
| For You | AI recommendations with prompt input, tabs (hybrid/discovery) |
| Search | Unified search: library + online (ICM/Yandex/SoundCloud) |
| Library | Local tracks with shuffle + upload buttons |
| Online Album | Track list + download all + individual acquire |
| Online Artist | Top tracks + albums + similar artists |
| Settings | Bluetooth tag override, cache library, accounts |
| Tag Editor | Chip-based multi-artist editor |

## 📄 License

MIT License — see [LICENSE](LICENSE).

Based on [PixelPlayer](https://github.com/PixelPlayerHQ/PixelPlayer) by [theovilardo](https://github.com/theovilardo).

## 🔗 Related

- [KWhale Server](https://github.com/Atte149/kwhale) — Backend (FastAPI + Gonic + Celery)
- [PixelPlayer](https://github.com/PixelPlayerHQ/PixelPlayer) — Upstream project
- [Gonic](https://github.com/sentriz/gonic) — Subsonic server
