package io.github.mashishiii.ytsaver.data

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

/** ダウンロードの状態（サービスが書き、画面が読む）。 */
object DownloadRepository {
    private val _jobs = MutableStateFlow<List<DownloadJob>>(emptyList())
    val jobs: StateFlow<List<DownloadJob>> = _jobs.asStateFlow()

    fun add(job: DownloadJob) = _jobs.update { it + job }

    fun update(id: String, f: (DownloadJob) -> DownloadJob) =
        _jobs.update { list -> list.map { if (it.id == id) f(it) else it } }

    fun get(id: String): DownloadJob? = _jobs.value.firstOrNull { it.id == id }

    /** 終わったもの（完了・失敗・キャンセル）を一覧から消す。 */
    fun clearFinished() = _jobs.update { list -> list.filter { it.isActive } }

    fun dismiss(id: String) = _jobs.update { list -> list.filterNot { it.id == id && !it.isActive } }
}
