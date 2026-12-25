import android.util.Log
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.github.sor2171.audiodetectiontool.core.utils.FFmpegRunner
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class FFmpegTestForAndroid {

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
}
