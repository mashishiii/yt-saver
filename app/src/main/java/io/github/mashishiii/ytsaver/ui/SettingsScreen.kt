package io.github.mashishiii.ytsaver.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp

const val TAG_UPDATE = "update-ytdlp"

@Composable
fun SettingsScreen(state: SettingsUiState, appVersion: String, padding: PaddingValues, onUpdate: () -> Unit) {
    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(padding).padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Text("設定", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
        Card(Modifier.fillMaxWidth()) {
            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("yt-dlp", style = MaterialTheme.typography.titleMedium)
                Text("今のバージョン: ${state.ytdlpVersion ?: "確認中…"}")
                Text(
                    "YouTube 側の仕様が変わると、古い yt-dlp では保存できなくなります。うまくいかないときは更新してください。",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Button(onClick = onUpdate, enabled = !state.updating, modifier = Modifier.testTag(TAG_UPDATE)) {
                        Text("yt-dlp を最新にする")
                    }
                    if (state.updating) {
                        Spacer(Modifier.width(12.dp))
                        CircularProgressIndicator(Modifier.size(20.dp), strokeWidth = 2.dp)
                    }
                }
                state.message?.let { Text(it, color = MaterialTheme.colorScheme.primary) }
            }
        }
        Card(Modifier.fillMaxWidth()) {
            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text("利用上の注意", style = MaterialTheme.typography.titleMedium)
                Text(
                    "YouTube の利用規約では、公式機能以外でのダウンロードは禁止されています。" +
                        "個人利用に限り、自分の動画や、ダウンロードが許可された動画（クリエイティブ・コモンズなど）だけに使ってください。",
                    style = MaterialTheme.typography.bodyMedium,
                )
            }
        }
        Card(Modifier.fillMaxWidth()) {
            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text("このアプリについて", style = MaterialTheme.typography.titleMedium)
                Text("yt-saver $appVersion")
                Text("保存先: ダウンロード/YTDL", style = MaterialTheme.typography.bodySmall)
                Text("処理はすべて端末内（yt-dlp・ffmpeg）。外部の変換サーバーは使いません。", style = MaterialTheme.typography.bodySmall)
                Text("github.com/mashishiii/yt-saver（GPL-3.0）", style = MaterialTheme.typography.bodySmall)
            }
        }
    }
}
