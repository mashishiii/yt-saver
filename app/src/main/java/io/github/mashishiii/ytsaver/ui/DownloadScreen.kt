package io.github.mashishiii.ytsaver.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import io.github.mashishiii.ytsaver.data.DownloadJob
import io.github.mashishiii.ytsaver.data.Formats
import io.github.mashishiii.ytsaver.data.JobStatus
import io.github.mashishiii.ytsaver.data.Quality
import io.github.mashishiii.ytsaver.data.VideoMeta

const val TAG_FETCH = "fetch"
const val TAG_DOWNLOAD = "download"
const val TAG_INFO_CARD = "info-card"

class DownloadActions(
    val onUrlChange: (String) -> Unit = {},
    val onPaste: () -> Unit = {},
    val onFetch: () -> Unit = {},
    val onQuality: (Quality) -> Unit = {},
    val onDownload: () -> Unit = {},
    val onCancel: (String) -> Unit = {},
    val onDismiss: (String) -> Unit = {},
    val onClearFinished: () -> Unit = {},
)

@Composable
fun DownloadScreen(
    input: InputUiState,
    jobs: List<DownloadJob>,
    padding: PaddingValues,
    actions: DownloadActions,
) {
    Column(
        Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(padding)
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Text("YouTube を保存", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
        OutlinedTextField(
            value = input.url,
            onValueChange = actions.onUrlChange,
            label = { Text("動画の URL") },
            placeholder = { Text("https://youtu.be/…") },
            singleLine = true,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Uri, imeAction = ImeAction.Search),
            keyboardActions = KeyboardActions(onSearch = { actions.onFetch() }),
            modifier = Modifier.fillMaxWidth(),
        )
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedButton(onClick = actions.onPaste) { Text("貼り付け") }
            Button(
                onClick = actions.onFetch,
                enabled = input.url.isNotBlank() && input.info !is InfoState.Loading,
                modifier = Modifier.testTag(TAG_FETCH),
            ) { Text("情報を取得") }
        }
        Text(
            "YouTube アプリの「共有」からこのアプリを選んでも入れられます。",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )

        when (val info = input.info) {
            InfoState.Idle -> Unit
            InfoState.Loading -> Row(verticalAlignment = Alignment.CenterVertically) {
                CircularProgressIndicator(Modifier.size(20.dp), strokeWidth = 2.dp)
                Spacer(Modifier.width(12.dp))
                Text("情報を取得中…（初回は準備に少し時間がかかります）")
            }
            is InfoState.Error -> Text(info.message, color = MaterialTheme.colorScheme.error)
            is InfoState.Loaded -> InfoCard(info.meta, input.quality, actions)
        }

        if (jobs.isNotEmpty()) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("ダウンロード", style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
                if (jobs.any { !it.isActive }) TextButton(onClick = actions.onClearFinished) { Text("終わったものを消す") }
            }
            orderForDisplay(jobs).forEach { JobCard(it, actions) }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun InfoCard(meta: VideoMeta, quality: Quality, actions: DownloadActions) {
    Card(Modifier.fillMaxWidth().testTag(TAG_INFO_CARD)) {
        Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                RemoteImage(
                    meta.thumbnailUrl,
                    Modifier.width(144.dp).aspectRatio(16f / 9f).clip(RoundedCornerShape(8.dp)),
                )
                Column(Modifier.weight(1f)) {
                    Text(meta.title, style = MaterialTheme.typography.titleSmall, maxLines = 3, overflow = TextOverflow.Ellipsis)
                    meta.uploader?.let { Text(it, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant) }
                    Text(
                        "長さ ${Formats.duration(meta.durationSec)}" + if (meta.maxHeight > 0) "・最大 ${meta.maxHeight}p" else "",
                        style = MaterialTheme.typography.bodySmall,
                    )
                }
            }
            Text("形式", style = MaterialTheme.typography.labelLarge)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                meta.availableQualities.forEach { q ->
                    FilterChip(
                        selected = q == quality,
                        onClick = { actions.onQuality(q) },
                        label = { Text(if (q.isAudio) q.label else "${q.label} MP4") },
                        modifier = Modifier.testTag("quality-${q.name}"),
                    )
                }
            }
            Button(onClick = actions.onDownload, modifier = Modifier.fillMaxWidth().testTag(TAG_DOWNLOAD)) {
                Text("ダウンロード/YTDL に保存")
            }
        }
    }
}

@Composable
private fun JobCard(job: DownloadJob, actions: DownloadActions) {
    val colors = when (job.status) {
        JobStatus.FAILED -> CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.errorContainer)
        else -> CardDefaults.cardColors()
    }
    Card(Modifier.fillMaxWidth().testTag("job-${job.id}"), colors = colors) {
        Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text(job.title, style = MaterialTheme.typography.titleSmall, maxLines = 2, overflow = TextOverflow.Ellipsis)
            Text(job.quality.label, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            when (job.status) {
                JobStatus.QUEUED -> Text("順番待ち")
                JobStatus.RUNNING -> {
                    LinearProgressIndicator(progress = { job.progress / 100f }, modifier = Modifier.fillMaxWidth().height(6.dp))
                    Text(
                        listOfNotNull(
                            Formats.percent(job.progress),
                            job.speed,
                            if (job.etaSec >= 0) "残り ${Formats.eta(job.etaSec)}" else null,
                        ).joinToString("・"),
                        modifier = Modifier.testTag("progress-${job.id}"),
                    )
                }
                JobStatus.SAVING -> {
                    LinearProgressIndicator(Modifier.fillMaxWidth().height(6.dp))
                    Text("ダウンロード/YTDL に保存中…")
                }
                JobStatus.DONE -> Text("保存しました: ${job.message ?: ""}", color = MaterialTheme.colorScheme.primary)
                JobStatus.FAILED -> Text("失敗: ${job.message ?: ""}", color = MaterialTheme.colorScheme.onErrorContainer)
                JobStatus.CANCELED -> Text(job.message ?: "キャンセルしました")
            }
            Row(Modifier.widthIn(min = 0.dp)) {
                Spacer(Modifier.weight(1f))
                if (job.isActive && job.status != JobStatus.SAVING) {
                    TextButton(onClick = { actions.onCancel(job.id) }, modifier = Modifier.testTag("cancel-${job.id}")) { Text("キャンセル") }
                } else if (!job.isActive) {
                    TextButton(onClick = { actions.onDismiss(job.id) }) { Text("閉じる") }
                }
            }
        }
    }
}

/** 表示順: 処理中 → 順番待ち（頼んだ順）→ 終わったもの（新しい順）。 */
fun orderForDisplay(jobs: List<DownloadJob>): List<DownloadJob> =
    jobs.filter { it.status == JobStatus.RUNNING || it.status == JobStatus.SAVING } +
        jobs.filter { it.status == JobStatus.QUEUED } +
        jobs.filter { !it.isActive }.asReversed()
