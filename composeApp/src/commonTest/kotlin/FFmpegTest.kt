package com.github.sor2171.audiodetectiontool

import com.github.sor2171.audiodetectiontool.core.utils.FFmpegRunner
import kotlin.test.Test

class FFmpegTest {

    private fun runCommand(command: String) {
        println("$ ffmpeg $command")

        val code = FFmpegRunner.execute(command)
        println("Code = $code")
    }

    @Test
    fun testFFmpegVersion() {
        println("操作系统: ${System.getProperty("os.name")}")
        println("架构: ${System.getProperty("os.arch")}")

        runCommand("-version")
    }

    @Test
    fun testFFmpegCreateColorBar() {
        val command = "-re -f lavfi -i testsrc=duration=10:size=1920x1080:rate=60 -f null -"
        runCommand(command)
    }
}
