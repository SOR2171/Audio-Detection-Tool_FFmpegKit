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

**ADT (Audio Detection Tool)** 是一款基于 Kotlin Multiplatform 与 Compose Multiplatform 构建的跨平台音频检测与分析工具，同时支持**实时麦克风音频分析**与**本地音频文件离线分析**（音高、88 键频谱、广播与声学响度）。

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

### 实时音频分析

- **实时音高检测**：基于 YIN 算法进行基频识别，配备高精度音分偏差调音表、可调基准音高（A4），支持科学音名 / 亥姆霍兹 / 唱名三种制式。
- **实时响度分析**：
  - **数字分贝与动态指标**：`RMS (dBFS)`、`Sample Peak`、4x 过采样 `True Peak (dBTP)`、峰值因数（`Crest`）与峰响比（`PLR`）。
  - **国际响度标准**：ITU-R BS.1770-4 / EBU R128 / ATSC A/85 的瞬时响度（`M`）、短期响度（`S`）、双门限综合响度（`I`）、响度范围（`LRA`）及最大值统计；支持 `LUFS / LKFS` 单位切换与行业目标预设（`EBU R128 -23`、`ATSC A/85 -24`、`流媒体 -14`、`播客 -16`）。
  - **IEC 61672-1 频率计权与估算声压级**：`A / C / Z` 计权实时值及 `Leq / Lmax / Lpeak`，支持可调校准偏移量（默认 `0 dBFS = +94 dB SPL`，范围 `60–130 dB`）的近似声压级显示。
  - **实时趋势图**：滚动记录约 60 秒的 `M` / `S` / `RMS` 响度曲线与目标参考线。
- **实时频谱分析**：88 键钢琴音域对齐（A0–C8）的实时热力图与八度参考线。

### 音频文件分析与管理

- **文件频谱图与试听**：导入本地 `WAV / MP3 / FLAC / OGG / M4A / AAC / OPUS / AIFF / AU / WMA` 文件，提供视口按需高精度 88 键 STFT 频谱时间轴，支持缩放、平移、点击跳转试听以及播放头实时主旋律音高识别。
- **文件响度分析**：保留原始多声道（立体声/单声道）计算整首音频或任意选定时间区间的完整响度与计权报告，提供可缩放/拖拽选区/直接输入起止时间的交互式响度时间轴曲线、游标瞬时读数与同步试听播放。
- **智能解码与缓存管理**：`WAV / MP3 / AU / AIFF` 由 Kodio 原生零临时文件直解，其余格式自动经内置纯音频 FFmpeg 最小体积转码；支持「切换文件时自动删除（默认）/ 解析后自动删除 / 手动管理」缓存清理策略。
- **跨平台纯音频 FFmpeg / FFprobe 管线**：无视频/网络/硬件加速依赖，轻量 LGPL-3.0 动态库。

### 计划功能

- 音频录制与导出
- 分析报告导出

## 项目结构

```text
AudioDetectionTool/
├── androidApp/                         # Android 应用入口、打包配置与真机测试
├── desktopApp/                         # Desktop (JVM) 应用入口、Compose Hot Reload 与安装包配置
├── shared/                             # 跨平台共享业务与 UI（androidMain / jvmMain / commonMain）
│   └── src/commonMain/.../
│       ├── core/service/               # PitchDetector、SpectrumAnalyzer、AudioFileDecoder、AudioFileAnalyzer、TempFileManager
│       ├── core/utils/                 # FFmpegRunner 统一入口、算法与格式化工具
│       └── ui/screens/                 # 音高检测、实时响度、实时频谱、文件频谱图、文件响度、全部功能
├── third_party/
│   ├── FFmpeg-Kit_KMP/                 # FFmpegKit KMP 封装（includeBuild 替换）
│   └── KaudioAnalyser/                 # 纯 Kotlin 音频声学特征与响度分析库（includeBuild 替换）
├── docs/
│   ├── FFMPEG.md                       # FFmpeg 纯音频裁剪、Docker 编译与测试文档（中文）
│   └── FFMPEG_en.md                    # FFmpeg Guide (English)
├── settings.gradle.kts                 # 子模块 includeBuild 与音频专用 FFmpeg 编译参数
└── build.gradle.kts                    # 外层 ffmpeg 任务组与编译前原生库自动检查
```

## 快速开始

> **环境要求**：项目已统一使用 **JDK 25**（Gradle Toolchain / Foojay 会自动拉取匹配版本；Android 目标字节码仍保持 `JVM_17`）。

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
