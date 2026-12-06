package io.github.mashishiii.ytsaver.ui

import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp

enum class Tab(val label: String, val symbol: String) {
    DOWNLOAD("ダウンロード", "⬇"),
    HISTORY("履歴", "☰"),
    SETTINGS("設定", "⚙"),
}

/** 下のボタンで 3 画面を切り替える。中身には Scaffold の余白を渡すので、下のボタンに重ならない。 */
@Composable
fun AppScaffold(
    tab: Tab,
    onTab: (Tab) -> Unit,
    badge: Int = 0,
    content: @Composable (PaddingValues) -> Unit,
) {
    Scaffold(
        bottomBar = {
            NavigationBar {
                Tab.entries.forEach { t ->
                    NavigationBarItem(
                        selected = t == tab,
                        onClick = { onTab(t) },
                        icon = { Text(t.symbol, fontSize = 20.sp, fontWeight = FontWeight.Bold) },
                        label = { Text(if (t == Tab.DOWNLOAD && badge > 0) "${t.label}（$badge）" else t.label) },
                        modifier = Modifier.testTag("nav-${t.name}"),
                    )
                }
            }
        },
    ) { padding ->
        content(padding)
    }
}

