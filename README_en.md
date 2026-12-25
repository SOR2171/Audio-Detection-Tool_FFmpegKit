# Audio Detection Tool

<img src="./desktopApp/icons/icon.png" alt="logo" align="right" width="135">

**Audio Detection Tool (ADT)**

![](https://img.shields.io/badge/Linux-FCC624?style=&logo=linux&logoColor=black)
![](https://img.shields.io/badge/Windows-10/11-2376bc?style=flat&logo=windows&logoColor=ffffff)
![](https://img.shields.io/badge/MacOS-333?style=flat&logo=apple&logoColor=ffffff)
![](https://img.shields.io/badge/Android-3DDC84?style=flat&logo=android&logoColor=white)

![](https://img.shields.io/github/license/sor2171/Audio-Detection-Tool_FFmpegKit.svg)
![](https://img.shields.io/badge/Kotlin_Multiplatform-7F52FF?style=flat&logo=kotlin&logoColor=white)

([简体中文](README.md) / English)

## Overview

**Audio Detection Tool (ADT)** is a cross-platform audio detection and analysis application built with Kotlin Multiplatform and Compose Multiplatform, providing real-time pitch detection and spectrum visualization.

- Acoustic analysis algorithms are powered by [KaudioAnalyser](https://github.com/SOR2171/KaudioAnalyser).
- Audio decoding, encoding, filtering, and probing are powered by [FFmpeg-Kit_KMP](https://github.com/SOR2171/FFmpeg-Kit_KMP) with a custom **audio-only LGPL-3.0 FFmpeg** build (see the dedicated guide 👉 **[FFmpeg Integration & Build Guide](./docs/FFMPEG_en.md)**).

### Supported Platforms

|   OS    |           Architecture           |
|:-------:|:--------------------------------:|
| Windows |              x86_64              |
|  Linux  |              x86_64              |
|  macOS  |              arm64               |
| Android | arm64-v8a / armeabi-v7a / x86_64 |

## Features

- Real-time pitch detection (FFT & YIN algorithms)
- Real-time spectrum visualization
- Cross-platform audio-only FFmpeg / FFprobe pipeline

### Planned Features

- Audio recording & export
- Local audio file import & offline analysis

## Project Structure

```text
AudioDetectionTool/
├── androidApp/                   # Android entry point, packaging & instrumentation tests
├── desktopApp/                   # Desktop (JVM) entry point, Compose Hot Reload & installers
├── shared/                       # Shared KMP business logic & Compose UI
│   └── src/commonMain/.../core/  # PitchDetector, SpectrumAnalyzer & unified FFmpegRunner
├── third_party/
│   ├── FFmpeg-Kit_KMP/           # FFmpegKit KMP wrapper (via Gradle includeBuild)
│   └── KaudioAnalyser/           # Acoustic analysis library (via Gradle includeBuild)
├── docs/
│   ├── FFMPEG.md                 # FFmpeg Integration & Build Guide (Chinese)
│   └── FFMPEG_en.md              # FFmpeg Integration & Build Guide (English)
├── settings.gradle.kts           # Composite includeBuild & audio-only FFmpeg build config
└── build.gradle.kts              # Root ffmpeg task group & pre-build native auto-check
```

## Quick Start

### 1. Clone with Submodules

```bash
git clone --recurse-submodules https://github.com/SOR2171/Audio-Detection-Tool_FFmpegKit.git
cd Audio-Detection-Tool_FFmpegKit
```

If already cloned without submodules:

```bash
git submodule update --init --recursive
```

### 2. Prepare FFmpeg Native Libraries

Root Gradle automatically checks inner `FFmpeg-Kit_KMP` native artifacts before building or testing: if missing or outdated, it triggers Docker compilation automatically; if already built and up to date, it skips immediately.

> First-time custom compilation requires Docker and a `GH_TOKEN` / `GITHUB_TOKEN` environment variable. For full details, configuration options, and tasks, see 👉 **[FFmpeg Integration & Build Guide](./docs/FFMPEG_en.md)**.

### 3. Build & Run

- **Run Desktop (JVM)**:
  ```bash
  # macOS / Linux
  ./gradlew :desktopApp:run
  # Windows
  .\gradlew.bat :desktopApp:run
  ```
- **Run Desktop with Compose Hot Reload**:
  ```bash
  # macOS / Linux
  ./gradlew :desktopApp:hotRun
  # Windows
  .\gradlew.bat :desktopApp:hotRun
  ```
- **Build Android Debug APK**:
  ```bash
  # macOS / Linux
  ./gradlew :androidApp:assembleDebug
  # Windows
  .\gradlew.bat :androidApp:assembleDebug
  ```
- **Run Audio-Only JVM Tests**:
  ```bash
  # macOS / Linux
  ./gradlew :shared:jvmTest
  # Windows
  .\gradlew.bat :shared:jvmTest
  ```

## License

This project is licensed under the **[GNU Lesser General Public License v3.0 (LGPL-3.0)](./LICENSE)**, aligned with the bundled audio-only LGPL-3.0 FFmpeg / FFmpegKit shared libraries.
