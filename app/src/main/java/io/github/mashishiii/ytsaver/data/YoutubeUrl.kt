package io.github.mashishiii.ytsaver.data

import java.net.URI
import java.net.URLDecoder

/** YouTube の URL の解析。共有テキストからの取り出しと、動画 ID の抽出。 */
object YoutubeUrl {
    private val ID = Regex("^[A-Za-z0-9_-]{11}$")
    private val URL_IN_TEXT = Regex("""(?i)(?:https?://)?(?:[a-z0-9-]+\.)*(?:youtube\.com|youtu\.be|youtube-nocookie\.com)/[^\s<>"'「」（）()]*""")
    private val HOSTS = setOf(
        "youtube.com", "www.youtube.com", "m.youtube.com", "music.youtube.com",
        "youtu.be", "www.youtu.be", "youtube-nocookie.com", "www.youtube-nocookie.com",
    )
    private val PATH_PREFIXES = listOf("shorts", "live", "embed", "v", "e")

    /** 文字列（URL そのもの、または共有テキスト）から動画 ID を取り出す。見つからなければ null。 */
    fun videoId(input: String): String? {
        val text = input.trim()
        if (ID.matches(text)) return text
        for (m in URL_IN_TEXT.findAll(text)) {
            idFromUrl(m.value)?.let { return it }
        }
        return null
    }

    /** 共有テキストなどから、正規化した視聴 URL を返す。 */
    fun extract(input: String): String? = videoId(input)?.let { watchUrl(it) }

    fun watchUrl(id: String) = "https://www.youtube.com/watch?v=$id"

    private fun idFromUrl(raw: String): String? {
        val withScheme = if (raw.startsWith("http", ignoreCase = true)) raw else "https://$raw"
        val uri = runCatching { URI(withScheme.trimEnd('.', ',', '、', '。', '!', '?')) }.getOrNull() ?: return null
        val host = uri.host?.lowercase() ?: return null
        if (host !in HOSTS) return null
        val segments = (uri.rawPath ?: "").split('/').filter { it.isNotEmpty() }
        if (host.endsWith("youtu.be")) {
            return segments.firstOrNull()?.takeIf { ID.matches(it) }
        }
        query(uri.rawQuery)["v"]?.let { v -> if (ID.matches(v)) return v }
        if (segments.size >= 2 && segments[0].lowercase() in PATH_PREFIXES) {
            return segments[1].takeIf { ID.matches(it) }
        }
        return null
    }

    private fun query(raw: String?): Map<String, String> {
        if (raw.isNullOrEmpty()) return emptyMap()
        return raw.split('&').mapNotNull { part ->
            val i = part.indexOf('=')
            if (i <= 0) null else {
                val k = URLDecoder.decode(part.substring(0, i), "UTF-8")
                val v = URLDecoder.decode(part.substring(i + 1), "UTF-8")
                k to v
            }
        }.toMap()
    }
}
