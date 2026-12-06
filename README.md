![Unfilter Banner](docs/readme/unfilter-banner.png)

# Unfilter

<div align="center">

<a href="https://github.com/r4khul/unfilter/releases">
  <img src="https://img.shields.io/github/downloads/r4khul/unfilter/total?style=for-the-badge&logo=android&label=Downloads&color=3DDC84" alt="Total Downloads"/>
</a>
<a href="https://github.com/r4khul/unfilter/releases/latest">
  <img src="https://img.shields.io/github/v/release/r4khul/unfilter?style=for-the-badge&logo=kotlin&logoColor=white&label=Latest&color=007AFF" alt="Latest Version"/>
</a>
<a href="https://github.com/r4khul/unfilter/stargazers">
  <img src="https://img.shields.io/github/stars/r4khul/unfilter?style=for-the-badge&logo=github&color=FFD700" alt="Stars"/>
</a>
<a href="https://github.com/r4khul/unfilter/blob/main/LICENSE">
  <img src="https://img.shields.io/badge/License-GPLv3-blue?style=for-the-badge&logo=gnu&logoColor=white" alt="License"/>
</a>

<br><br>
<a href="https://play.google.com/store/apps/details?id=com.escapebranch.unfilter">
<img alt="Get it on Google Play" src="https://play.google.com/intl/en_us/badges/static/images/badges/en_badge_web_generic.png" height="60"/>
</a>

</div>

Unfilter is an on-device Android app intelligence tool for understanding what runs on your phone—built natively in **Kotlin** and **Jetpack Compose**.

It fingerprints installed apps using framework signals, APK inspection, and native shared libraries, then pairs that with usage analytics, storage breakdowns, live process telemetry, and hardware sensor streams.

## What It Does

- **App Fingerprinting**: Surfaces Flutter, React Native, Kotlin, Jetpack Compose, Unity, Godot, Xamarin, Capacitor, Ionic, Cordova, and native C/C++ libraries hiding inside installed apps.
- **Deep APK Insights**: Inspects components, permissions, split APKs, signing digests, and framework version clues locally.
- **Task Manager & Battery Impact**: Live CPU/RAM telemetry, per-process CPU sparklines, and background battery wake analysis.
- **Storage & Usage Analytics**: App-level code/data/cache/media breakdowns, tracked screen-time history, and shareable dark-mode cards.
- **Sensor Diagnostics & Deep Link Tester**: Real-time Canvas sensor charts, hardware specs, and URI intent testing.
- **Private by Design**: Zero trackers and zero ad SDKs. Analysis runs on-device.

## Gallery

<p align="center">
  <img src="docs/readme/1.png" width="32%" />
  <img src="docs/readme/2.png" width="32%" />
  <img src="docs/readme/3.png" width="32%" />
</p>
<p align="center">
  <img src="docs/readme/4.png" width="32%" />
  <img src="docs/readme/5.png" width="32%" />
  <img src="docs/readme/6.png" width="32%" />
</p>

## Installation

![How to Install](docs/readme/how-to-install.png)

## Development

Requires **JDK 17** and Android SDK (API 36).

1. **Clone the repository**:
   ```bash
   git clone https://github.com/r4khul/unfilter.git
   ```
2. **Run unit tests and Android lint**:
   ```bash
   ./gradlew :app:testDebugUnitTest :app:lintDebug
   ```
3. **Build Debug or Release APK**:
   ```bash
   ./gradlew :app:assembleDebug
   ./gradlew :app:assembleRelease
   ```
4. **Install on a connected device**:
   ```bash
   ./gradlew :app:installDebug
   ```

For more detailed instructions, check the [Contributing Guide](CONTRIBUTING.md).

## Privacy

- [Privacy Policy](https://unfilter-web.vercel.app/privacy)
- [Terms and Conditions](https://unfilter-web.vercel.app/terms)

## Project Documents

- [**Contributing Guide**](CONTRIBUTING.md): Guidelines for contributing to Unfilter.
- [**Code of Conduct**](CODE_OF_CONDUCT.md): Our community standards and expectations.
- [**Security Policy**](SECURITY.md): How to report security vulnerabilities.
- [**Changelog**](CHANGELOG.md): Detailed history of changes and versions.
- [**License**](LICENSE): GNU General Public License v3.0 (GPL-3.0).
