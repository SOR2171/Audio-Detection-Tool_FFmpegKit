# ADT

<img src="./desktopApp/icons/icon.png" alt="logo" align="right" width="135">

**Audio Detection Tool**

![](https://img.shields.io/badge/Linux-FCC624?style=&logo=linux&logoColor=black)
![](https://img.shields.io/badge/Windows-10/11-2376bc?style=flat&logo=windows&logoColor=ffffff)
![](https://img.shields.io/badge/MacOS-333?style=flat&logo=apple&logoColor=ffffff)
![](https://img.shields.io/badge/Android-3DDC84?style=flat&logo=android&logoColor=white)

![](https://img.shields.io/github/license/sor2171/Audio-Detection-Tool_FFmpegKit.svg)
![](https://img.shields.io/badge/Kotlin_Multiplatform-7F52FF?style=flat&logo=kotlin&logoColor=white)

([简体中文](README.md) / English)

## Overview

**ADT (Audio Detection Tool)** is a cross-platform audio detection and analysis application built with Kotlin Multiplatform and Compose Multiplatform, supporting both **real-time microphone analysis** and **offline audio file analysis** (pitch, 88-key spectrogram, broadcast & acoustic loudness).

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

### Real-Time Analysis

- **Real-Time Pitch Detection**: YIN fundamental frequency detection with precision cent tuning gauge, adjustable reference pitch (A4), and Scientific / Helmholtz / Solfège notation styles.
- **Real-Time Loudness Analysis**:
  - **Digital Levels & Dynamics**: `RMS (dBFS)`, `Sample Peak`, 4x oversampled `True Peak (dBTP)`, `Crest Factor`, and `PLR`.
  - **International Loudness Standards**: ITU-R BS.1770-4 / EBU R128 / ATSC A/85 Momentary (`M`), Short-term (`S`), dual-gated Integrated (`I`), Loudness Range (`LRA`), and peak-hold stats with `LUFS / LKFS` toggle and target presets (`EBU R128 -23`, `ATSC A/85 -24`, `Streaming -14`, `Podcast -16`).
  - **IEC 61672-1 Frequency Weightings & Approx. SPL**: `A / C / Z` weighted levels with `Leq / Lmax / Lpeak` and adjustable calibration offset (`0 dBFS = +offset dB SPL`, default `94 dB`, range `60–130 dB`).
  - **Live Trend Chart**: Rolling 60-second `M` / `S` / `RMS` loudness curve with target reference line.
- **Real-Time Spectrum Analysis**: Live 88-key piano-aligned (A0–C8) spectrogram heatmap with octave markers.

### File Analysis & Management

- **File Spectrogram & Playback**: Import local `WAV / MP3 / FLAC / OGG / M4A / AAC / OPUS / AIFF / AU / WMA` files, inspect them on a viewport-on-demand 88-key STFT spectrogram timeline with zoom, pan, tap-to-seek playback, and live melody pitch tracking.
- **File Loudness Analysis**: Preserves original multi-channel balance (stereo/mono) to measure full files or selected ranges, featuring an interactive loudness timeline with curve toggles, draggable range handles, cursor readout, and synchronized playback.
- **Smart Decoding & Temp Cache Control**: Native zero-temp-file decoding for `WAV / MP3 / AU / AIFF` via Kodio, with compact audio-only FFmpeg transcoding for other formats; configurable cleanup policy (`Auto on Switch` by default, `Auto after Parse`, or `Manual`).
- **Cross-Platform Audio-Only FFmpeg / FFprobe Pipeline**: Stripped LGPL-3.0 native binaries without video/network/hardware-acceleration overhead.

### Planned Features

- Audio recording & export
- Analysis report export

## Project Structure

```text
AudioDetectionTool/
├── androidApp/                         # Android entry point, packaging & instrumentation tests
├── desktopApp/                         # Desktop (JVM) entry point, Compose Hot Reload & installers
├── shared/                             # Shared KMP business logic & Compose UI
│   └── src/commonMain/.../
│       ├── core/service/               # PitchDetector, SpectrumAnalyzer, AudioFileDecoder, AudioFileAnalyzer, TempFileManager
│       ├── core/utils/                 # Unified FFmpegRunner, DSP helpers & formatters
│       └── ui/screens/                 # Pitch, Realtime Loudness, Spectrum, File Spectrogram, File Loudness, Tools Hub
├── third_party/
│   ├── FFmpeg-Kit_KMP/                 # FFmpegKit KMP wrapper (via Gradle includeBuild)
│   └── KaudioAnalyser/                 # Pure-Kotlin acoustic & loudness analysis library (via Gradle includeBuild)
├── docs/
│   ├── FFMPEG.md                       # FFmpeg Integration & Build Guide (Chinese)
│   └── FFMPEG_en.md                    # FFmpeg Integration & Build Guide (English)
├── settings.gradle.kts                 # Composite includeBuild & audio-only FFmpeg build config
└── build.gradle.kts                    # Root ffmpeg task group & pre-build native auto-check
```

## Quick Start

> **Requirement**: The project targets **JDK 25** (automatically provisioned via Gradle Toolchain / Foojay; Android bytecode remains `JVM_17`).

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
