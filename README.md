# ADT

<img src="./desktopApp/icons/icon.png" alt="logo" align="right" width="135">

**Audio Detection Tool**

![](https://img.shields.io/badge/Linux-FCC624?style=&logo=linux&logoColor=black)
![](https://img.shields.io/badge/Windows-10/11-2376bc?style=flat&logo=windows&logoColor=ffffff)
![](https://img.shields.io/badge/MacOS-333?style=flat&logo=apple&logoColor=ffffff)
![](https://img.shields.io/badge/Android-3DDC84?style=flat&logo=android&logoColor=white)

![](https://img.shields.io/github/license/sor2171/Audio-Detection-Tool_FFmpegKit.svg)
![](https://img.shields.io/badge/Kotlin_Multiplatform-7F52FF?style=flat&logo=kotlin&logoColor=white)

(简体中文 / [English](README_en.md))

## 概述

**Audio Detection Tool (ADT)** 是一款基于 Kotlin Multiplatform 与 Compose Multiplatform 构建的跨平台音频检测与分析工具，支持实时采集音频输入并进行音高检测与频谱分析。

- 音频分析算法基于自研子模块 [KaudioAnalyser](https://github.com/SOR2171/KaudioAnalyser)。
- 底层音频编解码与滤镜基于自研子模块 [FFmpeg-Kit_KMP](https://github.com/SOR2171/FFmpeg-Kit_KMP) 与定制的**纯音频 LGPL-3.0 FFmpeg**（详细构建与裁剪说明见独立文档 👉 **[FFmpeg 集成与编译指南](./docs/FFMPEG.md)**）。

### 支持平台

|  系统   |                架构                 |
|:-------:|:-----------------------------------:|
| Windows |               x86_64                |
|  Linux  |               x86_64                |
|  macOS  |                arm64                |
| Android |  arm64-v8a / armeabi-v7a / x86_64   |

## 功能

- 实时音高检测（FFT / YIN）
- 实时频谱图分析
- 跨平台纯音频 FFmpeg / FFprobe 管线支持

### 计划功能

- 音频录制与导出
- 本地音频文件导入与离线分析

## 项目结构

```text
AudioDetectionTool/
├── androidApp/                   # Android 应用入口、打包配置与真机测试
├── desktopApp/                   # Desktop (JVM) 应用入口、Compose Hot Reload 与安装包配置
├── shared/                       # 跨平台共享业务与 UI（androidMain / jvmMain / commonMain）
│   └── src/commonMain/.../core/  # 音高检测、频谱分析与 FFmpegRunner 统一入口
├── third_party/
│   ├── FFmpeg-Kit_KMP/           # FFmpegKit KMP 封装（includeBuild 替换）
│   └── KaudioAnalyser/           # 音频声学特征分析库（includeBuild 替换）
├── docs/
│   ├── FFMPEG.md                 # FFmpeg 纯音频裁剪、Docker 编译与测试文档（中文）
│   └── FFMPEG_en.md              # FFmpeg Guide (English)
├── settings.gradle.kts           # 子模块 includeBuild 与音频专用 FFmpeg 编译参数
└── build.gradle.kts              # 外层 ffmpeg 任务组与编译前原生库自动检查
```

## 快速开始

### 1. 克隆仓库（含子模块）

```bash
git clone --recurse-submodules https://github.com/SOR2171/Audio-Detection-Tool_FFmpegKit.git
cd Audio-Detection-Tool_FFmpegKit
```

若已克隆但未初始化子模块：

```bash
git submodule update --init --recursive
```

### 2. 准备 FFmpeg 原生库

ADT 已配置外层 Gradle **编译前自动检查**：直接运行构建或测试时，如果本机尚未编译纯音频 FFmpeg 原生库，会自动启动 Docker 编译；已编译且配置未变化时自动跳过。

> 首次源码编译需要运行 Docker 并配置 `GH_TOKEN` / `GITHUB_TOKEN`（用于拉取上游预编译依赖）。完整说明、可用参数与快速测试方式请参阅 👉 **[FFmpeg 集成与编译指南](./docs/FFMPEG.md)**。

### 3. 构建与运行

- **运行 Desktop (JVM)**：
  ```bash
  # macOS / Linux
  ./gradlew :desktopApp:run
  # Windows
  .\gradlew.bat :desktopApp:run
  ```
- **运行 Desktop（Compose Hot Reload）**：
  ```bash
  # macOS / Linux
  ./gradlew :desktopApp:hotRun
  # Windows
  .\gradlew.bat :desktopApp:hotRun
  ```
- **构建 Android Debug APK**：
  ```bash
  # macOS / Linux
  ./gradlew :androidApp:assembleDebug
  # Windows
  .\gradlew.bat :androidApp:assembleDebug
  ```
- **运行纯音频单元测试（JVM）**：
  ```bash
  # macOS / Linux
  ./gradlew :shared:jvmTest
  # Windows
  .\gradlew.bat :shared:jvmTest
  ```

## 开源协议

本项目采用 **[GNU Lesser General Public License v3.0 (LGPL-3.0)](./LICENSE)** 协议开源，与内置的纯音频 LGPL-3.0 FFmpeg / FFmpegKit 动态库保持一致。
