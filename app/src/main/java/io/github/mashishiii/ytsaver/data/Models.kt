package io.github.mashishiii.ytsaver.data

/** 画面に出す動画の情報（ライブラリの型から切り離したもの）。 */
data class VideoMeta(
    val id: String,
    val url: String,
    val title: String,
    val uploader: String?,
    val durationSec: Int,
    val thumbnailUrl: String?,
    /** 取れる映像の最大の高さ。不明なら 0。 */
    val maxHeight: Int,
) {
    val availableQualities: List<Quality> get() = Quality.available(maxHeight)
}

enum class JobStatus { QUEUED, RUNNING, SAVING, DONE, FAILED, CANCELED }

data class DownloadJob(
    val id: String,
    val url: String,
    val title: String,
    val quality: Quality,
    val status: JobStatus = JobStatus.QUEUED,
    val progress: Float = 0f,
    val speed: String? = null,
    val etaSec: Long = -1,
    val message: String? = null,
) {
    val isActive: Boolean get() = status == JobStatus.QUEUED || status == JobStatus.RUNNING || status == JobStatus.SAVING
}

data class HistoryEntry(
    val id: String,
    val videoId: String,
    val title: String,
    val quality: Quality,
    val uri: String,
    val displayName: String,
    val mimeType: String,
    val sizeBytes: Long,
    val savedAt: Long,
)

/** 動画の formats から最大の高さを求める（映像のない形式は除く）。 */
fun maxVideoHeight(heights: List<Pair<Int, String?>>): Int =
    heights.filter { (h, vcodec) -> h > 0 && vcodec != "none" }.maxOfOrNull { it.first } ?: 0
