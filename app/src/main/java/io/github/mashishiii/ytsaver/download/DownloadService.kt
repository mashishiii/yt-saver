package io.github.mashishiii.ytsaver.download

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.os.IBinder
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.app.ServiceCompat
import androidx.core.content.ContextCompat
import com.yausername.youtubedl_android.YoutubeDL
import com.yausername.youtubedl_android.YoutubeDLRequest
import io.github.mashishiii.ytsaver.MainActivity
import io.github.mashishiii.ytsaver.R
import io.github.mashishiii.ytsaver.YtSaverApp
import io.github.mashishiii.ytsaver.data.DownloadJob
import io.github.mashishiii.ytsaver.data.Errors
import io.github.mashishiii.ytsaver.data.DownloadRepository
import io.github.mashishiii.ytsaver.data.FileNames
import io.github.mashishiii.ytsaver.data.Formats
import io.github.mashishiii.ytsaver.data.HistoryEntry
import io.github.mashishiii.ytsaver.data.JobStatus
import io.github.mashishiii.ytsaver.data.Quality
import io.github.mashishiii.ytsaver.data.YoutubeUrl
import io.github.mashishiii.ytsaver.data.YtdlpOptions
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.launch
import java.io.File
import java.util.UUID

/**
 * ダウンロード用のフォアグラウンドサービス（種類: dataSync）。
 * 頼まれた順に 1 本ずつ処理し、画面を消しても続ける。
 */
class DownloadService : Service() {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val queue = Channel<String>(Channel.UNLIMITED)
    @Volatile private var currentJobId: String? = null
    private var lastNotifyAt = 0L

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onCreate() {
        super.onCreate()
        createChannels(this)
        startInForeground(buildProgressNotification(null))
        scope.launch {
            for (jobId in queue) runJob(jobId)
        }
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            ACTION_ENQUEUE -> {
                val url = intent.getStringExtra(EXTRA_URL) ?: return START_NOT_STICKY
                val job = DownloadJob(
                    id = UUID.randomUUID().toString(),
                    url = url,
                    title = intent.getStringExtra(EXTRA_TITLE) ?: url,
                    quality = Quality.fromName(intent.getStringExtra(EXTRA_QUALITY)),
                )
                DownloadRepository.add(job)
                queue.trySend(job.id)
            }
            ACTION_CANCEL -> intent.getStringExtra(EXTRA_JOB_ID)?.let { cancelJob(it) }
            ACTION_CANCEL_ALL -> DownloadRepository.jobs.value.filter { it.isActive }.forEach { cancelJob(it.id) }
        }
        if (intent?.action != ACTION_ENQUEUE && currentJobId == null) finishIfIdle()
        return START_NOT_STICKY
    }

    /** Android 15 以降の dataSync の時間制限に達したとき。 */
    override fun onTimeout(startId: Int, fgsType: Int) {
        DownloadRepository.jobs.value.filter { it.isActive }.forEach {
            cancelJob(it.id, "端末の制限時間に達したため止めました")
        }
        stopSelfNow()
    }

    override fun onDestroy() {
        scope.cancel()
        queue.close()
        super.onDestroy()
    }

    private fun cancelJob(id: String, reason: String? = null) {
        val job = DownloadRepository.get(id) ?: return
        // 保存（コピー）中は止めない。すぐ終わるので最後まで書き切る
        if (!job.isActive || job.status == JobStatus.SAVING) return
        DownloadRepository.update(id) { it.copy(status = JobStatus.CANCELED, message = reason) }
        if (currentJobId == id) runCatching { YoutubeDL.getInstance().destroyProcessById(id) }
    }

    private suspend fun runJob(jobId: String) {
        val job = DownloadRepository.get(jobId) ?: return
        if (job.status != JobStatus.QUEUED) { finishIfIdle(); return }
        currentJobId = jobId
        DownloadRepository.update(jobId) { it.copy(status = JobStatus.RUNNING) }
        notifyProgress(force = true)
        val tmpDir = File(cacheDir, "dl/$jobId").apply { deleteRecursively(); mkdirs() }
        try {
            YtdlEngine.ensureInit(this)
            val req = YoutubeDLRequest(job.url)
            YtdlpOptions.forDownload(job.quality, File(tmpDir, "%(id)s.%(ext)s").absolutePath)
                .forEach { (k, v) -> if (v == null) req.addOption(k) else req.addOption(k, v) }
            val response = YoutubeDL.getInstance().execute(req, jobId) { progress, eta, line ->
                DownloadRepository.update(jobId) { j ->
                    if (j.status != JobStatus.RUNNING) j else j.copy(
                        progress = progress.coerceIn(0f, 100f),
                        etaSec = eta,
                        speed = Formats.speedFromLine(line) ?: j.speed,
                    )
                }
                notifyProgress()
            }
            if (DownloadRepository.get(jobId)?.status == JobStatus.CANCELED) return
            if (response.exitCode != 0) error(response.err.lineSequence().lastOrNull { it.isNotBlank() } ?: "yt-dlp が失敗しました")

            val output = tmpDir.listFiles()
                ?.filter { it.isFile && it.length() > 0 && !it.name.endsWith(".part") && !it.name.endsWith(".ytdl") }
                ?.maxByOrNull { it.length() }
                ?: error("保存するファイルが見つかりません")
            DownloadRepository.update(jobId) { it.copy(status = JobStatus.SAVING, progress = 100f) }
            notifyProgress(force = true)
            val name = FileNames.forDownload(job.title, job.quality, output.extension.ifEmpty { job.quality.extension })
            val saved = MediaStoreSaver.save(this, output, name, job.quality.mimeType)
            (application as YtSaverApp).history.add(
                HistoryEntry(
                    id = jobId,
                    videoId = YoutubeUrl.videoId(job.url) ?: "",
                    title = job.title,
                    quality = job.quality,
                    uri = saved.uri.toString(),
                    displayName = saved.displayName,
                    mimeType = job.quality.mimeType,
                    sizeBytes = saved.size,
                    savedAt = System.currentTimeMillis(),
                ),
            )
            DownloadRepository.update(jobId) { it.copy(status = JobStatus.DONE, message = "ダウンロード/${MediaStoreSaver.SUB_DIR}/${saved.displayName}") }
            notifyResult(job.title, "保存しました", ok = true)
        } catch (e: YoutubeDL.CanceledException) {
            DownloadRepository.update(jobId) { if (it.status == JobStatus.CANCELED) it else it.copy(status = JobStatus.CANCELED) }
        } catch (t: Throwable) {
            if (DownloadRepository.get(jobId)?.status != JobStatus.CANCELED) {
                val msg = friendlyError(t)
                DownloadRepository.update(jobId) { it.copy(status = JobStatus.FAILED, message = msg) }
                notifyResult(job.title, msg, ok = false)
            }
        } finally {
            tmpDir.deleteRecursively()
            currentJobId = null
            finishIfIdle()
        }
    }

    private fun finishIfIdle() {
        if (DownloadRepository.jobs.value.none { it.isActive }) stopSelfNow() else notifyProgress(force = true)
    }

    private fun stopSelfNow() {
        ServiceCompat.stopForeground(this, ServiceCompat.STOP_FOREGROUND_REMOVE)
        stopSelf()
    }

    private fun startInForeground(n: Notification) {
        ServiceCompat.startForeground(this, NOTIF_PROGRESS, n, ServiceInfo.FOREGROUND_SERVICE_TYPE_DATA_SYNC)
    }

    private fun notifyProgress(force: Boolean = false) {
        val now = System.currentTimeMillis()
        if (!force && now - lastNotifyAt < 700) return
        lastNotifyAt = now
        val current = DownloadRepository.jobs.value.firstOrNull { it.status == JobStatus.RUNNING || it.status == JobStatus.SAVING }
        if (NotificationManagerCompat.from(this).areNotificationsEnabled()) {
            runCatching { NotificationManagerCompat.from(this).notify(NOTIF_PROGRESS, buildProgressNotification(current)) }
        }
    }

    private fun buildProgressNotification(job: DownloadJob?): Notification {
        val waiting = DownloadRepository.jobs.value.count { it.status == JobStatus.QUEUED }
        val b = NotificationCompat.Builder(this, CHANNEL_PROGRESS)
            .setSmallIcon(R.drawable.ic_stat_download)
            .setOngoing(true)
            .setOnlyAlertOnce(true)
            .setSilent(true)
            .setForegroundServiceBehavior(NotificationCompat.FOREGROUND_SERVICE_IMMEDIATE)
            .setContentIntent(openAppIntent())
        if (job == null) {
            b.setContentTitle("ダウンロードの準備中").setProgress(0, 0, true)
        } else {
            val text = when (job.status) {
                JobStatus.SAVING -> "ダウンロード/YTDL に保存中…"
                else -> listOfNotNull(
                    Formats.percent(job.progress),
                    job.speed,
                    if (job.etaSec >= 0) "残り ${Formats.eta(job.etaSec)}" else null,
                ).joinToString("・")
            }
            b.setContentTitle(job.title)
                .setContentText(if (waiting > 0) "$text（ほか $waiting 件待ち）" else text)
                .setProgress(100, job.progress.toInt(), job.status == JobStatus.SAVING || job.progress <= 0f)
                .addAction(0, "キャンセル", cancelIntent(job.id))
        }
        return b.build()
    }

    private fun notifyResult(title: String, text: String, ok: Boolean) {
        if (!NotificationManagerCompat.from(this).areNotificationsEnabled()) return
        val n = NotificationCompat.Builder(this, CHANNEL_RESULT)
            .setSmallIcon(R.drawable.ic_stat_download)
            .setContentTitle(if (ok) "保存しました" else "失敗しました")
            .setContentText(title)
            .setStyle(NotificationCompat.BigTextStyle().bigText("$title\n$text"))
            .setAutoCancel(true)
            .setContentIntent(openAppIntent(if (ok) MainActivity.TAB_HISTORY else null))
            .build()
        runCatching { NotificationManagerCompat.from(this).notify(title.hashCode() xor System.nanoTime().toInt(), n) }
    }

    private fun openAppIntent(tab: String? = null): PendingIntent {
        val i = Intent(this, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP)
        if (tab != null) i.putExtra(MainActivity.EXTRA_TAB, tab)
        return PendingIntent.getActivity(this, tab.hashCode(), i, PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT)
    }

    private fun cancelIntent(jobId: String): PendingIntent {
        val i = Intent(this, DownloadService::class.java).setAction(ACTION_CANCEL).putExtra(EXTRA_JOB_ID, jobId)
        return PendingIntent.getService(this, jobId.hashCode(), i, PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT)
    }

    companion object {
        const val ACTION_ENQUEUE = "io.github.mashishiii.ytsaver.ENQUEUE"
        const val ACTION_CANCEL = "io.github.mashishiii.ytsaver.CANCEL"
        const val ACTION_CANCEL_ALL = "io.github.mashishiii.ytsaver.CANCEL_ALL"
        const val EXTRA_URL = "url"
        const val EXTRA_TITLE = "title"
        const val EXTRA_QUALITY = "quality"
        const val EXTRA_JOB_ID = "jobId"
        const val CHANNEL_PROGRESS = "progress"
        const val CHANNEL_RESULT = "result"
        private const val NOTIF_PROGRESS = 1

        fun enqueue(context: Context, url: String, title: String, quality: Quality) {
            val i = Intent(context, DownloadService::class.java)
                .setAction(ACTION_ENQUEUE)
                .putExtra(EXTRA_URL, url)
                .putExtra(EXTRA_TITLE, title)
                .putExtra(EXTRA_QUALITY, quality.name)
            ContextCompat.startForegroundService(context, i)
        }

        fun cancel(context: Context, jobId: String) {
            context.startService(Intent(context, DownloadService::class.java).setAction(ACTION_CANCEL).putExtra(EXTRA_JOB_ID, jobId))
        }

        fun createChannels(context: Context) {
            val nm = context.getSystemService(NotificationManager::class.java)
            nm.createNotificationChannel(NotificationChannel(CHANNEL_PROGRESS, "ダウンロード中", NotificationManager.IMPORTANCE_LOW))
            nm.createNotificationChannel(NotificationChannel(CHANNEL_RESULT, "完了・失敗", NotificationManager.IMPORTANCE_DEFAULT))
        }

        fun friendlyError(t: Throwable): String = Errors.friendly(t)
    }
}
