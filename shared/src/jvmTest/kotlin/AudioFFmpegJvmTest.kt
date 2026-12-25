package com.github.sor2171.audiodetectiontool

import com.github.sor2171.audiodetectiontool.core.utils.FFmpegRunner
import java.io.File
import java.nio.ByteBuffer
import java.nio.ByteOrder
import kotlin.math.PI
import kotlin.math.sin
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertTrue

class AudioFFmpegJvmTest {

    private fun writeSineWav(file: File, sampleRate: Int = 44100, durationSec: Double = 0.2, freqHz: Double = 440.0) {
        val numSamples = (sampleRate * durationSec).toInt()
        val dataSize = numSamples * 2 // 16-bit mono
        val buf = ByteBuffer.allocate(44 + dataSize).order(ByteOrder.LITTLE_ENDIAN)
        buf.put("RIFF".toByteArray(Charsets.US_ASCII))
        buf.putInt(36 + dataSize)
        buf.put("WAVE".toByteArray(Charsets.US_ASCII))
        buf.put("fmt ".toByteArray(Charsets.US_ASCII))
        buf.putInt(16)
        buf.putShort(1) // PCM
        buf.putShort(1) // mono
        buf.putInt(sampleRate)
        buf.putInt(sampleRate * 2)
        buf.putShort(2)
        buf.putShort(16)
        buf.put("data".toByteArray(Charsets.US_ASCII))
        buf.putInt(dataSize)
        for (i in 0 until numSamples) {
            val sample = (sin(2.0 * PI * freqHz * i / sampleRate) * 16000.0).toInt().toShort()
            buf.putShort(sample)
        }
        file.writeBytes(buf.array())
    }

    @Test
    fun testAudioTranscodeFilterAndProbe() {
        val tempDir = File(System.getProperty("java.io.tmpdir"), "adt-ffmpeg-audio-test").apply { mkdirs() }
        val inputWav = File(tempDir, "sine_440hz.wav")
        val outputFlac = File(tempDir, "sine_48k.flac")
        try {
            writeSineWav(inputWav)

            val transcodeOutput = FFmpegRunner.executeWithOutput(
                "-y",
                "-i", "\"${inputWav.absolutePath}\"",
                "-af", "aresample=48000,astats",
                "-c:a", "flac",
                "\"${outputFlac.absolutePath}\""
            )
            assertNotNull(transcodeOutput, "Audio WAV -> FLAC transcode with aresample/astats should succeed")
            assertTrue(outputFlac.isFile && outputFlac.length() > 0L, "Output FLAC file should be non-empty")

            val probeJson = FFmpegRunner.ffprobe(
                "-v", "quiet",
                "-print_format", "json",
                "-show_streams",
                "\"${outputFlac.absolutePath}\""
            )
            assertNotNull(probeJson, "FFprobe on generated FLAC should succeed")
            assertTrue(probeJson.contains("\"codec_name\": \"flac\""), "Probed stream should be FLAC")
            assertTrue(probeJson.contains("\"sample_rate\": \"48000\""), "Probed sample rate should be 48000")
            assertEquals(0, FFmpegRunner.execute("-y -i \"${outputFlac.absolutePath}\" -f null -"))
        } finally {
            inputWav.delete()
            outputFlac.delete()
        }
    }
}
