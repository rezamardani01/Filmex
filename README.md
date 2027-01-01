<div align="center">

<h1><a href="https://github.com/rezamardani01/Filmex/releases/latest"><img src="docs/design/filmex-header.svg" width="100%" alt="Filmex"></a></h1>

<p dir="ltr"><strong>A Persian-language movie and series player for Android phones, tablets and TV.</strong></p>

<a href="https://github.com/rezamardani01/Filmex/releases/latest/download/Filmex-universal.apk"><img src="https://img.shields.io/badge/Download_APK-E11D36?style=for-the-badge&amp;logo=android&amp;logoColor=white" alt="Download the universal APK"></a>
<a href="https://github.com/rezamardani01/Filmex/releases/latest"><img src="https://img.shields.io/github/v/release/rezamardani01/Filmex?style=for-the-badge&amp;label=Filmex&amp;color=34343E" alt="Latest release"></a>

<p dir="ltr"><a href="README.fa.md">فارسی</a> &nbsp; · &nbsp; <a href="https://github.com/rezamardani01/Filmex/releases/latest/download/Filmex-universal.apk">Direct download</a> &nbsp; · &nbsp; <a href="https://github.com/rezamardani01/Filmex/releases">All releases</a> &nbsp; · &nbsp; <a href="INSTALLATION.md">Installation guide</a> &nbsp; · &nbsp; <a href="CHANGELOG.md">Changelog</a></p>
</div>

<div dir="ltr">

<h2>Inside Filmex</h2>

<p>Find a film by its Persian or original title, choose a source and pick up where you left off. No account required.</p>

<table>
<tr>
<td width="33%" align="center"><a href="docs/screenshots/next/navigation.png"><img src="docs/screenshots/next/navigation.png" width="100%" alt="Home"></a><br><b>Home</b></td>
<td width="33%" align="center"><a href="docs/screenshots/movie-details.png"><img src="docs/screenshots/movie-details.png" width="100%" alt="Movie details"></a><br><b>Movie details</b></td>
<td width="33%" align="center"><a href="docs/screenshots/next/my-series.png"><img src="docs/screenshots/next/my-series.png" width="100%" alt="My series"></a><br><b>My series</b></td>
</tr>
</table>

<h2>From discovery to playback</h2>

<ul>
<li><strong>Find a title</strong> — Browse by genre and country, narrow results with filters and save favorites.</li>
<li><strong>Follow a series</strong> — Track watched episodes and opt in to notifications when new episodes arrive.</li>
<li><strong>Watch your way</strong> — Preview trailers, switch quality and audio tracks, or swipe to seek. Picture-in-picture is available on supported devices.</li>
<li><strong>Take it offline</strong> — Pause and resume supported downloads, or limit transfers to Wi-Fi.</li>
</ul>

<details>
<summary><b>More screenshots · filters, episodes, downloads and TV</b></summary>

<table>
<tr>
<td width="33%" align="center"><a href="docs/screenshots/filters.png"><img src="docs/screenshots/filters.png" width="100%" alt="Filters"></a><br><b>Filters</b></td>
<td width="33%" align="center"><a href="docs/screenshots/episodes.png"><img src="docs/screenshots/episodes.png" width="100%" alt="Episodes"></a><br><b>Episodes</b></td>
<td width="33%" align="center"><a href="docs/screenshots/downloads-paused.png"><img src="docs/screenshots/downloads-paused.png" width="100%" alt="Downloads"></a><br><b>Downloads</b></td>
</tr>
</table>

<p align="center"><a href="docs/screenshots/player.png"><img src="docs/screenshots/player.png" width="49%" alt="Player"></a> <a href="docs/screenshots/tv-home.png"><img src="docs/screenshots/tv-home.png" width="49%" alt="Android TV home"></a></p>
<p><a href="docs/screenshots">Browse all screenshots</a></p>
</details>

<h2>Install or update</h2>

<p>For Android 7.0 or later, choose the <strong><a href="https://github.com/rezamardani01/Filmex/releases/latest/download/Filmex-universal.apk">universal APK</a></strong>. It works across supported processor types. To update, install it over the existing official version without uninstalling.</p>

<p><a href="docs/releases/v1.1.5.md">What changed in 1.1.5</a> &nbsp; · &nbsp; <a href="https://github.com/rezamardani01/Filmex/releases/latest">Other APKs</a> &nbsp; · &nbsp; <a href="https://github.com/rezamardani01/Filmex/releases/latest/download/SHA256SUMS.txt">SHA-256 checksums</a> &nbsp; · &nbsp; <a href="SIGNING.md">Signing certificate</a></p>

<blockquote>Media availability, quality and download support depend on the provider. Use only content you have permission to access. HTTP streams and downloads are unencrypted. Prefer HTTPS and use a trusted network.</blockquote>

<h2>Build and contribute</h2>

<p>Filmex uses Kotlin, Jetpack Compose and Media3. To build locally, install Git, JDK 17 and Android SDK 36.</p>

<details>
<summary><b>Build a debug APK</b></summary>

<pre dir="ltr"><code>git clone --branch development https://github.com/rezamardani01/Filmex.git
cd Filmex
./gradlew :app:assembleDebug -PfilmexUniversalDebug</code></pre>

<p>On Windows, use <code dir="ltr">.&#92;gradlew.bat :app:assembleDebug -PfilmexUniversalDebug</code>.</p>
</details>

<p><a href="https://github.com/rezamardani01/Filmex/issues/new/choose">Report a bug or suggest a feature</a> &nbsp; · &nbsp; <a href="CONTRIBUTING.md">Contributing guide</a> &nbsp; · &nbsp; <a href="ROADMAP.md">Roadmap</a></p>

<details>
<summary><b>Project documentation</b></summary>
<ul>
<li><a href="DEVELOPMENT.md">Development</a> &nbsp; · &nbsp; <a href="DESIGN_SYSTEM.md">Design system</a> &nbsp; · &nbsp; <a href="PLAYER.md">Player</a></li>
<li><a href="TESTING.md">Testing</a> &nbsp; · &nbsp; <a href="PERFORMANCE.md">Performance</a> &nbsp; · &nbsp; <a href="RELEASE.md">Releases</a></li>
<li><a href="SECURITY.md">Security</a> &nbsp; · &nbsp; <a href="PRIVACY.md">Privacy</a> &nbsp; · &nbsp; <a href="LICENSE">MIT license</a></li>
</ul>
</details>

<hr>
<p align="center">Filmex developer <b><a href="https://github.com/rezamardani01">Reza Mardani</a></b> &nbsp; · &nbsp; <a href="LICENSE">Open source under MIT</a></p>
</div>
