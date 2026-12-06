package io.github.mashishiii.ytsaver.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import io.github.mashishiii.ytsaver.YtSaverApp
import io.github.mashishiii.ytsaver.data.DownloadRepository
import io.github.mashishiii.ytsaver.data.Errors
import io.github.mashishiii.ytsaver.data.HistoryEntry
import io.github.mashishiii.ytsaver.data.Quality
import io.github.mashishiii.ytsaver.data.VideoMeta
import io.github.mashishiii.ytsaver.data.YoutubeUrl
import io.github.mashishiii.ytsaver.download.DownloadService
import io.github.mashishiii.ytsaver.download.YtdlEngine
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

sealed interface InfoState {
    data object Idle : InfoState
    data object Loading : InfoState
    data class Loaded(val meta: VideoMeta) : InfoState
    data class Error(val message: String) : InfoState
}

data class InputUiState(
    val url: String = "",
    val info: InfoState = InfoState.Idle,
    val quality: Quality = Quality.BEST,
)

data class SettingsUiState(
    val ytdlpVersion: String? = null,
    val updating: Boolean = false,
    val message: String? = null,
)

class AppViewModel(app: Application) : AndroidViewModel(app) {
    private val history = (app as YtSaverApp).history

    private val _input = MutableStateFlow(InputUiState())
    val input: StateFlow<InputUiState> = _input.asStateFlow()
    val jobs = DownloadRepository.jobs
    val historyEntries: StateFlow<List<HistoryEntry>> = history.entries

    private val _settings = MutableStateFlow(SettingsUiState())
    val settings: StateFlow<SettingsUiState> = _settings.asStateFlow()

    private var fetchJob: Job? = null

    fun onUrlChange(text: String) {
        _input.update { it.copy(url = text, info = if (it.info is InfoState.Loading) it.info else InfoState.Idle) }
    }

    /** 共有や貼り付けで受け取ったテキスト。URL が取れたら情報を自動で取りに行く。 */
    fun onSharedText(text: String) {
        val url = YoutubeUrl.extract(text)
        if (url == null) {
            _input.update { it.copy(url = text.trim(), info = InfoState.Error("YouTube の URL が見つかりませんでした")) }
            return
        }
        _input.update { it.copy(url = url) }
        fetchInfo()
    }

    fun fetchInfo() {
        val url = YoutubeUrl.extract(_input.value.url)
        if (url == null) {
            _input.update { it.copy(info = InfoState.Error("YouTube の URL を入れてください")) }
            return
        }
        fetchJob?.cancel()
        _input.update { it.copy(url = url, info = InfoState.Loading) }
        fetchJob = viewModelScope.launch {
            val result = runCatching { YtdlEngine.fetchInfo(getApplication(), url) }
            _input.update { st ->
                result.fold(
                    onSuccess = { meta ->
                        val q = if (st.quality in meta.availableQualities) st.quality else Quality.BEST
                        st.copy(info = InfoState.Loaded(meta), quality = q)
                    },
                    onFailure = { st.copy(info = InfoState.Error("情報を取れませんでした: " + Errors.friendly(it))) },
                )
            }
        }
    }

    fun onQualityChange(q: Quality) = _input.update { it.copy(quality = q) }

    fun startDownload() {
        val st = _input.value
        val meta = (st.info as? InfoState.Loaded)?.meta ?: return
        DownloadService.enqueue(getApplication(), meta.url, meta.title, st.quality)
    }

    fun cancel(jobId: String) = DownloadService.cancel(getApplication(), jobId)
    fun dismiss(jobId: String) = DownloadRepository.dismiss(jobId)
    fun clearFinished() = DownloadRepository.clearFinished()
    fun removeFromHistory(id: String) = history.remove(id)

    fun loadVersion() {
        if (_settings.value.ytdlpVersion != null) return
        viewModelScope.launch {
            val v = runCatching { YtdlEngine.version(getApplication()) }.getOrNull()
            _settings.update { it.copy(ytdlpVersion = v ?: "不明") }
        }
    }

    fun updateYtdlp() {
        if (_settings.value.updating) return
        _settings.update { it.copy(updating = true, message = null) }
        viewModelScope.launch {
            val result = runCatching { YtdlEngine.update(getApplication()) }
            val v = runCatching { YtdlEngine.version(getApplication()) }.getOrNull()
            _settings.update {
                it.copy(
                    updating = false,
                    ytdlpVersion = v ?: it.ytdlpVersion,
                    message = result.fold(
                        onSuccess = { updated -> if (updated) "最新版に更新しました" else "すでに最新です" },
                        onFailure = { e -> "更新できませんでした: " + Errors.friendly(e) },
                    ),
                )
            }
        }
    }
}
