package io.github.mashishiii.ytsaver.data

import java.util.Locale

/** 表示用の整形。 */
object Formats {
    fun duration(seconds: Int): String {
        if (seconds <= 0) return "--:--"
        val h = seconds / 3600
        val m = (seconds % 3600) / 60
        val s = seconds % 60
        return if (h > 0) String.format(Locale.ROOT, "%d:%02d:%02d", h, m, s)
        else String.format(Locale.ROOT, "%d:%02d", m, s)
    }

    fun bytes(n: Long): String {
        if (n <= 0) return "-"
        val units = listOf("B", "KB", "MB", "GB")
        var v = n.toDouble()
        var i = 0
        while (v >= 1024 && i < units.lastIndex) { v /= 1024; i++ }
        return if (i == 0) "$n B" else String.format(Locale.ROOT, "%.1f %s", v, units[i])
    }

    fun percent(p: Float): String = String.format(Locale.ROOT, "%.1f%%", p.coerceIn(0f, 100f))

    private val SPEED = Regex("""at\s+(~?\s*[\d.]+\s*[KMGT]?i?B/s)""")
    private val ETA = Regex("""ETA\s+([\d:]+)""")

    /** yt-dlp の進捗行（例: "[download]  12.3% of ~ 45.67MiB at  2.34MiB/s ETA 00:15"）から速度を取り出す。 */
    fun speedFromLine(line: String): String? =
        SPEED.find(line)?.groupValues?.get(1)?.replace(" ", "")?.removePrefix("~")

    fun etaFromLine(line: String): String? = ETA.find(line)?.groupValues?.get(1)

    /** 残り秒数（負なら不明）。 */
    fun eta(seconds: Long): String = if (seconds < 0) "--:--" else duration(seconds.toInt()).let {
        if (seconds == 0L) "0:00" else it
    }
}
