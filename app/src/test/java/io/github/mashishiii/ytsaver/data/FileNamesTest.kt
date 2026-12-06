package io.github.mashishiii.ytsaver.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class FileNamesTest {
    @Test fun replacesIllegalCharacters() =
        assertEquals("a_b_c_d_e_f_g_h_i_", FileNames.sanitize("a/b\\c:d*e?f\"g<h>i|"))

    @Test fun removesControlCharsAndCollapsesSpaces() =
        assertEquals("tab_ and new_ line", FileNames.sanitize("tab\t and   new\n line"))

    @Test fun trimsDotsAndSpaces() = assertEquals("hidden", FileNames.sanitize("  ..hidden.. "))

    @Test fun keepsJapaneseAndEmoji() = assertEquals("【MV】夜に駆ける 🎵", FileNames.sanitize("【MV】夜に駆ける 🎵"))

    @Test fun emptyBecomesVideo() {
        assertEquals("video", FileNames.sanitize(""))
        assertEquals("video", FileNames.sanitize("..."))
    }

    @Test fun truncatesByUtf8Bytes() {
        val s = FileNames.sanitize("あ".repeat(100), maxBytes = 30)
        assertEquals("あ".repeat(10), s)
    }

    @Test fun truncateDoesNotSplitSurrogatePairs() {
        val s = FileNames.truncateUtf8("🎵🎵🎵", 9)
        assertEquals("🎵🎵", s)
    }

    @Test fun downloadNameHasQualityAndExtension() {
        assertEquals("Song [最高画質].mp4", FileNames.forDownload("Song", Quality.BEST))
        assertEquals("Song [1080p].mp4", FileNames.forDownload("Song", Quality.P1080))
        assertEquals("Song [音声].m4a", FileNames.forDownload("Song", Quality.AUDIO))
        assertEquals("A_B [720p].webm", FileNames.forDownload("A/B", Quality.P720, "webm"))
    }

    @Test fun longDownloadNameStaysUnderLimit() {
        val name = FileNames.forDownload("長いタイトル".repeat(100), Quality.P1080)
        assertTrue(name.toByteArray(Charsets.UTF_8).size <= FileNames.MAX_BYTES)
        assertTrue(name.endsWith(" [1080p].mp4"))
        assertFalse(name.contains("/"))
    }
}
