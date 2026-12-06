package io.github.mashishiii.ytsaver.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class FormatsTest {
    @Test fun duration() {
        assertEquals("0:05", Formats.duration(5))
        assertEquals("3:25", Formats.duration(205))
        assertEquals("1:02:03", Formats.duration(3723))
        assertEquals("--:--", Formats.duration(0))
    }

    @Test fun bytes() {
        assertEquals("-", Formats.bytes(0))
        assertEquals("512 B", Formats.bytes(512))
        assertEquals("1.5 KB", Formats.bytes(1536))
        assertEquals("45.7 MB", Formats.bytes(47_919_923))
        assertEquals("1.2 GB", Formats.bytes(1_288_490_189))
    }

    @Test fun percent() {
        assertEquals("12.3%", Formats.percent(12.34f))
        assertEquals("100.0%", Formats.percent(130f))
        assertEquals("0.0%", Formats.percent(-1f))
    }

    @Test fun speedFromProgressLine() {
        assertEquals("2.34MiB/s", Formats.speedFromLine("[download]  12.3% of ~ 45.67MiB at  2.34MiB/s ETA 00:15 (frag 3/20)"))
        assertEquals("812.00KiB/s", Formats.speedFromLine("[download]   1.0% of 10.00MiB at 812.00KiB/s ETA 00:12"))
        assertNull(Formats.speedFromLine("[download] Destination: x.mp4"))
        assertNull(Formats.speedFromLine("[download]  50.0% of 10.00MiB at Unknown B/s ETA Unknown"))
    }

    @Test fun etaFromProgressLine() = assertEquals("00:15", Formats.etaFromLine("at 2MiB/s ETA 00:15"))

    @Test fun eta() {
        assertEquals("--:--", Formats.eta(-1))
        assertEquals("0:00", Formats.eta(0))
        assertEquals("1:05", Formats.eta(65))
    }

    @Test fun errors() {
        assertEquals("非公開の動画です", Errors.friendly("ERROR: [youtube] abc: Private video. Sign in if you've been granted access"))
        assertEquals(
            "YouTube にボット判定されました。時間をおくか、設定から yt-dlp を更新してください",
            Errors.friendly("WARNING: x\nERROR: [youtube] abc: Sign in to confirm you’re not a bot"),
        )
        assertEquals("取得を拒否されました（403）。設定から yt-dlp を更新してください", Errors.friendly("ERROR: unable to download video data: HTTP Error 403: Forbidden"))
        assertEquals("何か変", Errors.friendly("ERROR: 何か変"))
        assertEquals("不明なエラー", Errors.friendly(""))
    }
}
