# FFmpeg 集成与纯音频编译指南

([简体中文](FFMPEG.md) / [English](FFMPEG_en.md))

AudioDetectionTool 通过 Git Submodule + Gradle Composite Build（`includeBuild("third_party/FFmpeg-Kit_KMP")`）集成 [FFmpeg-Kit_KMP](https://github.com/SOR2171/FFmpeg-Kit_KMP)（底层使用 [ffmpeg-kit-builders](https://github.com/akashskypatel/ffmpeg-kit-builders)），并针对音频分析场景定制了**纯音频 LGPL-3.0 FFmpeg**。

---

## 1. 架构与调用入口

- **统一 Kotlin 入口**：[FFmpegRunner.kt](../shared/src/commonMain/kotlin/com/github/sor2171/audiodetectiontool/core/utils/FFmpegRunner.kt) 直接委托给 `io.github.sor2171.ffmpegkitkmp.FFmpegRunner`，跨平台提供：
  - `FFmpegRunner.execute(cmd: String): Int`（返回 `0` 表示成功）
  - `FFmpegRunner.executeWithOutput(vararg cmd: String): String?`
  - `FFmpegRunner.ffprobe(vararg cmd: String): String?`
- **无重复原生依赖**：Android 通过 `:shared` 自动接收 `FFmpeg-Kit_KMP` 打包的 AAR（含 `arm64-v8a` / `armeabi-v7a` / `x86_64`），Desktop JVM 通过 JNA 加载 JAR 内打包的对应平台共享库（`ffmpegkit.dll` / `libffmpegkit.so` / `libffmpegkit.dylib`）。

---

## 2. 纯音频定制配置

ADT 的 FFmpeg 编译参数直接声明在根目录 [settings.gradle.kts](../settings.gradle.kts) 的 `gradle.extra["ffmpegKitConfig"]` 中：

- **协议与体积**：`bundle = "base"`、`license = "lgpl"`、`nonfree = false`
- **剥离项**：`--disable-everything`、`--disable-autodetect`、`--disable-network`、`--disable-hwaccels`、`--disable-devices`、`--disable-programs`，并显式禁用所有视频/硬件加速/TLS 系统库（`openssl`、`alsa`、`mediacodec`、`d3d11va`、`d3d12va`、`dxva2`、`schannel`、`mediafoundation`、`avfoundation`、`videotoolbox` 等）
- **保留的音频能力**：
  - 外部音频库（LGPL/BSD 兼容）：`libmp3lame`、`libopus`、`libvorbis`、`libsoxr`
  - 全量主流音频编解码器：PCM 全系列、MP1/MP2/MP3、AAC/AAC-LATM、FLAC、ALAC、Vorbis、Opus、WMA、APE、WavPack、AMR-NB/WB、AC3/EAC3、DTS/DCA、TrueHD/MLP、TTA、TAK、Shorten、MPC、DSD、ADPCM、G.722/G.726、GSM 等
  - 音频容器与解析器：WAV、MP3、FLAC、OGG/Opus、AAC/ADTS、MP4/M4A/MOV、Matroska/MKA、ASF、AIFF、CAF、APE、WV、AMR、AC3/EAC3、DTS、DSF、AU 等
  - 音频处理与分析滤镜：`aresample`、`aformat`、`astats`、`ebur128`、`silencedetect`、`loudnorm`、`highpass`、`lowpass`、`bandpass`、`equalizer`、`compand`、`volume`、`pan`、`channelsplit`、`amerge`、`amix`、`atrim`、`apad`、`atempo` 等
  - 本地 I/O 协议：`file`、`pipe`、`fd`

### 实测体积对比（Windows x86_64 / Android 3 ABI）

| 产物                         | 原版预编译 | 纯音频定制编译 |
|:-----------------------------|:----------:|:--------------:|
| Windows `ffmpegkit.dll`      |  53.4 MB   |  **22.2 MB**   |
| JVM `ffmpeg-kit-kmp-jvm.jar` |  16.5 MB   |   **6.6 MB**   |
| Android AAR（3 ABI 全量）    |     —      |  **12.0 MB**   |

---

## 3. 双模式构建与编译前自动检查

### 双模式规则（`FFmpeg-Kit_KMP`）
- **默认无参模式**：单独构建 `FFmpeg-Kit_KMP` 且未传任何自定义编译参数时，直接通过 HTTPS 从 GitHub Release 拉取预编译产物，**不启动 Docker**。
- **自定义参数模式**：检测到任意编译参数（如 ADT `settings.gradle.kts` 中的 `ffmpegKitConfig`）时，自动启动 **Docker** 从源码编译定制 FFmpeg。

### 编译前自动状态检查（ADT 外层 Gradle）
[build.gradle.kts](../build.gradle.kts) 已将 `:shared`（JVM）、`:desktopApp` 挂载到 `:FFmpeg-Kit_KMP:ensureHostNativeLib`，将 `:androidApp:preBuild` 挂载到 `:FFmpeg-Kit_KMP:ensureAndroidNativeLib`：
- 若原生库已存在且 `configHash` 与当前配置一致：**直接 `SKIPPED`**，不触发任何编译。
- 若原生库缺失或修改了 FFmpeg 编译参数：**自动先执行编译**，完成后继续外层构建。

---

## 4. 环境准备（首次源码编译）

1. **安装并启动 Docker Desktop**（Windows / Linux；macOS 编译本机 dylib 直接使用宿主机工具链，无需 Docker）。
2. **配置 `GH_TOKEN` 或 `GITHUB_TOKEN` 环境变量**（用于容器内 `gh` CLI 下载上游预编译依赖 `*-deps`）：
   - Windows PowerShell 永久写入（若本机已执行 `gh auth login`）：
     ```powershell
     [Environment]::SetEnvironmentVariable("GH_TOKEN", (gh auth token), "User")
     ```
     写入后重启终端与 IDE 即可生效。
   - 或在 GitHub 生成仅含 **Public Repositories (read-only)** 权限的 Fine-grained Token 并配置到系统环境变量 `GH_TOKEN`。

---

## 5. 常用 Gradle 任务

以下命令均在 ADT 根目录执行（Windows 请将 `./gradlew` 替换为 `.\gradlew.bat`）：

| 命令                                        | 说明                                                                    |
|:--------------------------------------------|:------------------------------------------------------------------------|
| `./gradlew printFfmpegBuildConfig`          | 打印当前执行模式、全部 configure flags、`configHash` 及各平台原生库状态 |
| `./gradlew dryRunFfmpegNativeBuild`         | 演练编译参数或 Release 下载链接（不执行实际编译/下载）                  |
| `./gradlew ensureHostFfmpegNativeLib`       | 检查本机 JVM 原生库，缺失/过期时自动编译，否则跳过                      |
| `./gradlew ensureAndroidFfmpegNativeLib`    | 检查 Android AAR，缺失/过期时自动编译，否则跳过                         |
| `./gradlew buildWindowsFfmpegNativeLib`     | 强制通过 Docker 编译 Windows x86_64 `ffmpegkit.dll`                     |
| `./gradlew buildLinuxFfmpegNativeLib`       | 强制通过 Docker 编译 Linux x86_64 `libffmpegkit.so`                     |
| `./gradlew buildAndroidFfmpegNativeLib`     | 强制通过 Docker 编译 Android 3 ABI AAR                                  |
| `./gradlew buildMacosFfmpegNativeLib`       | 在 macOS 宿主机编译 arm64 `libffmpegkit.dylib`                          |
| `./gradlew downloadReleaseFfmpegNativeLibs` | 显式从 GitHub Release 拉取预编译产物（跳过 Docker）                     |
| `./gradlew cleanFfmpegNativeLibs`           | 清理已就位的原生库、AAR 与指纹文件                                      |

> **临时调试提示**：如果本机暂时不想跑 Docker 编译，可以先执行 `./gradlew downloadReleaseFfmpegNativeLibs -PnativeTargets=windows` 拉取预编译库，再附加 `-PverifyNativeFingerprint=false` 临时跳过源码指纹校验。

---

## 6. 纯音频测试

- **JVM 单元测试**：
  - [FFmpegTest.kt](../shared/src/commonTest/kotlin/FFmpegTest.kt)：校验 `-version` 以及 `pcm_s16le`、`flac`、`mp3`、`aac` 编解码器和 `aresample`、`astats` 音频滤镜（使用 `-h decoder/encoder/filter=...` 避免全量日志截断）。
  - [AudioFFmpegJvmTest.kt](../shared/src/jvmTest/kotlin/AudioFFmpegJvmTest.kt)：代码生成 440Hz 正弦波 WAV → `aresample=48000,astats` → 编码 FLAC → `ffprobe` 校验 JSON 流信息 → 解码验证。
  ```bash
  ./gradlew :shared:jvmTest
  ```
- **Android 仪器测试**：
  - [FFmpegTestForAndroid.kt](../androidApp/src/androidTest/kotlin/FFmpegTestForAndroid.kt)：在设备 `cacheDir` 完成版本、音频解码器与 WAV → FLAC → `ffprobe` 端到端测试。
  ```bash
  ./gradlew :androidApp:connectedDebugAndroidTest
  ```

---

## 7. 许可证说明

- 本项目与定制编译的 FFmpeg / FFmpegKit 均采用 **LGPL-3.0**（[LICENSE](../LICENSE)）。
- 启用的外部音频库均为 LGPL / BSD 兼容协议：`libmp3lame`（LGPL）、`libsoxr`（LGPL）、`libopus`（BSD-3-Clause）、`libvorbis`（BSD-3-Clause）。
- 注意：不要在自定义参数中传入 `--disable-avdevice` 或 `--disable-swscale` 等禁用核心静态库的选项（上游 `FFmpegKit/CMakeLists.txt` 静态链接全部 7 个核心 `.a` 库；禁用设备请使用 `--disable-devices`）。
