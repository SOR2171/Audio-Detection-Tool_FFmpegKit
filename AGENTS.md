---
description: AudioDetectionTool 与 FFmpeg-Kit_KMP 集成、音频专用 FFmpeg 编译及测试规范
---

# AudioDetectionTool — FFmpeg-Kit_KMP 架构与构建规范

## 0. 项目结构与协议
- **技术栈与协议**：Kotlin Multiplatform + Compose Multiplatform（目标平台：Android、Desktop JVM），仓库主协议为 **LGPL-3.0**（[LICENSE](./LICENSE)）。
- **模块划分**：
  - `androidApp/`：Android 应用入口（`MainActivity.kt`、`androidTest/FFmpegTestForAndroid.kt`），仅依赖 `:shared`。
  - `desktopApp/`：JVM 桌面应用入口（`main.kt` 与打包配置），依赖 `:shared`。
  - `shared/`：核心多平台模块（`android` + `jvm`）：
    - `commonMain/.../core/entity/`：每类一文件（`Screens`、`FeatureCategory`、`LoadedAudioFile`、`AppSettings`、`TempFileDeletionPolicy`、`ManagedTempFile`；纯音频实体 `NoteData`、`NoteNameStyle`、`WindowType`、`LoudnessUnit`、`LoudnessTargetPreset`、`LoudnessSnapshot`、`LoudnessTimelinePoint`、`FileLoudnessReport`、`SegmentAnalysisResult`、`PianoSpectrogramWindow` 统一归属 `third_party/KaudioAnalyser`）
    - `commonMain/.../core/service/`：`AudioFileDecoder`（单次多声道解码 + FFmpeg 最小体积转码 + Kodio 比特流解析）、`AudioFileAnalyzer`（委托 `KaudioAnalyser` 的 `AudioSegmentAnalyzer` / `LoudnessAnalyzer` + 时间格式化/解析）、`SettingsRepository`（Jetpack DataStore Preferences KMP 持久化，无 `expect/actual`）、`TempFileManager`
    - `commonMain/.../core/utils/`：`FFmpegRunner`（统一委托给 `FFmpeg-Kit_KMP`）、`Const`（纯音频算法 `PitchDetector`、`SpectrumAnalyzer`、`RealtimeLoudnessMeter`、`LoudnessAnalyzer`、`NoteNameFormatter`、`performFFT`、`toAudioWindows`、`toChannelFloatArrays` 均统一归属 `third_party/KaudioAnalyser`）
    - `commonMain/.../ui/`：`screens/`（`PitchDetectionScreen`、`RealtimeLoudnessScreen`、`SpectrumScreen`、`FileSpectrogramScreen`、`FileLoudnessScreen`、`ToolsHubScreen`）、`component/`（`ToolScreenLayout`、`ScreenHeader`、`AudioFileBrowserContainer`、`SpectrogramPlaybackTimelineCard`、`LoudnessTimelineCard`、`LoudnessMeterComponents`、`FileControlDialog`、`SettingCard`、`RecordButtons` 等）、`theme/`
    - `androidMain/`、`jvmMain/`：轻量平台适配（`Platform.*`、`Type.*`、`AudioFileDecoder.*`、`TempFileManager.*`）
    - `commonTest/`（`FFmpegTest.kt`）、`jvmTest/`（`AudioFFmpegJvmTest.kt`、`AudioFilePipelineJvmTest.kt`）：纯音频 FFmpeg 与 Kodio 解码管线测试
- **第三方子模块（`third_party/`，均在 `settings.gradle.kts` 中通过 `includeBuild` 做依赖替换）**：
  - `third_party/FFmpeg-Kit_KMP` → 替换 `io.github.sor2171:ffmpeg-kit-kmp`（`project(":shared")`），内部嵌套 `third_party/ffmpeg-kit-builders` 子模块。
  - `third_party/KaudioAnalyser` → 替换 `io.github.sor2171:kaudioanalyser`（`project(":")`），提供跨平台音频分析算法。
- **关键构建文件**：
  - `settings.gradle.kts`：模块声明、`includeBuild` 替换，以及 `gradle.extra["ffmpegKitConfig"]` 音频专用 FFmpeg 编译配置。
  - `build.gradle.kts`：外层 `ffmpeg` 任务组与编译前自动检查挂载。
  - `gradle/libs.versions.toml`：统一依赖版本目录。

## 1. FFmpeg-Kit_KMP 双模式构建规则
- **默认无参模式（GitHub Release）**：`third_party/FFmpeg-Kit_KMP` 在无任何自定义编译参数时，默认直接通过 HTTPS 从 GitHub Release（`akashskypatel/ffmpeg-kit-builders`，版本自动解析自子模块 `CHANGELOG.md`）下载预编译原生库，**不启动 Docker**。
- **自定义参数模式（Docker 编译）**：只要存在任意自定义编译参数（如 `settings.gradle.kts` 的 `gradle.extra["ffmpegKitConfig"]`、`gradle/ffmpeg-kit.properties`、`-Pffmpeg*` 参数或非默认 `profile`），`buildFromSource` 自动为 `true`，默认启动 **Docker** 编译定制 FFmpeg。

## 2. 外层 Gradle 自动状态检查与参数透传
- **参数位置**：ADT 的音频专用 FFmpeg 编译参数直接写在根目录 `settings.gradle.kts` 的 `gradle.extra["ffmpegKitConfig"]` 中，供 `includeBuild("third_party/FFmpeg-Kit_KMP")` 读取（仅保留全部音频编解码器、音频封装/解封装、音频分析滤镜与本地协议，剥离视频/网络/硬件加速/设备/自动探测）。
- **编译前自动检查**：外层 `build.gradle.kts` 已将 `:shared`（JVM）、`:desktopApp` 绑定到 `:FFmpeg-Kit_KMP:ensureHostNativeLib`，将 `:androidApp:preBuild` 绑定到 `:FFmpeg-Kit_KMP:ensureAndroidNativeLib`。
  - 若原生库已存在且 `configHash` 一致：`ensure*` 任务自动 `SKIPPED`，不做任何编译。
  - 若缺失或配置变更：`ensure*` 自动先执行编译/拉取，再继续外层构建。

## 3. ADT 代码结构与纯音频 FFmpeg 约束
- **统一入口**：ADT 通过 `shared/src/commonMain/.../core/utils/FFmpegRunner.kt` 直接委托给 `io.github.sor2171.ffmpegkitkmp.FFmpegRunner`（同时支持 `execute`、`executeWithOutput`、`ffprobe`）。不要重新引入重复的平台 JNA 封装、`FFmpegLoader` 或 `androidApp/libs/*.aar`。
- **纯音频算法归属 `third_party/KaudioAnalyser`**：不依赖 UI / FFmpeg / Kodio 的纯 DSP 与音频分析算法（如波形包络 `buildWaveformPeaks`、线性重采样 `downsampleLinear`、88 键频谱矩阵 `computePianoSpectrogram`、时间区间分析 `analyzeSegment` 与 `SegmentAnalysisResult`）必须写在 `third_party/KaudioAnalyser` 子模块中，`:shared` 仅保留应用层适配（FFmpeg + Kodio 解码、临时文件管理、UI 交互与时间格式化）。
- **单文件单类规范**：`core/entity/` 等包下每个公开类/枚举应放在独立 `.kt` 文件中，不要将多个公开类定义堆在同一个文件里。
- **纯音频测试规范**：
  - 禁止在测试中使用视频滤镜（如 `testsrc`）或依赖 `--enable-indev=lavfi` 的 `-f lavfi`（音频裁剪开启了 `--disable-devices`）。
  - 校验编解码器/滤镜可用性时，使用 `-h decoder=<name>` / `-h encoder=<name>` / `-h filter=<name>`，不要全量输出 `-decoders`（输出过长易被 FFmpegKit 日志缓冲区截断）。
  - 端到端测试应使用代码生成的临时 WAV 文件走 `file` 协议完成音频解码、滤镜（如 `aresample,astats`）、编码（如 `flac`）与 `ffprobe` 校验。

## 4. Gradle 与上游 CMake 禁区
- **禁止禁用 7 个核心静态库**：切勿传入 `--disable-avdevice`、`--disable-swscale`、`--disable-avfilter`、`--disable-avformat`、`--disable-avcodec`、`--disable-swresample`、`--disable-avutil`（上游 `FFmpegKit/CMakeLists.txt` 硬编码静态链接这 7 个 `.a`；禁用设备请用 `--disable-devices`）。
- **系统库自动探测**：仅配置 `disableLibs` 不会让上游 `scripts/function.sh` 输出 `--disable-<lib>`，必须配合 `disableAutodetect=true`（已由 `build.gradle.kts` 自动转发 `--disable-autodetect` 及系统库 `--disable-*`）。
- **Gradle 9 Configuration Cache**：`DefaultTask` 中 `@Internal` 属性不可叠加 `@Optional`；不要在 `Provider.map { ... }` 中捕获顶层脚本函数（如 `parseBool`），应提前求值为纯值后再传入任务属性。
