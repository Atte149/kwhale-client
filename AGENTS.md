# AGENTS.md — KWhale Client (PixelPlayer fork)

## Контекст

Форк [PixelPlayer](https://github.com/PixelPlayerHQ/PixelPlayer) — native Android (Kotlin + Jetpack Compose + Material 3 Expressive).
Превращён в клиент KWhale: Navidrome (Subsonic) для библиотеки + KWhale API для online search/recommendations/acquire.

## Канон

- Рабочее дерево: `~/pixelplayer`, ветка **`kwhale-fork`**
- Remote: **forgejo** (git.dueattendant149.org/Atte149/pixelplayer)
- `applicationId`: `org.dueattendant149.kwhale`
- Keystore: `kwhale-release.jks` (password: `melorise`, alias: `kwhale`)
- minSdk 30, targetSdk 37, compileSdk 37
- Java 21

## Сборка

```bash
cd ~/pixelplayer
JAVA_HOME=/usr/lib/jvm/java-21-openjdk-amd64 ./gradlew assembleRelease
# APK: app/build/outputs/apk/release/app-release.apk

# Деплой (как kwhale-client):
cp app/build/outputs/apk/release/app-release.apk /files/apps/public/download/kwhale-client.apk
cp app/build/outputs/apk/release/app-release.apk /files/apps/repo/android/kwhale-client/releases/kwhale-client-<ver>-<code>.apk
cp app/build/outputs/apk/release/app-release.apk /files/apps/uploads/kwhale-client/kwhale-client-<ver>.apk
```

## Архитектура

- MVVM + StateFlow/SharedFlow
- DI: Hilt
- DB: Room (42 миграции от upstream — НЕ ломать)
- Network: Retrofit + OkHttp
- Audio: Media3 ExoPlayer + FFmpeg
- Image: Coil
- Multi-provider: Navidrome (Subsonic), Jellyfin, Netease, QQ Music, Telegram, Google Drive
- **KWhale provider** (наш): `data/network/kwhale/` + `data/kwhale/` + `presentation/kwhale/`

## KWhale API

Бекенд: `/files/kwhale/server/` (FastAPI + Celery + PostgreSQL)
- Base URL: `http://192.168.1.119:19000` (LAN) / `https://api.dueattendant149.org` (WAN)
- Auth: Bearer token (Subsonic password-based)
- Endpoints:
  - `GET /api/search?q=&scope=online&type=all` — unified search
  - `GET /api/online/album/{provider}/{id}` — online album detail
  - `GET /api/online/artist/{provider}/{id}` — online artist detail
  - `GET /api/online/resolve/{provider}/{id}` — stream URL
  - `POST /api/discover/acquire` — download to library
  - `GET /api/discover/acquire/{task_id}` — poll status
  - `GET /api/recs?type=hybrid` — recommendations
  - `POST /api/recs/prompt` — prompt-based recs
  - `POST /api/events` — playback events
  - `GET /api/lyrics/{navidrome_id}` — lyrics fallback
  - `GET /api/vibe/{navidrome_id}` — BPM/energy/valence

## Правила

- **НЕ ломать upstream Room миграции** — добавлять новые, не менять существующие
- **Изменения изолировать** — новые файлы в `data/kwhale/`, `data/network/kwhale/`, `presentation/kwhale/`
- **Минимально трогать upstream файлы** — только точечные изменения для интеграции
- **Стиль UI** — PixelPlayer Material 3 Expressive, не Flutter-стиль
- **Не коммитить** без явной просьбы
