package io.github.mashishiii.ytsaver

import android.app.Application
import io.github.mashishiii.ytsaver.data.HistoryStore
import java.io.File

class YtSaverApp : Application() {
    val history: HistoryStore by lazy { HistoryStore(File(filesDir, "history.json")) }
}
