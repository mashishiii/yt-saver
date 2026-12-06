package io.github.mashishiii.ytsaver.ui

import io.github.mashishiii.ytsaver.data.DownloadJob
import io.github.mashishiii.ytsaver.data.HistoryEntry
import io.github.mashishiii.ytsaver.data.JobStatus
import io.github.mashishiii.ytsaver.data.Quality
import io.github.mashishiii.ytsaver.data.VideoMeta

/** 画面テスト・スクショ用のサンプルデータ（実在の動画ではない）。 */
object Samples {
    val meta = VideoMeta(
        id = "AAAAAAAAAAA",
        url = "https://www.youtube.com/watch?v=AAAAAAAAAAA",
        title = "【自作】Pixel Fold で GNSS モニターを作ってみた（車載テスト）",
        uploader = "mashishiii",
        durationSec = 754,
        thumbnailUrl = null,
        maxHeight = 2160,
    )
    val meta720 = meta.copy(maxHeight = 720, title = "720p までの動画")

    val jobs = listOf(
        DownloadJob("j1", meta.url, "夜のドライブ記録 2026-12-01", Quality.P1080, JobStatus.DONE, 100f, message = "ダウンロード/YTDL/夜のドライブ記録 2026-12-01 [1080p].mp4"),
        DownloadJob("j2", meta.url, meta.title, Quality.BEST, JobStatus.RUNNING, 42.7f, "3.21MiB/s", 38),
        DownloadJob("j3", meta.url, "作業用 BGM", Quality.AUDIO, JobStatus.QUEUED),
    )

    val history = listOf(
        HistoryEntry("h1", "AAAAAAAAAAA", meta.title, Quality.BEST, "content://media/external/downloads/11", "a.mp4", "video/mp4", 187_000_000L, 1796600000000L),
        HistoryEntry("h2", "BBBBBBBBBBB", "作業用 BGM（クリエイティブ・コモンズ）", Quality.AUDIO, "content://media/external/downloads/12", "b.m4a", "audio/mp4", 54_200_000L, 1796500000000L),
        HistoryEntry("h3", "CCCCCCCCCCC", "夜のドライブ記録 2026-12-01", Quality.P1080, "content://media/external/downloads/13", "c.mp4", "video/mp4", 98_400_000L, 1796400000000L),
    )
}
