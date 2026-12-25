package com.github.sor2171.audiodetectiontool.core.utils

import io.github.sor2171.ffmpegkitkmp.FFmpegRunner as KitFFmpegRunner

/**
 * AudioDetectionTool 的 FFmpeg 统一入口，直接委托给 includedBuild(FFmpeg-Kit_KMP)。
 * 适用于仅支持音频编解码与音频分析滤镜的 FFmpeg 裁剪构建。
 */
object FFmpegRunner {
    /**
     * 执行 FFmpeg 命令行参数
     * @param cmd 例如 "-i input.mp3 -f s16le output.pcm"
     * @return 返回码 (0 代表成功，-1 代表失败)
     */
    fun execute(cmd: String): Int =
        if (KitFFmpegRunner.execute(cmd) != null) 0 else -1

    /**
     * 执行 FFmpeg 命令并返回完整日志输出（失败返回 null）
     */
    fun executeWithOutput(vararg cmd: String): String? =
        KitFFmpegRunner.execute(*cmd)

    /**
     * 执行 FFprobe 命令并返回输出（如音频流/格式 JSON 信息，失败返回 null）
     */
    fun ffprobe(vararg cmd: String): String? =
        KitFFmpegRunner.ffprobe(*cmd)
}