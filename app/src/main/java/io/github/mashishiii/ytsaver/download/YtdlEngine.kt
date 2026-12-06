package io.github.mashishiii.ytsaver.download

import android.content.Context
import com.yausername.ffmpeg.FFmpeg
import com.yausername.youtubedl_android.YoutubeDL
import com.yausername.youtubedl_android.YoutubeDLRequest
import io.github.mashishiii.ytsaver.data.VideoMeta
import io.github.mashishiii.ytsaver.data.YtdlpOptions
import io.github.mashishiii.ytsaver.data.maxVideoHeight
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext

/** youtubedl-android（yt-dlp + Python + ffmpeg）の窓口。すべて端末内で動く。 */
object YtdlEngine {
    private val initLock = Mutex()
    @Volatile private var ready = false

    /** 初回は Python などの展開で数秒かかる。 */
    suspend fun ensureInit(context: Context) {
        if (ready) return
        initLock.withLock {
            if (ready) return
            withContext(Dispatchers.IO) {
                val app = context.applicationContext
                YoutubeDL.getInstance().init(app)
                FFmpeg.getInstance().init(app)
            }
            ready = true
        }
    }

    suspend fun fetchInfo(context: Context, url: String): VideoMeta {
        ensureInit(context)
        return withContext(Dispatchers.IO) {
            val req = YoutubeDLRequest(url)
            YtdlpOptions.forInfo().forEach { (k, v) -> if (v == null) req.addOption(k) else req.addOption(k, v) }
            val info = YoutubeDL.getInstance().getInfo(req)
            val heights = info.formats.orEmpty().map { it.height to it.vcodec }
            VideoMeta(
                id = info.id ?: "",
                url = url,
                title = info.title ?: info.fulltitle ?: "(タイトルなし)",
                uploader = info.uploader,
                durationSec = info.duration,
                thumbnailUrl = info.thumbnail,
                maxHeight = maxVideoHeight(heights).takeIf { it > 0 } ?: info.height,
            )
        }
    }

    suspend fun version(context: Context): String? {
        ensureInit(context)
        return withContext(Dispatchers.IO) {
            val yt = YoutubeDL.getInstance()
            yt.versionName(context.applicationContext) ?: yt.version(context.applicationContext)
        }
    }

    /** yt-dlp を最新の安定版にする。更新したら true、すでに最新なら false。 */
    suspend fun update(context: Context): Boolean {
        ensureInit(context)
        return withContext(Dispatchers.IO) {
            YoutubeDL.getInstance().updateYoutubeDL(
                context.applicationContext, YoutubeDL.UpdateChannel.STABLE,
            ) == YoutubeDL.UpdateStatus.DONE
        }
    }
}
