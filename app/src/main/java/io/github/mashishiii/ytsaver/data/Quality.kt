package io.github.mashishiii.ytsaver.data

/** 保存する形式。 */
enum class Quality(val label: String, val tag: String, val isAudio: Boolean, val maxHeight: Int?) {
    BEST("最高", "最高画質", false, null),
    P1080("1080p", "1080p", false, 1080),
    P720("720p", "720p", false, 720),
    AUDIO("音声のみ (M4A)", "音声", true, null);

    val extension: String get() = if (isAudio) "m4a" else "mp4"
    val mimeType: String get() = if (isAudio) "audio/mp4" else "video/mp4"

    companion object {
        /**
         * 動画の最大の高さ（取れなければ 0）から、選べる形式を返す。
         * 最大より上の固定画質は意味がないので出さない（最高を選べば同じになる）。
         */
        fun available(maxHeight: Int): List<Quality> = entries.filter { q ->
            q.maxHeight == null || maxHeight <= 0 || maxHeight >= q.maxHeight
        }

        fun fromName(name: String?): Quality = entries.firstOrNull { it.name == name } ?: BEST
    }
}

/** 形式から yt-dlp のオプションを組み立てる。値のないオプションは second が null。 */
object YtdlpOptions {
    fun forDownload(quality: Quality, outputTemplate: String): List<Pair<String, String?>> {
        val opts = mutableListOf<Pair<String, String?>>(
            "--no-playlist" to null,
            "--no-mtime" to null,
            "--no-part" to null,
            "-o" to outputTemplate,
        )
        if (quality.isAudio) {
            opts += "-f" to "ba[ext=m4a]/ba/b"
            opts += "-x" to null
            opts += "--audio-format" to "m4a"
        } else {
            // 解像度を最優先し、同じ解像度なら mp4 / m4a を選ぶ。最後は必ず mp4 にまとめる
            opts += "-f" to "bv*+ba/b"
            opts += "-S" to sortFor(quality)
            opts += "--merge-output-format" to "mp4"
            opts += "--remux-video" to "mp4"
        }
        return opts
    }

    fun sortFor(quality: Quality): String =
        if (quality.maxHeight == null) "res,ext:mp4:m4a" else "res:${quality.maxHeight},ext:mp4:m4a"

    /** 情報取得用。 */
    fun forInfo(): List<Pair<String, String?>> = listOf("--no-playlist" to null)

    /** コマンドライン風の文字列（表示・テスト用）。 */
    fun toArgs(opts: List<Pair<String, String?>>): List<String> =
        opts.flatMap { (k, v) -> if (v == null) listOf(k) else listOf(k, v) }
}
