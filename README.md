<div align="center">

<img src="app/src/main/res/drawable-nodpi/filmex_symbol.png" width="130" alt="Filmex Logo">

# Filmex

### Your cinema, reimagined.

A modern, free and open-source Android application for discovering, watching and organizing movies and TV series in Persian.

**No registration. No subscription. Just cinema.**

<br>

<a href="https://github.com/rezamardani01/Filmex/releases/latest/download/Filmex-universal.apk">
  <img src="https://img.shields.io/badge/Download_APK-E50914?style=for-the-badge&logo=android&logoColor=white" alt="Download APK">
</a>
<a href="README.fa.md">
  <img src="https://img.shields.io/badge/Persian_Edition-212121?style=for-the-badge" alt="Persian Edition">
</a>

<br><br>

[![Release](https://img.shields.io/github/v/release/rezamardani01/Filmex?style=flat-square&color=E50914&label=Release)](https://github.com/rezamardani01/Filmex/releases/latest)
[![Downloads](https://img.shields.io/github/downloads/rezamardani01/Filmex/total?style=flat-square&color=E50914)](https://github.com/rezamardani01/Filmex/releases)
[![Stars](https://img.shields.io/github/stars/rezamardani01/Filmex?style=flat-square&color=E50914)](https://github.com/rezamardani01/Filmex/stargazers)
[![License](https://img.shields.io/badge/License-MIT-E50914?style=flat-square)](LICENSE)

[Features](#features) · [Screenshots](#screenshot-gallery) · [Installation](#installation) · [Development](#development) · [Contributing](#contributing)

</div>

---

## About Filmex

Filmex is an open-source Android application focused on delivering a simple, visually refined and enjoyable entertainment experience for Persian-speaking audiences.

Built with modern Android technologies, Filmex brings content discovery, video playback, offline downloads and personal favorites together in one unified application.

## Features

| Feature | Description |
| :--- | :--- |
| 🎬 Content discovery | Explore movies and TV series across different categories. |
| 🔍 Advanced search | Find content using combined search filters. |
| 🌍 Smart filters | Discover content by genre, country and release year. |
| 🎨 Modern interface | Cinematic dark design with smooth transitions. |
| ▶️ Integrated video player | Select playback quality, audio tracks and subtitles. |
| 👆 Gesture controls | Adjust playback position, brightness and volume. |
| 📥 Download manager | Manage up to two concurrent downloads. |
| 📺 Offline playback | Watch compatible downloaded content offline. |
| ❤️ Favorites | Organize your favorite movies and series. |
| ⏯️ Resume playback | Continue watching from where you left off. |
| 📱 Adaptive interface | Designed for different Android screen sizes. |
| 🔓 No account required | No registration or subscription required. |
| 💻 Open source | Explore, modify and contribute to the source code. |

## What’s new in Filmex 1.1.5

[Release notes](docs/releases/v1.1.5.md) · [Installation and signing details](RELEASE.md)

Movie, series, season and episode previews now use the same network transport as full playback. Direct HTTP links retain their scheme across hosts. HTTPS certificates remain verified. HTTP is unencrypted, so use a trusted network.

- Direct HTTP downloads retain their original scheme across hosts. HTTP is unencrypted. Use trusted networks. HTTPS never falls back to HTTP.
- Movie and episode quality labels omit file sizes, download prompts and stray resolutions.
- Search now has smoother transitions and no country carousel. Countries remain available on Home.
- **Media links** support encoded parentheses on eligible rejected paths. Certificate date errors offer clock settings and alternate servers when available.
- **Picture-in-picture** is available on supported phones and tablets running Android 8 or later. Use the player’s window icon. Automatic entry when leaving the player is optional and off by default.
- **My Series** collects shows you follow from their details pages. Check progress, resume the next episode and manage alerts independently of favorites. “Watched” means every episode currently in the catalogue has been watched.
- **Episode alerts** use a periodic check about every six hours and an extra check on app entry when the data has expired. Android may defer work. Choose Wi-Fi only, check manually or mute individual shows. New episodes remain visible in the library if notifications are denied.
- **Archives** let you choose a genre, country or server order. Additional filters and local sorting apply to loaded pages and appear when relevant data is available. Load the next page to expand those results.
- **Playback recovery** lets you select another source after a failure when one is available. The copyable diagnostic leaves out media links and request data.

The [device checks](TESTING.md), [measurements](PERFORMANCE.md) and [transport restrictions](SECURITY.md) describe what has been verified. Playback from some legacy video servers may time out on certain networks.

### Screenshot gallery

Captured on Android emulators. The notification test delayed one real catalogue episode ID in local state. The color bars are a silent playback test pattern. The certificate error comes from a controlled test endpoint.

<div align="center">

<a href="docs/screenshots/next/navigation.png"><img src="docs/screenshots/next/navigation.png" width="150" alt="Floating navigation"></a>
<a href="docs/screenshots/next/follow.png"><img src="docs/screenshots/next/follow.png" width="150" alt="Follow a series"></a>
<a href="docs/screenshots/next/my-series.png"><img src="docs/screenshots/next/my-series.png" width="150" alt="My Series"></a>
<a href="docs/screenshots/next/notification.png"><img src="docs/screenshots/next/notification.png" width="150" alt="Episode notification"></a>

Floating navigation · Follow a series · My Series · Episode notification

</div>

<div align="center">

<a href="docs/screenshots/next/genre.png"><img src="docs/screenshots/next/genre.png" width="150" alt="Genre"></a>
<a href="docs/screenshots/next/sort.png"><img src="docs/screenshots/next/sort.png" width="150" alt="Archive and local order"></a>
<a href="docs/screenshots/next/advanced.png"><img src="docs/screenshots/next/advanced.png" width="150" alt="Advanced filters"></a>
<a href="docs/screenshots/next/combined.png"><img src="docs/screenshots/next/combined.png" width="150" alt="Active filters"></a>

Genre · Archive and local order · Advanced filters · Active filters

</div>

<div align="center">

<a href="docs/screenshots/next/pip.png"><img src="docs/screenshots/next/pip.png" width="305" alt="Picture-in-picture"></a>
<a href="docs/screenshots/next/player-error.png"><img src="docs/screenshots/next/player-error.png" width="305" alt="Playback error and alternative source"></a>

Picture-in-picture on a tablet · [Phone window controls](docs/screenshots/next/pip-controls.png) · Playback error and alternative source

</div>

## Earlier screenshots

<div align="center">

<img src="docs/screenshots/home.png" width="185" alt="Home">
<img src="docs/screenshots/movies.png" width="185" alt="Movies">
<img src="docs/screenshots/series.png" width="185" alt="TV Series">

**Home · Movies · TV Series**

<br>

<img src="docs/screenshots/search.png" width="185" alt="Search">
<img src="docs/screenshots/movie-details.png" width="185" alt="Movie Details">
<img src="docs/screenshots/episodes.png" width="185" alt="Episodes">

**Search · Movie Details · Episodes**

</div>

<details>
<summary><b>View more screenshots</b></summary>

<br>

<div align="center">

<img src="docs/screenshots/genre-browser.png" width="175" alt="Genres">
<img src="docs/screenshots/countries.png" width="175" alt="Countries">
<img src="docs/screenshots/filters.png" width="175" alt="Filters">

<br>

<img src="docs/screenshots/downloads.png" width="175" alt="Downloads">
<img src="docs/screenshots/favorites.png" width="175" alt="Favorites">
<img src="docs/screenshots/settings.png" width="175" alt="Settings">

<br>

<img src="docs/screenshots/player.png" width="550" alt="Video Player">

</div>

- [Tablet interface](docs/screenshots/tablet-home.png)
- [Android TV interface](docs/screenshots/tv-home.png)
- [Compact phone interface](docs/screenshots/small-home.png)

</details>

## Installation

<div align="center">

<a href="https://github.com/rezamardani01/Filmex/releases/latest/download/Filmex-universal.apk">
  <img src="https://img.shields.io/badge/Download_Latest_Version-E50914?style=for-the-badge&logo=android&logoColor=white" alt="Download Latest Version">
</a>

<br>

[All releases](https://github.com/rezamardani01/Filmex/releases) · [Installation guide](INSTALLATION.md)

</div>

1. Download the latest APK from GitHub.
2. Verify the file and signing certificate.
3. Install Filmex on your Android device.
4. Launch the application.

### System Requirements

| Requirement | Details |
| :--- | :--- |
| Operating system | Android 7.0 or later |
| Architectures | ARM64, ARMv7, x86, x86-64 |
| Application ID | `com.filmex.app` |
| Account | Not required |
| Subscription | Not required |
| Internet connection | Required for online content |

> Download Filmex only from its official repository. Keep Google Play Protect enabled and verify the release checksum and signing certificate.

[Signing information](SIGNING.md)

## Technology Stack

<div align="center">

![Android](https://img.shields.io/badge/Android-202124?style=for-the-badge&logo=android&logoColor=3DDC84)
![Kotlin](https://img.shields.io/badge/Kotlin-202124?style=for-the-badge&logo=kotlin&logoColor=7F52FF)
![Compose](https://img.shields.io/badge/Jetpack_Compose-202124?style=for-the-badge&logo=jetpackcompose&logoColor=4285F4)
![Gradle](https://img.shields.io/badge/Gradle-202124?style=for-the-badge&logo=gradle&logoColor=white)

</div>

| Technology | Purpose |
| :--- | :--- |
| Kotlin | Programming language |
| Jetpack Compose | Declarative user interface |
| Material 3 | Design system |
| Media3 and ExoPlayer | Video playback |
| OkHttp | Networking |
| Coil | Image loading |
| WorkManager | Background tasks |
| Gradle | Build automation |

## Development

### Prerequisites

- Android Studio
- JDK 17
- Android SDK 36
- Git

### Build from Source

```bash
git clone https://github.com/rezamardani01/Filmex.git
cd Filmex
./gradlew :app:assembleDebug -PfilmexUniversalDebug
```

See the [development guide](DEVELOPMENT.md) for additional information.

## Documentation

| Document | Description |
| :--- | :--- |
| [Changelog](CHANGELOG.md) | Release history |
| [Roadmap](ROADMAP.md) | Future development plans |
| [Development](DEVELOPMENT.md) | Build instructions |
| [Design System](DESIGN_SYSTEM.md) | Interface design |
| [Testing](TESTING.md) | Testing procedures |
| [Performance](PERFORMANCE.md) | Performance documentation |
| [Security](SECURITY.md) | Security policy |
| [Privacy](PRIVACY.md) | Privacy information |
| [Release Process](RELEASE.md) | Release workflow |

## Contributing

Contributions are welcome.

- Report bugs
- Suggest new features
- Improve performance
- Improve documentation
- Submit pull requests

[Report an issue](https://github.com/rezamardani01/Filmex/issues/new/choose) · [Contribution guidelines](CONTRIBUTING.md)

## Content and Availability

Content availability, streaming quality and download compatibility depend on third-party providers.

Only access content that you are authorized to use. The application's open-source license does not grant rights to third-party media.

Some legacy video links may use unencrypted connections. See the [security documentation](SECURITY.md) for details.

## Credits and License

**Filmex Development and Redesign**

[Reza Mardani](https://github.com/rezamardani01)

**Original Project**

[CCloud](https://github.com/code3-dev/CCloud) by Hossein Pira.

Filmex is distributed under the [MIT License](LICENSE), preserving the original copyright and license notice.

---

<div align="center">

<img src="app/src/main/res/drawable-nodpi/filmex_symbol.png" width="65" alt="Filmex">

### Filmex

Free. Open source. Community driven.

If you enjoy Filmex, consider giving the project a ⭐.

[Repository](https://github.com/rezamardani01/Filmex) · [Download](https://github.com/rezamardani01/Filmex/releases/latest) · [Issues](https://github.com/rezamardani01/Filmex/issues)

</div>
