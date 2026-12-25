import android.util.Log
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.github.sor2171.audiodetectiontool.core.utils.FFmpegRunner
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import java.io.File
import java.nio.ByteBuffer
import java.nio.ByteOrder
import kotlin.math.PI
import kotlin.math.sin

@RunWith(AndroidJUnit4::class)
class FFmpegTestForAndroid {

    private fun writeSineWav(file: File, sampleRate: Int = 44100, durationSec: Double = 0.2, freqHz: Double = 440.0) {
        val numSamples = (sampleRate * durationSec).toInt()
        val dataSize = numSamples * 2
        val buf = ByteBuffer.allocate(44 + dataSize).order(ByteOrder.LITTLE_ENDIAN)
        buf.put("RIFF".toByteArray(Charsets.US_ASCII))
        buf.putInt(36 + dataSize)
        buf.put("WAVE".toByteArray(Charsets.US_ASCII))
        buf.put("fmt ".toByteArray(Charsets.US_ASCII))
        buf.putInt(16)
        buf.putShort(1)
        buf.putShort(1)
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
    fun testFFmpegVersionAndAudioCodecs() {
        Log.i("TestClass", "操作系统: ${System.getProperty("os.name")}")
        Log.i("TestClass", "架构: ${System.getProperty("os.arch")}")

        val versionOutput = FFmpegRunner.executeWithOutput("-version")
        assertNotNull("FFmpeg -version should succeed", versionOutput)
        assertTrue(versionOutput!!.contains("ffmpeg version", ignoreCase = true))
        assertEquals(0, FFmpegRunner.execute("-version"))

        val flacDecoder = FFmpegRunner.executeWithOutput("-h", "decoder=flac")
        assertNotNull("FFmpeg decoder=flac should be available", flacDecoder)
        assertTrue(flacDecoder!!.contains("Decoder flac", ignoreCase = true))

        val pcmDecoder = FFmpegRunner.executeWithOutput("-h", "decoder=pcm_s16le")
        assertNotNull("FFmpeg decoder=pcm_s16le should be available", pcmDecoder)
        assertTrue(pcmDecoder!!.contains("Decoder pcm_s16le", ignoreCase = true))
    }

    @Test
    fun testAudioTranscodeFilterAndProbe() {
        val cacheDir = InstrumentationRegistry.getInstrumentation().targetContext.cacheDir
        val inputWav = File(cacheDir, "adt_sine_440hz.wav")
        val outputFlac = File(cacheDir, "adt_sine_48k.flac")
        try {
            writeSineWav(inputWav)

            val transcodeOutput = FFmpegRunner.executeWithOutput(
                "-y",
                "-i", "\"${inputWav.absolutePath}\"",
                "-af", "aresample=48000,astats",
                "-c:a", "flac",
                "\"${outputFlac.absolutePath}\""
            )
            assertNotNull("Audio WAV -> FLAC transcode should succeed on Android", transcodeOutput)
            assertTrue("Output FLAC file should be non-empty", outputFlac.isFile && outputFlac.length() > 0L)

            val probeJson = FFmpegRunner.ffprobe(
                "-v", "quiet",
                "-print_format", "json",
                "-show_streams",
                "\"${outputFlac.absolutePath}\""
            )
            assertNotNull("FFprobe on FLAC should succeed on Android", probeJson)
            assertTrue(probeJson!!.contains("\"codec_name\": \"flac\""))
            assertTrue(probeJson.contains("\"sample_rate\": \"48000\""))
            assertEquals(0, FFmpegRunner.execute("-y -i \"${outputFlac.absolutePath}\" -f null -"))
        } finally {
            inputWav.delete()
            outputFlac.delete()
        }
    }
}
