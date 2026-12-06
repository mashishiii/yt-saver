package io.github.mashishiii.ytsaver.ui

import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import io.github.mashishiii.ytsaver.data.Quality
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], qualifiers = "w411dp-h841dp-xxhdpi")
class ScreensTest {
    @get:Rule val rule = createComposeRule()

    private fun download(input: InputUiState, jobs: List<io.github.mashishiii.ytsaver.data.DownloadJob> = emptyList(), actions: DownloadActions = DownloadActions()) =
        rule.setContent {
            YtSaverTheme(dark = false) {
                AppScaffold(Tab.DOWNLOAD, {}) { p -> DownloadScreen(input, jobs, p, actions) }
            }
        }

    @Test fun showsInfoAndAllQualities() {
        download(InputUiState(Samples.meta.url, InfoState.Loaded(Samples.meta)))
        rule.onNodeWithText(Samples.meta.title).assertExists()
        rule.onNodeWithText("長さ 12:34・最大 2160p").assertExists()
        for (q in Quality.entries) rule.onNodeWithTag("quality-${q.name}").assertExists()
    }

    @Test fun hides1080WhenVideoIs720() {
        download(InputUiState(Samples.meta720.url, InfoState.Loaded(Samples.meta720)))
        rule.onNodeWithTag("quality-P1080").assertDoesNotExist()
        rule.onNodeWithTag("quality-P720").assertExists()
        rule.onNodeWithTag("quality-AUDIO").assertExists()
    }

    @Test fun qualityAndDownloadCallbacks() {
        var picked: Quality? = null
        var downloads = 0
        download(
            InputUiState(Samples.meta.url, InfoState.Loaded(Samples.meta)),
            actions = DownloadActions(onQuality = { picked = it }, onDownload = { downloads++ }),
        )
        rule.onNodeWithTag("quality-AUDIO").performClick()
        rule.onNodeWithTag(TAG_DOWNLOAD).performClick()
        assertEquals(Quality.AUDIO, picked)
        assertEquals(1, downloads)
    }

    @Test fun fetchDisabledWhileEmptyOrLoading() {
        download(InputUiState(""))
        rule.onNodeWithTag(TAG_FETCH).assertIsNotEnabled()
    }

    @Test fun fetchDisabledWhileLoading() {
        download(InputUiState(Samples.meta.url, InfoState.Loading))
        rule.onNodeWithTag(TAG_FETCH).assertIsNotEnabled()
        rule.onNodeWithText("情報を取得中…（初回は準備に少し時間がかかります）").assertExists()
    }

    @Test fun fetchEnabledWithUrl() {
        download(InputUiState(Samples.meta.url))
        rule.onNodeWithTag(TAG_FETCH).assertIsEnabled()
    }

    @Test fun showsError() {
        download(InputUiState("abc", InfoState.Error("YouTube の URL を入れてください")))
        rule.onNodeWithText("YouTube の URL を入れてください").assertExists()
    }

    @Test fun progressAndCancel() {
        var canceled: String? = null
        download(InputUiState(), Samples.jobs, DownloadActions(onCancel = { canceled = it }))
        rule.onNodeWithTag("progress-j2").performScrollTo()
        rule.onNodeWithText("42.7%・3.21MiB/s・残り 0:38").assertExists()
        rule.onNodeWithTag("cancel-j2").performScrollTo().performClick()
        assertEquals("j2", canceled)
        rule.onNodeWithText("順番待ち").assertExists()
    }

    @Test fun jobOrder() {
        assertEquals(listOf("j2", "j3", "j1"), orderForDisplay(Samples.jobs).map { it.id })
    }

    @Test fun downloadButtonIsAboveNavigation() {
        download(InputUiState(Samples.meta.url, InfoState.Loaded(Samples.meta)), Samples.jobs)
        rule.onNodeWithTag(TAG_DOWNLOAD).performScrollTo()
        val btn = rule.onNodeWithTag(TAG_DOWNLOAD).fetchSemanticsNode()
        val navTop = rule.onNodeWithTag("nav-DOWNLOAD").fetchSemanticsNode().positionInRoot.y
        assertTrue("保存ボタン ${btn.positionInRoot.y + btn.size.height} が下のボタン $navTop より上",
            btn.positionInRoot.y + btn.size.height <= navTop)
    }

    @Test fun historyOpenShareAndDeleteWithConfirm() {
        var opened: String? = null
        var deleted: String? = null
        rule.setContent {
            YtSaverTheme(dark = false) {
                AppScaffold(Tab.HISTORY, {}) { p ->
                    HistoryScreen(Samples.history, emptySet(), p, HistoryActions(onOpen = { opened = it.id }, onDelete = { deleted = it.id }))
                }
            }
        }
        rule.onNodeWithTag("open-h1").performClick()
        assertEquals("h1", opened)
        rule.onNodeWithTag("delete-h1").performClick()
        assertEquals(null, deleted) // まず確認を出す
        rule.onNodeWithText("削除しますか？").assertExists()
        rule.onNodeWithTag(TAG_CONFIRM_DELETE).performClick()
        assertEquals("h1", deleted)
    }

    @Test fun historyMissingFileCanBeForgotten() {
        var forgotten: String? = null
        rule.setContent {
            YtSaverTheme(dark = false) {
                AppScaffold(Tab.HISTORY, {}) { p ->
                    HistoryScreen(Samples.history, setOf("h2"), p, HistoryActions(onForget = { forgotten = it.id }))
                }
            }
        }
        rule.onNodeWithText("ファイルが見つかりません").assertExists()
        rule.onNodeWithText("履歴から消す").performClick()
        assertEquals("h2", forgotten)
        rule.onNodeWithTag("open-h2").assertDoesNotExist()
    }

    @Test fun emptyHistory() {
        rule.setContent { YtSaverTheme(dark = false) { AppScaffold(Tab.HISTORY, {}) { p -> HistoryScreen(emptyList(), emptySet(), p, HistoryActions()) } } }
        rule.onNodeWithText("まだ保存したものはありません").assertExists()
    }

    @Test fun settingsUpdateButton() {
        var updates = 0
        rule.setContent {
            YtSaverTheme(dark = false) {
                AppScaffold(Tab.SETTINGS, {}) { p -> SettingsScreen(SettingsUiState("2026.11.30"), "0.1.0", p) { updates++ } }
            }
        }
        rule.onNodeWithText("今のバージョン: 2026.11.30").assertExists()
        rule.onNodeWithTag(TAG_UPDATE).performClick()
        assertEquals(1, updates)
    }

    @Test fun settingsUpdateDisabledWhileUpdating() {
        rule.setContent {
            YtSaverTheme(dark = false) {
                AppScaffold(Tab.SETTINGS, {}) { p -> SettingsScreen(SettingsUiState("2026.11.30", updating = true), "0.1.0", p) {} }
            }
        }
        rule.onNodeWithTag(TAG_UPDATE).assertIsNotEnabled()
    }

    @Test fun navigationSwitchesTabs() {
        var tab: Tab? = null
        rule.setContent { YtSaverTheme { AppScaffold(Tab.DOWNLOAD, { tab = it }, badge = 2) { } } }
        rule.onNodeWithText("ダウンロード（2）").assertExists()
        rule.onNodeWithTag("nav-SETTINGS").performClick()
        assertEquals(Tab.SETTINGS, tab)
    }
}
