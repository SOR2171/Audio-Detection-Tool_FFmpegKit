package com.github.sor2171.audiodetectiontool

import com.github.sor2171.audiodetectiontool.core.utils.FFmpegRunner
import kotlin.test.Test

class FFmpegTestForAndroid {

    @Test
    fun testFFmpegVersion() {
        println("操作系统: ${System.getProperty("os.name")}")
        println("架构: ${System.getProperty("os.arch")}")

        val command = "-version"
        println("$ ffmpeg $command")

        val code = FFmpegRunner.execute(command)
        println("Code = $code")
    }
}
