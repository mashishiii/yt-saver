package io.github.mashishiii.ytsaver.data

/** yt-dlp のエラーを日本語の短い説明にする。 */
object Errors {
    fun friendly(t: Throwable): String = friendly(t.message ?: t.javaClass.simpleName)

    fun friendly(message: String): String {
        val lines = message.lines().filter { it.isNotBlank() }
        val raw = (lines.lastOrNull { it.contains("ERROR", true) } ?: lines.lastOrNull())?.trim() ?: "不明なエラー"
        return when {
            raw.contains("Sign in to confirm", true) -> "YouTube にボット判定されました。時間をおくか、設定から yt-dlp を更新してください"
            raw.contains("Private video", true) -> "非公開の動画です"
            raw.contains("members-only", true) || raw.contains("Join this channel", true) -> "メンバー限定の動画です"
            raw.contains("Video unavailable", true) -> "この動画は再生できません"
            raw.contains("HTTP Error 403", true) -> "取得を拒否されました（403）。設定から yt-dlp を更新してください"
            raw.contains("Unable to resolve host", true) || raw.contains("Failed to resolve", true) ||
                raw.contains("getaddrinfo", true) -> "ネットに接続できません"
            else -> raw.removePrefix("ERROR: ").take(200)
        }
    }
}
