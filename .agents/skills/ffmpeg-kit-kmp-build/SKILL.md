---
name: ffmpeg-kit-kmp-build
description: >-
  Use this skill when configuring, customizing, debugging, or building FFmpeg and
  FFmpegKit native libraries in third_party/FFmpeg-Kit_KMP or AudioDetectionTool
  (including GitHub Release downloads, Docker custom audio-only compilation,
  configure flags, ABI selection, and fingerprint verification).
---

# FFmpeg-Kit_KMP 精细编译与 Gradle 集成手册

## 1. 执行模式与配置优先级

### 模式切换规则
- **无自定义编译参数（默认）** → `github-release-download`：直接从 GitHub Release 拉取预编译产物（Android `.aar`、Windows `.zip`、Linux `.zip`、macOS `.xcframework.zip`），无需 Docker。
- **存在任意自定义编译参数** → `docker-source-compile`：自动调用 Docker（`nativeBuildViaDocker=true`）执行 `scripts/build-native.sh` 从源码编译 FFmpeg 与 FFmpegKit。

### 配置优先级（高 → 低）
1. Gradle CLI 参数（`-PffmpegDecoders=...` 或 `-Pffmpeg.decoders=...`）
2. 显式配置文件（`-PffmpegConfigFile=/path/to/ffmpeg-kit.properties`）
3. 宿主 `settings.gradle.kts` 中的 `gradle.extra["ffmpegKitConfig"]`（ADT 默认使用此项）
4. 自动发现宿主 `gradle/ffmpeg-kit.properties`
5. 内置 profile（`-PffmpegProfile=audio-only | audio-minimal | default`）
6. 上游默认（`video_hw` + `gpl`，GitHub Release 下载）

## 2. 常用 Gradle 任务（ADT 根目录）

| 命令                                        | 作用                                                                    |
|:--------------------------------------------|:------------------------------------------------------------------------|
| `./gradlew printFfmpegBuildConfig`          | 查看当前生效模式、配置来源、全部 configure flags、configHash 及产物状态 |
| `./gradlew dryRunFfmpegNativeBuild`         | 演练 Release 下载链接或 Docker 编译参数（不实际下载/编译）              |
| `./gradlew ensureHostFfmpegNativeLib`       | 检查本机 JVM 原生库；已就绪且 hash 匹配则跳过，否则自动构建             |
| `./gradlew ensureAndroidFfmpegNativeLib`    | 检查 Android AAR；已就绪且 hash 匹配则跳过，否则自动构建                |
| `./gradlew buildFfmpegNativeLibs`           | 强制执行当前模式（Release 下载或 Docker 编译）                          |
| `./gradlew downloadReleaseFfmpegNativeLibs` | 显式从 GitHub Release 拉取预编译产物（跳过 Docker）                     |
| `./gradlew cleanFfmpegNativeLibs`           | 清理已就位的原生库、AAR 与 manifest                                     |

## 3. 支持的精细编译参数

| 参数（`ffmpeg.*` / `-Pffmpeg*`）                                                                                   | 说明                                                                                                                           |
|:-------------------------------------------------------------------------------------------------------------------|:-------------------------------------------------------------------------------------------------------------------------------|
| `profile`                                                                                                          | `default` / `audio-only` / `audio-minimal`                                                                                     |
| `bundle`                                                                                                           | `base`, `audio`, `audio_ai`, `video`, `video_hw`, `video_ai_cpu`, `video_ai_gpu`, `video_hw_ai_cpu`, `video_hw_ai_gpu`, `full` |
| `license`, `nonfree`                                                                                               | `lgpl` / `gpl`；`nonfree=true` 启用 `libfdk-aac` 等非自由库                                                                    |
| `small`, `debugBuild`                                                                                              | `--small` 体积优化 / `--debug-build` 调试符号                                                                                  |
| `buildFromSource`                                                                                                  | `auto`（默认）/ `true` / `false`                                                                                               |
| `releaseRepo`, `releaseVersion`                                                                                    | GitHub Release 源与标签版本（默认 `akashskypatel/ffmpeg-kit-builders` @ `v0.11.3`）                                            |
| `disableEverything`, `disableAutodetect`, `disableNetwork`, `disableHwaccels`, `disableDevices`, `disablePrograms` | FFmpeg 裁剪总开关                                                                                                              |
| `enableLibs`, `disableLibs`                                                                                        | 外部库白/黑名单（`disableLibs` 中的系统自动探测库会自动透传 `--disable-<lib>`）                                                |
| `protocols`, `decoders`, `encoders`, `demuxers`, `muxers`, `parsers`, `bsfs`, `filters`                            | 正向白名单（对应 `disable*` 为反向黑名单）                                                                                     |
| `extraConfigureFlags`                                                                                              | 透传给 `./configure` 的额外参数（支持带空格的引号参数）                                                                        |
| `cflags`, `cxxflags`, `ldflags`                                                                                    | 编译器与链接器参数                                                                                                             |
| `version`, `repo`, `sourceDir`                                                                                     | 自定义 FFmpeg Git ref/仓库/本地源码目录                                                                                        |
| `androidAbis`, `linuxArch`, `windowsArch`, `macosArch`                                                             | 目标架构（`androidAbis` 支持 `arm64-v8a`/`armeabi-v7a`/`x86_64` 别名）                                                         |
| `<platform>.enableLibs` / `disableLibs` / `extraConfigureFlags`                                                    | 按 `android`/`windows`/`linux`/`macos` 单独覆写                                                                                |

## 4. 关键验证与排错
- 修改配置后先跑 `./gradlew printFfmpegBuildConfig` 确认 `executionMode`、`configSource` 与 `configureFlags`。
- 临时用 GitHub Release 产物跑 JVM 测试（跳过源码指纹校验）可传 `-PverifyNativeFingerprint=false`。
- 切勿传 `--disable-avdevice` / `--disable-swscale` 等禁用核心 `.a` 的参数（会在配置阶段被 `build.gradle.kts` 拦截）。
