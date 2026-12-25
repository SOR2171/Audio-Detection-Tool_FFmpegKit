# FFmpeg Integration & Audio-Only Build Guide

([简体中文](FFMPEG.md) / English)

AudioDetectionTool integrates [FFmpeg-Kit_KMP](https://github.com/SOR2171/FFmpeg-Kit_KMP) (backed by [ffmpeg-kit-builders](https://github.com/akashskypatel/ffmpeg-kit-builders)) via a Git submodule and Gradle composite build (`includeBuild("third_party/FFmpeg-Kit_KMP")`), configured with a custom **audio-only LGPL-3.0 FFmpeg** build.

---

## 1. Architecture & Kotlin Entry Point

- **Unified API**: [FFmpegRunner.kt](../shared/src/commonMain/kotlin/com/github/sor2171/audiodetectiontool/core/utils/FFmpegRunner.kt) delegates directly to `io.github.sor2171.ffmpegkitkmp.FFmpegRunner`:
  - `FFmpegRunner.execute(cmd: String): Int` (`0` on success)
  - `FFmpegRunner.executeWithOutput(vararg cmd: String): String?`
  - `FFmpegRunner.ffprobe(vararg cmd: String): String?`
- **No Duplicate Native Wrappers**: Android receives the compiled AAR (`arm64-v8a` / `armeabi-v7a` / `x86_64`) directly from `FFmpeg-Kit_KMP`; Desktop JVM loads the bundled shared library (`ffmpegkit.dll` / `libffmpegkit.so` / `libffmpegkit.dylib`) via JNA.

---

## 2. Audio-Only Configuration

ADT's FFmpeg build parameters are defined directly in root [settings.gradle.kts](../settings.gradle.kts) under `gradle.extra["ffmpegKitConfig"]`:

- **License & Variant**: `bundle = "base"`, `license = "lgpl"`, `nonfree = false`
- **Stripped Components**: `--disable-everything`, `--disable-autodetect`, `--disable-network`, `--disable-hwaccels`, `--disable-devices`, `--disable-programs`, plus explicit disabling of video/hwaccel/TLS system libs (`openssl`, `alsa`, `mediacodec`, `d3d11va`, `d3d12va`, `dxva2`, `schannel`, `mediafoundation`, `avfoundation`, `videotoolbox`, etc.)
- **Enabled Audio Capabilities**:
  - External audio libs (LGPL/BSD-compatible): `libmp3lame`, `libopus`, `libvorbis`, `libsoxr`
  - Comprehensive audio codecs: PCM family, MP1/MP2/MP3, AAC/AAC-LATM, FLAC, ALAC, Vorbis, Opus, WMA, APE, WavPack, AMR-NB/WB, AC3/EAC3, DTS/DCA, TrueHD/MLP, TTA, TAK, Shorten, MPC, DSD, ADPCM, G.722/G.726, GSM, etc.
  - Audio containers & parsers: WAV, MP3, FLAC, OGG/Opus, AAC/ADTS, MP4/M4A/MOV, Matroska/MKA, ASF, AIFF, CAF, APE, WV, AMR, AC3/EAC3, DTS, DSF, AU, etc.
  - Audio processing & analysis filters: `aresample`, `aformat`, `astats`, `ebur128`, `silencedetect`, `loudnorm`, `highpass`, `lowpass`, `bandpass`, `equalizer`, `compand`, `volume`, `pan`, `channelsplit`, `amerge`, `amix`, `atrim`, `apad`, `atempo`, etc.
  - Local I/O protocols: `file`, `pipe`, `fd`

### Measured Binary Size Reduction

| Artifact                     | Upstream Prebuilt | Custom Audio-Only |
|:-----------------------------|:-----------------:|:-----------------:|
| Windows `ffmpegkit.dll`      |      53.4 MB      |    **22.2 MB**    |
| JVM `ffmpeg-kit-kmp-jvm.jar` |      16.5 MB      |    **6.6 MB**     |
| Android AAR (all 3 ABIs)     |         —         |    **12.0 MB**    |

---

## 3. Dual-Mode Build & Automatic Pre-Build Check

### Dual-Mode Behavior (`FFmpeg-Kit_KMP`)
- **Default (no custom compile parameters)**: Downloads prebuilt binaries directly from GitHub Release over HTTPS without starting Docker.
- **Custom parameters present**: Automatically launches **Docker** to compile custom FFmpeg & FFmpegKit from source.

### Automatic Pre-Build Check (ADT Root Gradle)
Root [build.gradle.kts](../build.gradle.kts) wires `:shared` (JVM) and `:desktopApp` to `:FFmpeg-Kit_KMP:ensureHostNativeLib`, and `:androidApp:preBuild` to `:FFmpeg-Kit_KMP:ensureAndroidNativeLib`:
- If the native binary already exists and matches `configHash`: **immediately `SKIPPED`**.
- If missing or configuration changed: **compiles automatically** before continuing the build.

---

## 4. Prerequisites for First-Time Source Compilation

1. **Docker Desktop** running (Windows / Linux; macOS builds natively on a macOS host without Docker).
2. **`GH_TOKEN` or `GITHUB_TOKEN` environment variable** (used inside the container by `gh` CLI to fetch upstream `*-deps` archives):
   - Windows PowerShell (if already logged in via `gh auth login`):
     ```powershell
     [Environment]::SetEnvironmentVariable("GH_TOKEN", (gh auth token), "User")
     ```
     Restart your IDE and terminal afterwards.
   - Or generate a GitHub Fine-grained PAT with **Public Repositories (read-only)** access and set `GH_TOKEN`.

---

## 5. Gradle Tasks

Run from the ADT repository root (use `.\gradlew.bat` on Windows):

| Command                                     | Description                                                             |
|:--------------------------------------------|:------------------------------------------------------------------------|
| `./gradlew printFfmpegBuildConfig`          | Print resolved mode, configure flags, `configHash`, and artifact status |
| `./gradlew dryRunFfmpegNativeBuild`         | Dry-run build flags or Release download URLs without compiling          |
| `./gradlew ensureHostFfmpegNativeLib`       | Check host JVM library; skip if ready, otherwise build                  |
| `./gradlew ensureAndroidFfmpegNativeLib`    | Check Android AAR; skip if ready, otherwise build                       |
| `./gradlew buildWindowsFfmpegNativeLib`     | Compile Windows x86_64 `ffmpegkit.dll` via Docker                       |
| `./gradlew buildLinuxFfmpegNativeLib`       | Compile Linux x86_64 `libffmpegkit.so` via Docker                       |
| `./gradlew buildAndroidFfmpegNativeLib`     | Compile Android 3-ABI AAR via Docker                                    |
| `./gradlew buildMacosFfmpegNativeLib`       | Compile macOS arm64 `libffmpegkit.dylib` on macOS host                  |
| `./gradlew downloadReleaseFfmpegNativeLibs` | Explicitly download prebuilt binaries from GitHub Release               |
| `./gradlew cleanFfmpegNativeLibs`           | Remove staged native libraries, AARs, and manifest                      |

> **Quick local workaround without Docker**: Run `./gradlew downloadReleaseFfmpegNativeLibs -PnativeTargets=windows` and pass `-PverifyNativeFingerprint=false` to temporarily skip source fingerprint verification.

---

## 6. Audio-Only Tests

- **JVM Tests**:
  - [FFmpegTest.kt](../shared/src/commonTest/kotlin/FFmpegTest.kt): Verifies `-version`, audio codecs (`pcm_s16le`, `flac`, `mp3`, `aac`), and audio filters (`aresample`, `astats`) via targeted `-h` queries.
  - [AudioFFmpegJvmTest.kt](../shared/src/jvmTest/kotlin/AudioFFmpegJvmTest.kt): Generates a 440 Hz sine WAV → `aresample=48000,astats` → encodes FLAC → verifies stream metadata with `ffprobe` → decodes back to null.
  ```bash
  ./gradlew :shared:jvmTest
  ```
- **Android Instrumentation Tests**:
  - [FFmpegTestForAndroid.kt](../androidApp/src/androidTest/kotlin/FFmpegTestForAndroid.kt): Runs version, codec, and end-to-end WAV → FLAC → `ffprobe` tests in `cacheDir`.
  ```bash
  ./gradlew :androidApp:connectedDebugAndroidTest
  ```

---

## 7. Licensing & Constraints

- Both AudioDetectionTool and the custom FFmpeg / FFmpegKit build are licensed under **LGPL-3.0** ([LICENSE](../LICENSE)).
- Enabled external audio libraries are LGPL/BSD-compatible: `libmp3lame` (LGPL), `libsoxr` (LGPL), `libopus` (BSD-3-Clause), `libvorbis` (BSD-3-Clause).
- Do not pass `--disable-avdevice` or `--disable-swscale` (or disable any of the 7 core FFmpeg static libraries hardcoded in upstream `FFmpegKit/CMakeLists.txt`); use `--disable-devices` instead.
