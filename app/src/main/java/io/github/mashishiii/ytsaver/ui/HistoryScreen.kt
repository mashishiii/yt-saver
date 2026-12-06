package io.github.mashishiii.ytsaver.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import io.github.mashishiii.ytsaver.data.Formats
import io.github.mashishiii.ytsaver.data.HistoryEntry
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

const val TAG_CONFIRM_DELETE = "confirm-delete"

class HistoryActions(
    val onOpen: (HistoryEntry) -> Unit = {},
    val onShare: (HistoryEntry) -> Unit = {},
    val onDelete: (HistoryEntry) -> Unit = {},
    val onForget: (HistoryEntry) -> Unit = {},
)

@Composable
fun HistoryScreen(
    entries: List<HistoryEntry>,
    missing: Set<String>,
    padding: PaddingValues,
    actions: HistoryActions,
) {
    var confirm by remember { mutableStateOf<HistoryEntry?>(null) }
    if (entries.isEmpty()) {
        Box(Modifier.fillMaxSize().padding(padding), contentAlignment = Alignment.Center) {
            Text("まだ保存したものはありません", color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    } else {
        LazyColumn(
            Modifier.fillMaxSize(),
            contentPadding = PaddingValues(
                start = 16.dp, end = 16.dp,
                top = padding.calculateTopPadding() + 16.dp,
                bottom = padding.calculateBottomPadding() + 16.dp,
            ),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            item { Text("保存した履歴", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold) }
            items(entries, key = { it.id }) { e ->
                HistoryRow(e, e.id in missing, actions) { confirm = e }
            }
        }
    }
    confirm?.let { e ->
        AlertDialog(
            onDismissRequest = { confirm = null },
            title = { Text("削除しますか？") },
            text = { Text("「${e.displayName}」を端末から削除します。元に戻せません。") },
            confirmButton = { TextButton(onClick = { confirm = null; actions.onDelete(e) }, modifier = Modifier.testTag(TAG_CONFIRM_DELETE)) { Text("削除") } },
            dismissButton = { TextButton(onClick = { confirm = null }) { Text("やめる") } },
        )
    }
}

private val dateFormat = SimpleDateFormat("yyyy/MM/dd HH:mm", Locale.JAPAN)

@Composable
private fun HistoryRow(e: HistoryEntry, isMissing: Boolean, actions: HistoryActions, onAskDelete: () -> Unit) {
    Card(Modifier.fillMaxWidth().testTag("history-${e.id}")) {
        Column(Modifier.padding(12.dp)) {
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                RemoteImage(
                    if (e.videoId.isNotEmpty()) "https://i.ytimg.com/vi/${e.videoId}/mqdefault.jpg" else null,
                    Modifier.width(112.dp).aspectRatio(16f / 9f).clip(RoundedCornerShape(6.dp)),
                )
                Column(Modifier.weight(1f)) {
                    Text(e.title, style = MaterialTheme.typography.titleSmall, maxLines = 2, overflow = TextOverflow.Ellipsis)
                    Text(
                        "${e.quality.label}・${Formats.bytes(e.sizeBytes)}・${dateFormat.format(Date(e.savedAt))}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    if (isMissing) Text("ファイルが見つかりません", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error)
                }
            }
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                if (isMissing) {
                    TextButton(onClick = { actions.onForget(e) }) { Text("履歴から消す") }
                } else {
                    TextButton(onClick = { actions.onOpen(e) }, modifier = Modifier.testTag("open-${e.id}")) { Text("開く") }
                    TextButton(onClick = { actions.onShare(e) }) { Text("共有") }
                    TextButton(onClick = onAskDelete, modifier = Modifier.testTag("delete-${e.id}")) { Text("削除") }
                }
            }
        }
    }
}
