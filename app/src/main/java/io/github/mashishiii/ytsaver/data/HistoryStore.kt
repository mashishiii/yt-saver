package io.github.mashishiii.ytsaver.data

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import org.json.JSONArray
import org.json.JSONObject
import java.io.File

/** 保存履歴。アプリ専用領域の JSON ファイルに新しい順で持つ。 */
class HistoryStore(private val file: File) {
    private val _entries = MutableStateFlow(load())
    val entries: StateFlow<List<HistoryEntry>> = _entries.asStateFlow()

    @Synchronized
    fun add(entry: HistoryEntry) {
        _entries.value = listOf(entry) + _entries.value.filterNot { it.id == entry.id }
        save()
    }

    @Synchronized
    fun remove(id: String) {
        _entries.value = _entries.value.filterNot { it.id == id }
        save()
    }

    private fun load(): List<HistoryEntry> = runCatching {
        if (!file.exists()) emptyList() else decode(file.readText())
    }.getOrDefault(emptyList())

    private fun save() {
        file.parentFile?.mkdirs()
        val tmp = File(file.path + ".tmp")
        tmp.writeText(encode(_entries.value))
        if (!tmp.renameTo(file)) {
            file.writeText(tmp.readText()); tmp.delete()
        }
    }

    companion object {
        fun encode(list: List<HistoryEntry>): String = JSONArray().apply {
            list.forEach { e ->
                put(JSONObject().apply {
                    put("id", e.id); put("videoId", e.videoId); put("title", e.title)
                    put("quality", e.quality.name); put("uri", e.uri); put("displayName", e.displayName)
                    put("mimeType", e.mimeType); put("sizeBytes", e.sizeBytes); put("savedAt", e.savedAt)
                })
            }
        }.toString()

        fun decode(json: String): List<HistoryEntry> {
            val arr = JSONArray(json)
            return (0 until arr.length()).mapNotNull { i ->
                val o = arr.optJSONObject(i) ?: return@mapNotNull null
                val uri = o.optString("uri").takeIf { it.isNotEmpty() } ?: return@mapNotNull null
                HistoryEntry(
                    id = o.optString("id", uri),
                    videoId = o.optString("videoId"),
                    title = o.optString("title"),
                    quality = Quality.fromName(o.optString("quality")),
                    uri = uri,
                    displayName = o.optString("displayName"),
                    mimeType = o.optString("mimeType", "video/mp4"),
                    sizeBytes = o.optLong("sizeBytes"),
                    savedAt = o.optLong("savedAt"),
                )
            }
        }
    }
}
