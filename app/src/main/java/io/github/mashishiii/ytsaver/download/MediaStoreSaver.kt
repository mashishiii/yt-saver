package io.github.mashishiii.ytsaver.download

import android.content.ContentValues
import android.content.Context
import android.net.Uri
import android.os.Environment
import android.provider.MediaStore
import java.io.File

/** 一時ファイルを「ダウンロード/YTDL」に MediaStore 経由でコピーする（Android 10 以降）。 */
object MediaStoreSaver {
    const val SUB_DIR = "YTDL"
    val RELATIVE_PATH: String = Environment.DIRECTORY_DOWNLOADS + "/" + SUB_DIR

    data class Saved(val uri: Uri, val displayName: String, val size: Long)

    fun save(context: Context, source: File, displayName: String, mimeType: String): Saved {
        val resolver = context.contentResolver
        val values = ContentValues().apply {
            put(MediaStore.MediaColumns.DISPLAY_NAME, displayName)
            put(MediaStore.MediaColumns.MIME_TYPE, mimeType)
            put(MediaStore.MediaColumns.RELATIVE_PATH, RELATIVE_PATH)
            put(MediaStore.MediaColumns.IS_PENDING, 1)
        }
        val collection = MediaStore.Downloads.getContentUri(MediaStore.VOLUME_EXTERNAL_PRIMARY)
        val uri = resolver.insert(collection, values) ?: error("保存先を作れませんでした")
        try {
            resolver.openOutputStream(uri)?.use { out ->
                source.inputStream().use { it.copyTo(out, 1 shl 16) }
            } ?: error("保存先を開けませんでした")
            resolver.update(uri, ContentValues().apply { put(MediaStore.MediaColumns.IS_PENDING, 0) }, null, null)
        } catch (t: Throwable) {
            runCatching { resolver.delete(uri, null, null) }
            throw t
        }
        // 同名があると MediaStore が「(1)」を付けるので、実際の名前を読み直す
        val actualName = resolver.query(uri, arrayOf(MediaStore.MediaColumns.DISPLAY_NAME), null, null, null)?.use {
            if (it.moveToFirst()) it.getString(0) else null
        } ?: displayName
        return Saved(uri, actualName, source.length())
    }

    fun exists(context: Context, uri: Uri): Boolean = runCatching {
        context.contentResolver.query(uri, arrayOf(MediaStore.MediaColumns._ID), null, null, null)?.use { it.count > 0 } ?: false
    }.getOrDefault(false)
}
