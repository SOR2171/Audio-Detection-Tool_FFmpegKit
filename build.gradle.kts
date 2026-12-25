plugins {
    // this is necessary to avoid the plugins to be loaded multiple times
    // in each subproject's classloader
    alias(libs.plugins.androidApplication) apply false
    alias(libs.plugins.androidMultiplatformLibrary) apply false
    alias(libs.plugins.composeHotReload) apply false
    alias(libs.plugins.composeMultiplatform) apply false
    alias(libs.plugins.composeCompiler) apply false
    alias(libs.plugins.kotlinJvm) apply false
    alias(libs.plugins.kotlinMultiplatform) apply false
}

val ffmpegKitBuild = gradle.includedBuild("FFmpeg-Kit_KMP")
val taskGroup = "ffmpeg"

// Auto-check inner FFmpeg-Kit_KMP native artifacts before compiling/testing ADT:
// if already built (and matching configHash), ensure* tasks skip immediately; otherwise compile first.
subprojects {
    if (name == "shared") {
        tasks.matching { it.name in setOf("compileKotlinJvm", "jvmProcessResources", "jvmTest") }.configureEach {
            dependsOn(ffmpegKitBuild.task(":ensureHostNativeLib"))
        }
    }
    if (name == "desktopApp") {
        tasks.matching { it.name in setOf("compileKotlin", "run", "packageDistributionForCurrentOS") }.configureEach {
            dependsOn(ffmpegKitBuild.task(":ensureHostNativeLib"))
        }
    }
    if (name == "androidApp") {
        tasks.matching { it.name == "preBuild" }.configureEach {
            dependsOn(ffmpegKitBuild.task(":ensureAndroidNativeLib"))
        }
    }
}

// All FFmpeg tasks delegate to includedBuild("FFmpeg-Kit_KMP"), which reads
// gradle.extra["ffmpegKitConfig"] configured directly in settings.gradle.kts.

tasks.register("ensureHostFfmpegNativeLib") {
    group = taskGroup
    description = "Checks host JVM FFmpegKit native library; skips if already built, otherwise compiles first."
    dependsOn(ffmpegKitBuild.task(":ensureHostNativeLib"))
}

tasks.register("ensureAndroidFfmpegNativeLib") {
    group = taskGroup
    description = "Checks Android FFmpegKit AAR; skips if already built, otherwise compiles first."
    dependsOn(ffmpegKitBuild.task(":ensureAndroidNativeLib"))
}

tasks.register("printFfmpegBuildConfig") {
    group = taskGroup
    description = "Prints resolved audio-only FFmpeg-Kit_KMP compilation settings and native artifact status."
    dependsOn(ffmpegKitBuild.task(":printFfmpegBuildConfig"))
}

tasks.register("dryRunFfmpegNativeBuild") {
    group = taskGroup
    description = "Dry-runs FFmpeg-Kit_KMP build-native.sh with the resolved audio-only configuration."
    dependsOn(ffmpegKitBuild.task(":dryRunNativeBuild"))
}

tasks.register("downloadReleaseFfmpegNativeLibs") {
    group = taskGroup
    description = "Downloads prebuilt FFmpegKit native binaries directly from GitHub Release without Docker."
    dependsOn(ffmpegKitBuild.task(":downloadReleaseNativeLibs"))
}

tasks.register("buildFfmpegNativeLibs") {
    group = taskGroup
    description = "Prepares FFmpegKit native libraries (downloads from GitHub Release when no compile params; compiles via Docker when custom params are set)."
    dependsOn(ffmpegKitBuild.task(":buildNativeLibs"))
}

tasks.register("buildAudioOnlyFfmpegNativeLibs") {
    group = taskGroup
    description = "Explicitly compiles the audio-only LGPL FFmpegKitKmp wrapper (strips video/network/hwaccels/devices)."
    dependsOn(ffmpegKitBuild.task(":buildAudioOnlyNativeLibs"))
}

tasks.register("buildAndroidFfmpegNativeLib") {
    group = taskGroup
    description = "Compiles audio-only FFmpeg and FFmpegKit AAR for Android (arm64-v8a, armeabi-v7a, x86_64)."
    dependsOn(ffmpegKitBuild.task(":buildAndroidNativeLib"))
}

tasks.register("buildWindowsFfmpegNativeLib") {
    group = taskGroup
    description = "Compiles audio-only FFmpeg and FFmpegKit DLL for Windows x86_64 (via MinGW-w64 on Linux/Docker)."
    dependsOn(ffmpegKitBuild.task(":buildWindowsNativeLib"))
}

tasks.register("buildLinuxFfmpegNativeLib") {
    group = taskGroup
    description = "Compiles audio-only FFmpeg and FFmpegKit shared library for Linux x86_64."
    dependsOn(ffmpegKitBuild.task(":buildLinuxNativeLib"))
}

tasks.register("buildMacosFfmpegNativeLib") {
    group = taskGroup
    description = "Compiles audio-only FFmpeg and FFmpegKit dylib for macOS arm64 (requires macOS host)."
    dependsOn(ffmpegKitBuild.task(":buildMacosNativeLib"))
}

tasks.register("verifyFfmpegNativeLibs") {
    group = taskGroup
    description = "Verifies JVM native FFmpegKit library exists and matches gradle/ffmpeg-kit.properties."
    dependsOn(ffmpegKitBuild.task(":verifyNativeLibs"))
}

tasks.register("verifyAndroidFfmpegNativeLib") {
    group = taskGroup
    description = "Verifies Android FFmpegKit AAR exists and matches gradle/ffmpeg-kit.properties."
    dependsOn(ffmpegKitBuild.task(":verifyAndroidNativeLib"))
}

tasks.register("verifyAllFfmpegNativeLibs") {
    group = taskGroup
    description = "Verifies all four platform native FFmpegKit artifacts exist and match gradle/ffmpeg-kit.properties."
    dependsOn(ffmpegKitBuild.task(":verifyAllNativeLibs"))
}

tasks.register("cleanFfmpegNativeLibs") {
    group = taskGroup
    description = "Deletes staged FFmpegKit native libraries, AARs, and manifest in FFmpeg-Kit_KMP."
    dependsOn(ffmpegKitBuild.task(":cleanNativeLibs"))
}