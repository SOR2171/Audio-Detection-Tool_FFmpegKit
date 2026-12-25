package com.github.sor2171.audiodetectiontool

import com.github.sor2171.audiodetectiontool.core.utils.FFmpegRunner
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertTrue

class FFmpegTest {

    @Test
    fun testFFmpegVersion() {
        val output = FFmpegRunner.executeWithOutput("-version")
        assertNotNull(output, "FFmpeg -version should succeed")
        assertTrue(output.contains("ffmpeg version", ignoreCase = true), "Output should contain ffmpeg version")
        assertEquals(0, FFmpegRunner.execute("-version"))
    }

    @Test
    fun testAudioCodecsAndFiltersAvailable() {
        listOf("pcm_s16le", "flac", "mp3", "aac").forEach { decoder ->
            val info = FFmpegRunner.executeWithOutput("-h", "decoder=$decoder")
            assertNotNull(info, "FFmpeg decoder=$decoder should be available")
            assertTrue(info.contains("Decoder $decoder", ignoreCase = true), "Output should describe decoder $decoder")
        }

        listOf("pcm_s16le", "flac").forEach { encoder ->
            val info = FFmpegRunner.executeWithOutput("-h", "encoder=$encoder")
            assertNotNull(info, "FFmpeg encoder=$encoder should be available")
            assertTrue(info.contains("Encoder $encoder", ignoreCase = true), "Output should describe encoder $encoder")
        }

        listOf("aresample", "astats").forEach { filter ->
            val info = FFmpegRunner.executeWithOutput("-h", "filter=$filter")
            assertNotNull(info, "FFmpeg filter=$filter should be available")
            assertTrue(info.contains("Filter $filter", ignoreCase = true), "Output should describe filter $filter")
        }
    }
}
