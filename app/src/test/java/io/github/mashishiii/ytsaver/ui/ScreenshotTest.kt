package io.github.mashishiii.ytsaver.ui

import android.graphics.Bitmap
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onRoot
import org.junit.Assume.assumeTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.io.File

/**
 * サンプルデータで主要画面の PNG を書き出す。
 * `./gradlew testDebugUnitTest -PshotsDir=/path --tests '*ScreenshotTest*'` のときだけ動く。
 */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35], qualifiers = "w411dp-h841dp-xxhdpi")
class ScreenshotTest {
    @get:Rule val rule = createComposeRule()
    private val dir = System.getProperty("shotsDir")?.let(::File)

    private fun shot(name: String, content: @Composable () -> Unit) {
        assumeTrue("shotsDir 未指定", dir != null)
        rule.setContent(content)
        rule.waitForIdle()
        dir!!.mkdirs()
        File(dir, "$name.png").outputStream().use {
            rule.onRoot().captureToImage().asAndroidBitmap().compress(Bitmap.CompressFormat.PNG, 100, it)
        }
    }

    @Test fun downloadInfo() = shot("v0.1-download-info") {
        YtSaverTheme(dark = false) {
            AppScaffold(Tab.DOWNLOAD, {}, badge = 2) { p ->
                DownloadScreen(InputUiState(Samples.meta.url, InfoState.Loaded(Samples.meta), Quality1080), emptyList(), p, DownloadActions())
            }
        }
    }

    @Test fun downloadProgress() = shot("v0.1-download-progress") {
        YtSaverTheme(dark = false) {
            AppScaffold(Tab.DOWNLOAD, {}, badge = 2) { p ->
                DownloadScreen(InputUiState("https://youtu.be/AAAAAAAAAAA"), Samples.jobs, p, DownloadActions())
            }
        }
    }

    @Test fun downloadDark() = shot("v0.1-download-dark") {
        YtSaverTheme(dark = true) {
            AppScaffold(Tab.DOWNLOAD, {}, badge = 2) { p ->
                DownloadScreen(InputUiState(Samples.meta.url, InfoState.Loaded(Samples.meta), Quality1080), Samples.jobs.drop(1), p, DownloadActions())
            }
        }
    }

    @Test fun history() = shot("v0.1-history") {
        YtSaverTheme(dark = false) {
            AppScaffold(Tab.HISTORY, {}) { p -> HistoryScreen(Samples.history, setOf("h3"), p, HistoryActions()) }
        }
    }

    @Test fun settings() = shot("v0.1-settings") {
        YtSaverTheme(dark = false) {
            AppScaffold(Tab.SETTINGS, {}) { p -> SettingsScreen(SettingsUiState("2026.11.30", message = "すでに最新です"), "0.1.0", p) {} }
        }
    }

    private companion object {
        val Quality1080 = io.github.mashishiii.ytsaver.data.Quality.P1080
    }
}
