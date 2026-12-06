package io.github.mashishiii.ytsaver.data

/** 保存ファイル名の組み立て。 */
object FileNames {
    /** 名前全体（拡張子込み）の上限バイト数。多くのファイルシステムの 255 バイトより余裕を持たせる。 */
    const val MAX_BYTES = 200

    private val ILLEGAL = Regex("""[\\/:*?"<>|\u0000-\u001F\u007F]""")
    private val SPACES = Regex("""\s+""")

    fun sanitize(title: String, maxBytes: Int = 150): String {
        var s = ILLEGAL.replace(title, "_")
        s = SPACES.replace(s, " ").trim().trim('.', ' ')
        s = truncateUtf8(s, maxBytes).trim().trimEnd('.')
        return s.ifEmpty { "video" }
    }

    /** 「タイトル [画質].拡張子」 */
    fun forDownload(title: String, quality: Quality, ext: String = quality.extension): String {
        val suffix = " [${quality.tag}].$ext"
        val budget = MAX_BYTES - suffix.toByteArray(Charsets.UTF_8).size
        return sanitize(title, budget) + suffix
    }

    /** UTF-8 で maxBytes 以下になるよう、文字の途中で切らずに切り詰める。 */
    fun truncateUtf8(s: String, maxBytes: Int): String {
        if (s.toByteArray(Charsets.UTF_8).size <= maxBytes) return s
        val sb = StringBuilder()
        var bytes = 0
        var i = 0
        while (i < s.length) {
            val cp = s.codePointAt(i)
            val len = String(Character.toChars(cp)).toByteArray(Charsets.UTF_8).size
            if (bytes + len > maxBytes) break
            sb.appendCodePoint(cp)
            bytes += len
            i += Character.charCount(cp)
        }
        return sb.toString()
    }
}
