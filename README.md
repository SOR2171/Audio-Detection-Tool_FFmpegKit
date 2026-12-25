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

这个应用程序旨在检测用户的音频输入，并提供关于音高和其他细节的分析。

内部提供了，基于 [ffmpeg-kit-builders](https://github.com/akashskypatel/ffmpeg-kit-builders) 的 jna 封装方案。

|   系统    |               平台                |
|:-------:|:-------------------------------:|
| Windows |               X64               |
|  Linux  |               X64               |
|  MacOS  |              Arm64              |
| Android | X64<br>Armeabi-v7a<br>Arm64-v8a |

## 功能

- 音高检测
- 频谱图

### 未来功能

- 录音
- 分析音频文件

## 如何运行

这是针对 Android、iOS、Web、Desktop (JVM) 的 Kotlin 多平台项目。

* [/shared](./shared/src) 用于跨您的 Compose Multiplatform 应用程序共享的代码。
  它包含几个子文件夹：
    - [commonMain](./shared/src/commonMain/kotlin) 用于所有目标通用的代码。
    - 其他文件夹用于仅为文件夹名称中指示的平台编译的 Kotlin 代码。
* [/androidApp](./androidApp/src) 为 Android 应用入口与打包模块。
* [/desktopApp](./desktopApp/src) 为 Desktop (JVM) 应用入口与打包模块。

### 构建和运行 Android 应用程序

要构建和运行 Android 应用的开发版本，请使用 IDE 工具栏中的运行配置小部件，或直接从终端构建：

- 在 macOS/Linux 上
  ```shell
  ./gradlew :androidApp:assembleDebug
  ```
- 在 Windows 上
  ```shell
  .\gradlew.bat :androidApp:assembleDebug
  ```

### 构建和运行 Desktop (JVM) 应用程序

要构建和运行桌面应用的开发版本，请使用 IDE 工具栏中的运行配置小部件，或直接从终端运行：

- 在 macOS/Linux 上
  ```shell
  ./gradlew :desktopApp:run
  ```
- 在 Windows 上
  ```shell
  .\gradlew.bat :desktopApp:run
  ```

---

了解更多关于 [Kotlin Multiplatform](https://www.jetbrains.com/help/kotlin-multiplatform-dev/get-started.html)，
[Compose Multiplatform](https://github.com/JetBrains/compose-multiplatform/#compose-multiplatform)，

如果您遇到任何问题，请在 [YouTrack](https://youtrack.jetbrains.com/newIssue?project=CMP) 上报告。
