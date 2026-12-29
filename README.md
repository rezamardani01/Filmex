![Filmex](docs/design/filmex-header.svg)

[English](README.md) · [فارسی](README.fa.md)

[![Build](https://github.com/rezamardani01/Filmex/actions/workflows/build-filmex.yml/badge.svg?branch=development)](https://github.com/rezamardani01/Filmex/actions/workflows/build-filmex.yml)
![Latest](https://img.shields.io/github/v/release/rezamardani01/Filmex)
![Downloads](https://img.shields.io/github/downloads/rezamardani01/Filmex/total)
![Stars](https://img.shields.io/github/stars/rezamardani01/Filmex)
![Forks](https://img.shields.io/github/forks/rezamardani01/Filmex)
![Size](https://img.shields.io/github/repo-size/rezamardani01/Filmex)
![Last commit](https://img.shields.io/github/last-commit/rezamardani01/Filmex/development)
[![MIT](https://img.shields.io/github/license/rezamardani01/Filmex)](LICENSE)

![Android](https://img.shields.io/badge/Android-7.0%2B-197453)
![Kotlin](https://img.shields.io/badge/Kotlin-2.0.21-7040b0)
![Compose](https://img.shields.io/badge/Jetpack-Compose-1760a8)
![Media3](https://img.shields.io/badge/Media3-ExoPlayer-a91835)

# Filmex

**No signup. No subscription. Just cinema.**

Browse movies and series in Persian, find a season or episode, and resume playback on Android. Filmex is developed by Reza Mardani.

[![Download latest APK](https://img.shields.io/badge/Download_APK-Universal-e31d36?style=for-the-badge)](https://github.com/rezamardani01/Filmex/releases/latest/download/Filmex-universal.apk)

**Filmex 1.0.0 · Android 7.0+**

Choose Universal if unsure. Open the APK directly. Source archives and AAB files are for developers. [Installation and updates](INSTALLATION.md) · [Signing certificate](SIGNING.md)

[universal APK](https://github.com/rezamardani01/Filmex/releases/download/v1.0.0/Filmex-v1.0.0-universal.apk) · [arm64-v8a APK](https://github.com/rezamardani01/Filmex/releases/download/v1.0.0/Filmex-v1.0.0-arm64-v8a.apk) · [armeabi-v7a APK](https://github.com/rezamardani01/Filmex/releases/download/v1.0.0/Filmex-v1.0.0-armeabi-v7a.apk) · [x86_64 APK](https://github.com/rezamardani01/Filmex/releases/download/v1.0.0/Filmex-v1.0.0-x86_64.apk) · [x86 APK](https://github.com/rezamardani01/Filmex/releases/download/v1.0.0/Filmex-v1.0.0-x86.apk)

[Release notes](https://github.com/rezamardani01/Filmex/releases/tag/v1.0.0) · [SHA-256](https://github.com/rezamardani01/Filmex/releases/download/v1.0.0/SHA256SUMS.txt) · [AAB](https://github.com/rezamardani01/Filmex/releases/download/v1.0.0/Filmex-v1.0.0.aab)

## Watch and organize

- Browse by genre or country, filter results, and see Persian titles when provided.
- Pick a quality, audio track or subtitle. Swipe horizontally to seek, vertically to change brightness or volume.
- Save favorites and manage two concurrent downloads. Offline support covers compatible authorized files and unprotected single-playlist HLS. Availability depends on providers. Some [legacy video links](SECURITY.md) are unencrypted.
- Keep Play Protect enabled. Stop if it reports harm. No Google approval is claimed.

## On Android 14

[Persian title and poster preview](https://github.com/rezamardani01/Filmex/actions/runs/52538980356) · [Other screens from the previous build](https://github.com/rezamardani01/Filmex/actions/runs/52485528761)

[Search results](docs/screenshots/results.png) · [Compact phone](docs/screenshots/small-home.png) · [Tablet](docs/screenshots/tablet-home.png) · [Android TV](docs/screenshots/tv-home.png)

| Launch | Home | Movies |
|:---:|:---:|:---:|
| [![Launch](docs/screenshots/launch.png)](docs/screenshots/launch.png) | [![Home](docs/screenshots/home.png)](docs/screenshots/home.png) | [![Movies](docs/screenshots/movies.png)](docs/screenshots/movies.png) |

| Series | Genre Browser | Countries |
|:---:|:---:|:---:|
| [![Series](docs/screenshots/series.png)](docs/screenshots/series.png) | [![Genre Browser](docs/screenshots/genre-browser.png)](docs/screenshots/genre-browser.png) | [![Countries](docs/screenshots/countries.png)](docs/screenshots/countries.png) |

| Search | Filters | Movie Details |
|:---:|:---:|:---:|
| [![Search](docs/screenshots/search.png)](docs/screenshots/search.png) | [![Filters](docs/screenshots/filters.png)](docs/screenshots/filters.png) | [![Movie Details](docs/screenshots/movie-details.png)](docs/screenshots/movie-details.png) |

| Series Details | Episodes | Play Quality |
|:---:|:---:|:---:|
| [![Series Details](docs/screenshots/series-details.png)](docs/screenshots/series-details.png) | [![Episodes](docs/screenshots/episodes.png)](docs/screenshots/episodes.png) | [![Play Quality](docs/screenshots/play-quality.png)](docs/screenshots/play-quality.png) |

| Player | Player Audio | Player Subtitles |
|:---:|:---:|:---:|
| [![Player](docs/screenshots/player.png)](docs/screenshots/player.png) | [![Player Audio](docs/screenshots/player-audio.png)](docs/screenshots/player-audio.png) | [![Player Subtitles](docs/screenshots/player-subtitles.png)](docs/screenshots/player-subtitles.png) |

| Downloads | Favorites | Settings |
|:---:|:---:|:---:|
| [![Downloads](docs/screenshots/downloads.png)](docs/screenshots/downloads.png) | [![Favorites](docs/screenshots/favorites.png)](docs/screenshots/favorites.png) | [![Settings](docs/screenshots/settings.png)](docs/screenshots/settings.png) |

| About | Settings Display | Seasons |
|:---:|:---:|:---:|
| [![About](docs/screenshots/about.png)](docs/screenshots/about.png) | [![Settings Display](docs/screenshots/settings-display.png)](docs/screenshots/settings-display.png) | [![Seasons](docs/screenshots/seasons.png)](docs/screenshots/seasons.png) |


[Motion recordings / ویدئوها](BENCHMARK.md#ویدئوها) · [Tests / آزمون‌ها](TESTING.md) · [Performance / عملکرد](PERFORMANCE.md)

## Development · توسعه

Kotlin → Jetpack Compose / Material 3 → ViewModels → repositories · OkHttp / Coil · Media3 · WorkManager

JDK 17 · Android SDK 36 · `./gradlew :app:assembleDebug -PfilmexUniversalDebug`

[Build](DEVELOPMENT.md) · [Design](DESIGN_SYSTEM.md) · [Motion](MOTION_SYSTEM.md) · [Player](PLAYER.md) · [Changelog](CHANGELOG.md) · [Roadmap](ROADMAP.md) · [Contributing](CONTRIBUTING.md) · [Issues](https://github.com/rezamardani01/Filmex/issues/new/choose) · [Security](SECURITY.md) · [Privacy](PRIVACY.md) · [Release](RELEASE.md)

## Credits · مجوز

Filmex by Reza Mardani · Based on [CCloud](https://github.com/code3-dev/CCloud) · [MIT](LICENSE) © 2025 Hossein Pira.

Media and third-party services remain subject to their own rights and terms.
