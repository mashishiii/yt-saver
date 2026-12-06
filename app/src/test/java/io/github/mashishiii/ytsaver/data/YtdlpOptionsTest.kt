package io.github.mashishiii.ytsaver.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class YtdlpOptionsTest {
    private val out = "/cache/dl/1/%(id)s.%(ext)s"
    private fun args(q: Quality) = YtdlpOptions.toArgs(YtdlpOptions.forDownload(q, out))
    private fun valueOf(args: List<String>, key: String) = args[args.indexOf(key) + 1]

    @Test fun commonOptions() {
        for (q in Quality.entries) {
            val a = args(q)
            assertTrue(q.name, "--no-playlist" in a)
            assertTrue(q.name, "--no-mtime" in a)
            assertEquals(q.name, out, valueOf(a, "-o"))
        }
    }

    @Test fun bestIsMp4WithoutHeightLimit() {
        val a = args(Quality.BEST)
        assertEquals("bv*+ba/b", valueOf(a, "-f"))
        assertEquals("res,ext:mp4:m4a", valueOf(a, "-S"))
        assertEquals("mp4", valueOf(a, "--merge-output-format"))
        assertEquals("mp4", valueOf(a, "--remux-video"))
        assertFalse("-x" in a)
    }

    @Test fun p1080LimitsHeight() {
        val a = args(Quality.P1080)
        assertEquals("res:1080,ext:mp4:m4a", valueOf(a, "-S"))
        assertEquals("mp4", valueOf(a, "--merge-output-format"))
    }

    @Test fun p720LimitsHeight() = assertEquals("res:720,ext:mp4:m4a", valueOf(args(Quality.P720), "-S"))

    @Test fun audioIsM4a() {
        val a = args(Quality.AUDIO)
        assertEquals("ba[ext=m4a]/ba/b", valueOf(a, "-f"))
        assertTrue("-x" in a)
        assertEquals("m4a", valueOf(a, "--audio-format"))
        assertFalse("--merge-output-format" in a)
        assertFalse("-S" in a)
    }

    @Test fun flagsHaveNoValue() {
        val opts = YtdlpOptions.forDownload(Quality.AUDIO, out).toMap()
        assertEquals(null, opts["-x"])
        assertEquals(null, opts["--no-playlist"])
    }

    @Test fun infoIsSingleVideo() = assertEquals(listOf("--no-playlist"), YtdlpOptions.toArgs(YtdlpOptions.forInfo()))

    @Test fun extensionsAndMime() {
        assertEquals("mp4", Quality.P720.extension)
        assertEquals("video/mp4", Quality.BEST.mimeType)
        assertEquals("m4a", Quality.AUDIO.extension)
        assertEquals("audio/mp4", Quality.AUDIO.mimeType)
    }

    @Test fun availableQualities() {
        assertEquals(Quality.entries.toList(), Quality.available(2160))
        assertEquals(Quality.entries.toList(), Quality.available(1080))
        assertEquals(listOf(Quality.BEST, Quality.P720, Quality.AUDIO), Quality.available(720))
        assertEquals(listOf(Quality.BEST, Quality.AUDIO), Quality.available(480))
        // 高さが分からないときは全部出す
        assertEquals(Quality.entries.toList(), Quality.available(0))
    }

    @Test fun fromNameFallsBackToBest() {
        assertEquals(Quality.AUDIO, Quality.fromName("AUDIO"))
        assertEquals(Quality.BEST, Quality.fromName("???"))
        assertEquals(Quality.BEST, Quality.fromName(null))
    }

    @Test fun maxHeightIgnoresAudioOnlyFormats() {
        assertEquals(1080, maxVideoHeight(listOf(0 to "none", 360 to "avc1", 1080 to "vp9", 2160 to "none")))
        assertEquals(0, maxVideoHeight(listOf(0 to "none")))
        assertEquals(0, maxVideoHeight(emptyList()))
    }
}
