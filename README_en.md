# Audio Detection Tool

([简体中文](README.md) / English)

## Overview

This application aims to detect audio input from the user
and provide analysis on pitch and other details.

Internal provides a jna wrapper based on [ffmpeg-kit-builders](https://github.com/akashskypatel/ffmpeg-kit-builders).

|   OS    |          Architecture           |
|:-------:|:-------------------------------:|
| Windows |               X64               |
|  Linux  |               X64               |
|  MacOS  |              Arm64              |
| Android | X64<br>Armeabi-v7a<br>Arm64-v8a |

## Features

- Pitch detection by FFT and YIN algorithms
- Spectrum

### future features

- Audio recording
- Audio file upload and analysis

## How to Run

This is a Kotlin Multiplatform project targeting Android, iOS, Web, Desktop (JVM).

* [/shared](./shared/src) is for code that will be shared across your Compose Multiplatform
  applications.
  It contains several subfolders:
    - [commonMain](./shared/src/commonMain/kotlin) is for code that’s common for all targets.
    - Other folders are for Kotlin code that will be compiled for only the platform indicated in the
      folder name.
* [/androidApp](./androidApp/src) is the Android application entry and packaging module.
* [/desktopApp](./desktopApp/src) is the Desktop (JVM) application entry and packaging module.

### Build and Run Android Application

To build and run the development version of the Android app, use the run configuration from the run
widget
in your IDE’s toolbar or build it directly from the terminal:

- on macOS/Linux
  ```shell
  ./gradlew :androidApp:assembleDebug
  ```
- on Windows
  ```shell
  .\gradlew.bat :androidApp:assembleDebug
  ```

### Build and Run Desktop (JVM) Application

To build and run the development version of the desktop app, use the run configuration from the run
widget
in your IDE’s toolbar or run it directly from the terminal:

- on macOS/Linux
  ```shell
  ./gradlew :desktopApp:run
  ```
- on Windows
  ```shell
  .\gradlew.bat :desktopApp:run
  ```

---

Learn more
about [Kotlin Multiplatform](https://www.jetbrains.com/help/kotlin-multiplatform-dev/get-started.html),
[Compose Multiplatform](https://github.com/JetBrains/compose-multiplatform/#compose-multiplatform),

If you face any issues, please report them
on [YouTrack](https://youtrack.jetbrains.com/newIssue?project=CMP).