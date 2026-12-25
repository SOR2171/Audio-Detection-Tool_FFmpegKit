@file:Suppress("UnstableApiUsage")

rootProject.name = "AudioDetectionTool"
enableFeaturePreview("TYPESAFE_PROJECT_ACCESSORS")

pluginManagement {
    repositories {
        google {
            mavenContent {
                includeGroupAndSubgroups("androidx")
                includeGroupAndSubgroups("com.android")
                includeGroupAndSubgroups("com.google")
            }
        }
        mavenCentral()
        gradlePluginPortal()
    }
}

dependencyResolutionManagement {
    repositories {
        google {
            mavenContent {
                includeGroupAndSubgroups("androidx")
                includeGroupAndSubgroups("com.android")
                includeGroupAndSubgroups("com.google")
            }
        }
        mavenCentral()
    }
}

plugins {
    id("org.gradle.toolchains.foojay-resolver-convention") version "1.0.0"
}

include(":androidApp")
include(":desktopApp")
include(":shared")

// Pass audio-only FFmpeg compilation settings directly from ADT Gradle to includedBuild("third_party/FFmpeg-Kit_KMP").
// All audio codecs/formats/filters are enabled; video/network/hwaccels/devices/autodetect are stripped.
gradle.extra["ffmpegKitConfig"] = mapOf(
    "profile" to "audio-only",
    "bundle" to "base",
    "license" to "lgpl",
    "small" to "false",
    "buildFromSource" to "true",
    "disableEverything" to "true",
    "disableAutodetect" to "true",
    "disableNetwork" to "true",
    "disableHwaccels" to "true",
    "disableDevices" to "true",
    "disablePrograms" to "true",
    "enableLibs" to "libmp3lame,libopus,libvorbis,libsoxr",
    "disableLibs" to listOf(
        "openssl", "alsa", "mediacodec",
        "d3d11va", "d3d12va", "dxva2", "schannel", "mediafoundation",
        "avfoundation", "appkit", "coreimage", "metal", "securetransport", "videotoolbox"
    ).joinToString(","),
    "protocols" to "file,pipe,fd",
    "decoders" to listOf(
        "pcm_s16le", "pcm_s16be", "pcm_s24le", "pcm_s24be", "pcm_s32le", "pcm_s32be",
        "pcm_u8", "pcm_f32le", "pcm_f32be", "pcm_f64le", "pcm_f64be", "pcm_alaw", "pcm_mulaw",
        "mp1", "mp1float", "mp2", "mp2float", "mp3", "mp3float",
        "aac", "aac_latm", "flac", "alac",
        "vorbis", "libvorbis", "opus", "libopus",
        "wmav1", "wmav2", "wmalossless", "wmapro",
        "ape", "wavpack", "amrnb", "amrwb",
        "ac3", "eac3", "dca", "truehd", "mlp",
        "tta", "tak", "shorten", "mpc7", "mpc8",
        "dsd_lsbf", "dsd_msbf", "dsd_lsbf_planar", "dsd_msbf_planar",
        "adpcm_ms", "adpcm_ima_wav", "g722", "g726", "gsm", "gsm_ms"
    ).joinToString(","),
    "encoders" to listOf(
        "pcm_s16le", "pcm_s16be", "pcm_s24le", "pcm_s24be", "pcm_s32le", "pcm_s32be",
        "pcm_u8", "pcm_f32le", "pcm_f64le", "pcm_alaw", "pcm_mulaw",
        "flac", "aac", "alac", "mp2", "ac3", "eac3", "wavpack", "tta",
        "libmp3lame", "libopus", "libvorbis", "opus", "vorbis",
        "adpcm_ms", "adpcm_ima_wav", "g722"
    ).joinToString(","),
    "demuxers" to listOf(
        "wav", "mp3", "flac", "ogg", "aac", "mov", "matroska", "asf", "aiff", "caf",
        "ape", "wv", "amr", "ac3", "eac3", "dts", "truehd", "mlp",
        "tta", "tak", "shn", "mpc", "mpc8", "dsf", "iff", "au", "voc",
        "pcm_s16le", "pcm_s16be", "pcm_s24le", "pcm_s24be", "pcm_s32le", "pcm_s32be",
        "pcm_f32le", "pcm_f64le", "pcm_u8", "pcm_alaw", "pcm_mulaw"
    ).joinToString(","),
    "muxers" to listOf(
        "wav", "mp3", "flac", "ogg", "opus", "adts", "ipod", "mp4", "matroska",
        "aiff", "caf", "wv", "ac3", "eac3", "tta", "au",
        "pcm_s16le", "pcm_s24le", "pcm_s32le", "pcm_f32le", "pcm_f64le", "null"
    ).joinToString(","),
    "parsers" to "mpegaudio,aac,aac_latm,flac,opus,vorbis,ac3,dca,mlp,tak",
    "bsfs" to "aac_adtstoasc,mp3_header_decompress,dca_core",
    "filters" to listOf(
        "abuffer", "abuffersink", "aformat", "anull", "aresample",
        "asetnsamples", "asetpts", "asetrate", "atrim", "apad", "atempo",
        "volume", "pan", "channelmap", "channelsplit", "amerge", "amix",
        "silencedetect", "ebur128", "astats",
        "highpass", "lowpass", "bandpass", "equalizer", "compand", "loudnorm",
        "anullsrc", "anullsink", "sine"
    ).joinToString(",")
)

includeBuild("third_party/FFmpeg-Kit_KMP") {
    dependencySubstitution {
        substitute(module("io.github.sor2171:ffmpeg-kit-kmp")).using(project(":shared"))
    }
}

includeBuild("third_party/KaudioAnalyser") {
    dependencySubstitution {
        substitute(module("io.github.sor2171:kaudioanalyser")).using(project(":"))
    }
}