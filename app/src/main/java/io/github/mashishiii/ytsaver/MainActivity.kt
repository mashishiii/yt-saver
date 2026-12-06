package io.github.mashishiii.ytsaver

import android.Manifest
import android.app.RecoverableSecurityException
import android.content.ClipboardManager
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.MediaStore
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.IntentSenderRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.github.mashishiii.ytsaver.data.HistoryEntry
import io.github.mashishiii.ytsaver.download.MediaStoreSaver
import io.github.mashishiii.ytsaver.ui.AppScaffold
import io.github.mashishiii.ytsaver.ui.AppViewModel
import io.github.mashishiii.ytsaver.ui.DownloadActions
import io.github.mashishiii.ytsaver.ui.DownloadScreen
import io.github.mashishiii.ytsaver.ui.HistoryActions
import io.github.mashishiii.ytsaver.ui.HistoryScreen
import io.github.mashishiii.ytsaver.ui.SettingsScreen
import io.github.mashishiii.ytsaver.ui.Tab
import io.github.mashishiii.ytsaver.ui.YtSaverTheme
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

class MainActivity : ComponentActivity() {
    private val vm: AppViewModel by viewModels()
    private var requestedTab by mutableStateOf<Tab?>(null)

    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)
        if (savedInstanceState == null) handleIntent(intent)
        setContent { YtSaverTheme { AppRoot() } }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        handleIntent(intent)
    }

    private fun handleIntent(intent: Intent?) {
        intent ?: return
        if (intent.action == Intent.ACTION_SEND && intent.type?.startsWith("text/") == true) {
            val text = listOfNotNull(
                intent.getStringExtra(Intent.EXTRA_TEXT),
                intent.getStringExtra(Intent.EXTRA_SUBJECT),
            ).joinToString("\n")
            if (text.isNotBlank()) {
                vm.onSharedText(text)
                requestedTab = Tab.DOWNLOAD
            }
        }
        intent.getStringExtra(EXTRA_TAB)?.let { name -> requestedTab = Tab.entries.firstOrNull { it.name == name } }
    }

    @Composable
    private fun AppRoot() {
        val context = LocalContext.current
        val input by vm.input.collectAsStateWithLifecycle()
        val jobs by vm.jobs.collectAsStateWithLifecycle()
        val history by vm.historyEntries.collectAsStateWithLifecycle()
        val settings by vm.settings.collectAsStateWithLifecycle()
        var tab by remember { mutableStateOf(Tab.DOWNLOAD) }
        var missing by remember { mutableStateOf(emptySet<String>()) }
        var pendingDelete by remember { mutableStateOf<HistoryEntry?>(null) }

        LaunchedEffect(requestedTab) { requestedTab?.let { tab = it; requestedTab = null } }
        LaunchedEffect(tab, history) {
            if (tab == Tab.HISTORY) {
                missing = withContext(Dispatchers.IO) {
                    history.filterNot { MediaStoreSaver.exists(context, Uri.parse(it.uri)) }.map { it.id }.toSet()
                }
            }
            if (tab == Tab.SETTINGS) vm.loadVersion()
        }

        val notifPermission = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { }
        val deleteLauncher = rememberLauncherForActivityResult(ActivityResultContracts.StartIntentSenderForResult()) { r ->
            val e = pendingDelete
            pendingDelete = null
            if (e != null && r.resultCode == RESULT_OK) vm.removeFromHistory(e.id)
        }

        fun startDownload() {
            if (Build.VERSION.SDK_INT >= 33 &&
                ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
            ) {
                notifPermission.launch(Manifest.permission.POST_NOTIFICATIONS)
            }
            vm.startDownload()
        }

        fun delete(e: HistoryEntry) {
            val uri = Uri.parse(e.uri)
            try {
                context.contentResolver.delete(uri, null, null)
                vm.removeFromHistory(e.id)
            } catch (se: SecurityException) {
                // 再インストール後など、アプリが持ち主でなくなったファイルは端末の確認画面を出す
                val sender = when {
                    Build.VERSION.SDK_INT >= 30 -> MediaStore.createDeleteRequest(context.contentResolver, listOf(uri)).intentSender
                    se is RecoverableSecurityException -> se.userAction.actionIntent.intentSender
                    else -> null
                }
                if (sender != null) {
                    pendingDelete = e
                    deleteLauncher.launch(IntentSenderRequest.Builder(sender).build())
                } else {
                    Toast.makeText(context, "削除できませんでした", Toast.LENGTH_SHORT).show()
                }
            }
        }

        AppScaffold(tab = tab, onTab = { tab = it }, badge = jobs.count { it.isActive }) { padding ->
            when (tab) {
                Tab.DOWNLOAD -> DownloadScreen(
                    input = input, jobs = jobs, padding = padding,
                    actions = DownloadActions(
                        onUrlChange = vm::onUrlChange,
                        onPaste = {
                            val clip = context.getSystemService(ClipboardManager::class.java)?.primaryClip
                            val text = clip?.takeIf { it.itemCount > 0 }?.getItemAt(0)?.coerceToText(context)?.toString()
                            if (text.isNullOrBlank()) Toast.makeText(context, "クリップボードが空です", Toast.LENGTH_SHORT).show()
                            else vm.onSharedText(text)
                        },
                        onFetch = vm::fetchInfo,
                        onQuality = vm::onQualityChange,
                        onDownload = ::startDownload,
                        onCancel = vm::cancel,
                        onDismiss = vm::dismiss,
                        onClearFinished = vm::clearFinished,
                    ),
                )
                Tab.HISTORY -> HistoryScreen(
                    entries = history, missing = missing, padding = padding,
                    actions = HistoryActions(
                        onOpen = { e -> openWith(e, Intent.ACTION_VIEW) },
                        onShare = { e -> openWith(e, Intent.ACTION_SEND) },
                        onDelete = ::delete,
                        onForget = { e -> vm.removeFromHistory(e.id) },
                    ),
                )
                Tab.SETTINGS -> SettingsScreen(settings, BuildConfig.VERSION_NAME, padding, vm::updateYtdlp)
            }
        }
    }

    private fun openWith(e: HistoryEntry, action: String) {
        val uri = Uri.parse(e.uri)
        val intent = Intent(action).apply {
            if (action == Intent.ACTION_SEND) {
                type = e.mimeType
                putExtra(Intent.EXTRA_STREAM, uri)
                putExtra(Intent.EXTRA_TITLE, e.title)
            } else {
                setDataAndType(uri, e.mimeType)
            }
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        runCatching { startActivity(Intent.createChooser(intent, if (action == Intent.ACTION_SEND) "共有" else "開く")) }
            .onFailure { Toast.makeText(this, "開けるアプリがありません", Toast.LENGTH_SHORT).show() }
    }

    companion object {
        const val EXTRA_TAB = "tab"
        const val TAB_HISTORY = "HISTORY"
    }
}
