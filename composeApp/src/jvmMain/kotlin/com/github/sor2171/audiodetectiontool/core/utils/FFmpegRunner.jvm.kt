package com.github.sor2171.audiodetectiontool.core.utils

import com.github.sor2171.audiodetectiontool.NativeLibraryLoader
import com.sun.jna.Callback
import com.sun.jna.Library
import com.sun.jna.Native

internal fun interface FFmpegLogCallback : Callback {
    fun invoke(sessionId: Long, level: Int, logText: String?)
}

internal interface FFmpegKitCLib : Library {
    fun ffmpeg_kit_execute(command: String): Long
    fun ffmpeg_kit_session_get_state(sessionId: Long): Int
    fun ffmpeg_kit_session_get_logs_as_string(sessionId: Long): String?
    fun ffmpeg_kit_close_session(sessionId: Long)
    fun ffmpeg_kit_set_log_callback(callback: FFmpegLogCallback)
    fun ffmpeg_kit_config_set_log_level(level: Int)
}

@Suppress("EXPECT_ACTUAL_CLASSIFIERS_ARE_IN_BETA_WARNING")
actual object FFmpegRunner {

    private val logCallback = FFmpegLogCallback { sessionId, level, logText ->
        if (!logText.isNullOrEmpty()) {
            print("[FFmpeg Log][$sessionId]: $logText")
        }
    }

    private val cLib: FFmpegKitCLib by lazy {
        val libAbsolutePath = NativeLibraryLoader.loadFFmpeg()
        val instance = Native.load(libAbsolutePath, FFmpegKitCLib::class.java)

        try {
            instance.ffmpeg_kit_config_set_log_level(32)
            instance.ffmpeg_kit_set_log_callback(logCallback)
        } catch (e: Throwable) {
            println("注册 FFmpeg 日志回调失败: ${e.message}")
        }

        instance
    }

    actual fun execute(cmd: String): Int {
        return try {
            val sessionId = cLib.ffmpeg_kit_execute(cmd)

            val logs = cLib.ffmpeg_kit_session_get_logs_as_string(sessionId)
            if (!logs.isNullOrEmpty()) {
                println("FFmpegKit log:")
                println(logs)
                println("FFmpegKit log ends")
            }

            // 获取 Session 状态 (2 代表 SessionState.COMPLETED)
            val state = cLib.ffmpeg_kit_session_get_state(sessionId)

            cLib.ffmpeg_kit_close_session(sessionId)

            // 如果状态为 COMPLETED (2) 则返回 0，否则返回 -1
            if (state == 2) 0 else -1
        } catch (e: Throwable) {
            println("FFmpegRunner 执行异常: ${e.message}")
            e.printStackTrace()
            -1
        }
    }
}