package com.ishaan.clipq

import android.Manifest
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Color
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.ishaan.clipq.data.preferences.ClipQPreferencesDataStore
import com.ishaan.clipq.data.preferences.clipQDataStore
import com.ishaan.clipq.data.repository.DefaultClipQPreferencesRepository
import com.ishaan.clipq.service.ClipboardQueueService
import com.ishaan.clipq.ui.components.UpdateAvailableDialog
import com.ishaan.clipq.ui.screens.ClipQScreen
import com.ishaan.clipq.ui.screens.ClipQViewModel
import com.ishaan.clipq.ui.theme.ClipQTheme
import com.ishaan.clipq.ui.theme.isDarkThemeForMode
import com.ishaan.clipq.update.GitHubReleaseInfo
import com.ishaan.clipq.update.GitHubUpdateChecker
import com.ishaan.clipq.update.UpdateCheckResult
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.BufferedReader
import java.io.InputStreamReader

class MainActivity : ComponentActivity() {

    private val viewModel: ClipQViewModel by viewModels {
        val dataStore = ClipQPreferencesDataStore(applicationContext.clipQDataStore)
        val repository = DefaultClipQPreferencesRepository(dataStore)
        ClipQViewModel.Factory(repository)
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        setContent {
            val uiState by viewModel.uiState.collectAsStateWithLifecycle()
            val darkTheme = isDarkThemeForMode(uiState.appearanceMode)

            SyncSystemBarsEdgeToEdge(activity = this, darkTheme = darkTheme)

            val snackbarHostState = remember { SnackbarHostState() }
            val scope = rememberCoroutineScope()
            val lifecycleOwner = LocalLifecycleOwner.current

            var isCheckingUpdate by remember { mutableStateOf(false) }
            var availableRelease by remember { mutableStateOf<GitHubReleaseInfo?>(null) }
            var isDownloadingUpdate by remember { mutableStateOf(false) }
            var downloadProgress by remember { mutableFloatStateOf(0f) }
            var downloadError by remember { mutableStateOf<String?>(null) }

            DisposableEffect(lifecycleOwner) {
                val observer = LifecycleEventObserver { _, event ->
                    if (event == Lifecycle.Event.ON_RESUME) {
                        val granted = Settings.canDrawOverlays(this@MainActivity)
                        viewModel.updateOverlayPermissionStatus(granted)
                        if (granted && viewModel.uiState.value.floatingOverlayEnabled &&
                            viewModel.uiState.value.queueState.isActive
                        ) {
                            ClipboardQueueService.sendAction(
                                this@MainActivity,
                                ClipboardQueueService.ACTION_SHOW_OVERLAY
                            )
                        }
                    }
                }
                lifecycleOwner.lifecycle.addObserver(observer)
                onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
            }

            fun launchQueueService() {
                val current = viewModel.uiState.value
                if (current.parsedEntries.isEmpty()) {
                    scope.launch {
                        snackbarHostState.showSnackbar(getString(R.string.msg_empty_queue))
                    }
                    return
                }
                if (!current.timerConfig.isValid) {
                    scope.launch {
                        snackbarHostState.showSnackbar(getString(R.string.timer_invalid_interval))
                    }
                    return
                }
                ClipboardQueueService.startQueue(
                    context = this@MainActivity,
                    entries = current.parsedEntries,
                    intervalMs = current.timerConfig.totalIntervalMs,
                    overlayEnabled = current.floatingOverlayEnabled && Settings.canDrawOverlays(this@MainActivity)
                )
            }

            val notificationPermissionLauncher = rememberLauncherForActivityResult(
                contract = ActivityResultContracts.RequestPermission()
            ) { granted ->
                if (!granted) {
                    scope.launch {
                        snackbarHostState.showSnackbar(getString(R.string.msg_notification_denied))
                    }
                }
                launchQueueService()
            }

            val importTxtLauncher = rememberLauncherForActivityResult(
                contract = ActivityResultContracts.OpenDocument()
            ) { uri: Uri? ->
                if (uri != null) {
                    scope.launch {
                        val content = readTextFromUri(uri)
                        if (content != null) {
                            viewModel.replaceWithImportedText(content)
                            snackbarHostState.showSnackbar(
                                getString(R.string.msg_imported_file, content.length)
                            )
                        } else {
                            snackbarHostState.showSnackbar(getString(R.string.msg_import_failed))
                        }
                    }
                }
            }

            fun openOverlayPermissionSettings() {
                val intent = Intent(
                    Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                    Uri.parse("package:$packageName")
                )
                runCatching { startActivity(intent) }
            }

            ClipQTheme(
                appearanceMode = uiState.appearanceMode,
                dynamicColorEnabled = uiState.dynamicColorEnabled
            ) {
                ClipQScreen(
                    uiState = uiState,
                    snackbarHostState = snackbarHostState,
                    onAppearanceModeChange = viewModel::onAppearanceModeChange,
                    onDynamicColorChange = viewModel::onDynamicColorChange,
                    onFloatingOverlayToggle = { enabled ->
                        viewModel.onFloatingOverlayToggle(enabled)
                        val hasPerm = Settings.canDrawOverlays(this@MainActivity)
                        viewModel.updateOverlayPermissionStatus(hasPerm)
                        val latest = viewModel.uiState.value
                        if (enabled) {
                            if (!hasPerm) {
                                openOverlayPermissionSettings()
                            } else if (latest.queueState.isActive) {
                                ClipboardQueueService.sendAction(
                                    this@MainActivity,
                                    ClipboardQueueService.ACTION_SHOW_OVERLAY
                                )
                            }
                        } else if (latest.queueState.isActive || latest.isOverlayVisible) {
                            ClipboardQueueService.sendAction(
                                this@MainActivity,
                                ClipboardQueueService.ACTION_HIDE_OVERLAY
                            )
                        }
                    },
                    onRequestOverlayPermission = { openOverlayPermissionSettings() },
                    onReopenOverlay = {
                        if (Settings.canDrawOverlays(this@MainActivity)) {
                            ClipboardQueueService.sendAction(
                                this@MainActivity,
                                ClipboardQueueService.ACTION_SHOW_OVERLAY
                            )
                        } else {
                            openOverlayPermissionSettings()
                        }
                    },
                    onEditorValueChange = viewModel::onEditorValueChange,
                    onFormatAsLines = {
                        val count = viewModel.formatAsLines()
                        scope.launch {
                            snackbarHostState.showSnackbar(
                                getString(R.string.msg_formatted_lines, count)
                            )
                        }
                    },
                    onPasteFromClipboard = {
                        val pasted = readClipboardTextExplicitly()
                        if (pasted.isNullOrEmpty()) {
                            scope.launch {
                                snackbarHostState.showSnackbar(
                                    getString(R.string.msg_clipboard_empty)
                                )
                            }
                        } else {
                            viewModel.insertPastedText(pasted)
                            scope.launch {
                                snackbarHostState.showSnackbar(
                                    getString(R.string.msg_pasted_clipboard)
                                )
                            }
                        }
                    },
                    onImportTxt = {
                        importTxtLauncher.launch(arrayOf("text/plain", "text/*"))
                    },
                    onSelectAll = viewModel::selectAllEditorText,
                    onClearEditor = {
                        viewModel.clearEditor()
                        scope.launch {
                            snackbarHostState.showSnackbar(getString(R.string.msg_cleared_editor))
                        }
                    },
                    onFilterConfigChange = viewModel::onFilterConfigChange,
                    onSecondsInputChange = viewModel::onSecondsInputChange,
                    onMillisecondsInputChange = viewModel::onMillisecondsInputChange,
                    onSelectPresetSeconds = viewModel::onSelectPresetSeconds,
                    onStartQueue = {
                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                            ContextCompat.checkSelfPermission(
                                this@MainActivity,
                                Manifest.permission.POST_NOTIFICATIONS
                            ) != PackageManager.PERMISSION_GRANTED
                        ) {
                            notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                        } else {
                            launchQueueService()
                        }
                    },
                    onPauseQueue = {
                        ClipboardQueueService.sendAction(
                            this@MainActivity,
                            ClipboardQueueService.ACTION_PAUSE
                        )
                    },
                    onResumeQueue = {
                        ClipboardQueueService.sendAction(
                            this@MainActivity,
                            ClipboardQueueService.ACTION_RESUME
                        )
                    },
                    onSkipNext = {
                        ClipboardQueueService.sendAction(
                            this@MainActivity,
                            ClipboardQueueService.ACTION_SKIP_NEXT
                        )
                    },
                    onStopQueue = {
                        ClipboardQueueService.sendAction(
                            this@MainActivity,
                            ClipboardQueueService.ACTION_STOP
                        )
                    },
                    currentVersion = BuildConfig.VERSION_NAME,
                    isCheckingUpdate = isCheckingUpdate,
                    onCheckForUpdates = {
                        if (!isCheckingUpdate) {
                            isCheckingUpdate = true
                            scope.launch {
                                when (val result = GitHubUpdateChecker.checkForUpdate(BuildConfig.VERSION_NAME)) {
                                    is UpdateCheckResult.UpdateAvailable -> {
                                        downloadError = null
                                        downloadProgress = 0f
                                        availableRelease = result.release
                                    }
                                    is UpdateCheckResult.UpToDate -> {
                                        snackbarHostState.showSnackbar(
                                            getString(R.string.updates_up_to_date, result.currentVersion)
                                        )
                                    }
                                    is UpdateCheckResult.Error -> {
                                        snackbarHostState.showSnackbar(
                                            getString(R.string.updates_check_failed, result.message)
                                        )
                                    }
                                }
                                isCheckingUpdate = false
                            }
                        }
                    }
                )

                val release = availableRelease
                if (release != null) {
                    UpdateAvailableDialog(
                        release = release,
                        currentVersion = BuildConfig.VERSION_NAME,
                        isDownloading = isDownloadingUpdate,
                        downloadProgress = downloadProgress,
                        downloadError = downloadError,
                        onDownloadAndInstall = {
                            val apkUrl = release.apkDownloadUrl ?: return@UpdateAvailableDialog
                            if (!GitHubUpdateChecker.canRequestPackageInstalls(this@MainActivity)) {
                                downloadError = getString(R.string.updates_install_permission)
                                GitHubUpdateChecker.openInstallUnknownAppsSettings(this@MainActivity)
                                return@UpdateAvailableDialog
                            }
                            isDownloadingUpdate = true
                            downloadError = null
                            downloadProgress = 0f
                            scope.launch {
                                val fileResult = GitHubUpdateChecker.downloadApk(
                                    context = this@MainActivity,
                                    downloadUrl = apkUrl,
                                    fileName = release.apkFileName ?: "ClipQ-${release.versionName}.apk",
                                    onProgress = { progress -> downloadProgress = progress }
                                )
                                isDownloadingUpdate = false
                                fileResult.fold(
                                    onSuccess = { apkFile ->
                                        val launched = GitHubUpdateChecker.launchApkInstaller(
                                            this@MainActivity,
                                            apkFile
                                        )
                                        if (!launched) {
                                            downloadError = getString(R.string.updates_installer_failed)
                                        }
                                    },
                                    onFailure = { error ->
                                        downloadError = error.localizedMessage
                                            ?: getString(R.string.updates_installer_failed)
                                    }
                                )
                            }
                        },
                        onOpenReleasePage = {
                            GitHubUpdateChecker.openInBrowser(this@MainActivity, release.htmlUrl)
                        },
                        onDismiss = {
                            availableRelease = null
                            downloadError = null
                            downloadProgress = 0f
                        }
                    )
                }
            }
        }
    }

    /**
     * Explicit user-initiated paste read only. Never called in background or polling loops.
     */
    private fun readClipboardTextExplicitly(): String? {
        val manager = getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager ?: return null
        val clip = manager.primaryClip ?: return null
        if (clip.itemCount == 0) return null
        return clip.getItemAt(0).coerceToText(this)?.toString()
    }

    private suspend fun readTextFromUri(uri: Uri): String? = withContext(Dispatchers.IO) {
        runCatching {
            contentResolver.openInputStream(uri)?.use { stream ->
                BufferedReader(InputStreamReader(stream, Charsets.UTF_8)).use { reader ->
                    reader.readText()
                }
            }
        }.getOrNull()
    }
}

@Composable
private fun SyncSystemBarsEdgeToEdge(
    activity: ComponentActivity,
    darkTheme: Boolean
) {
    DisposableEffect(activity, darkTheme) {
        val style = if (darkTheme) {
            SystemBarStyle.dark(Color.TRANSPARENT)
        } else {
            SystemBarStyle.light(Color.TRANSPARENT, Color.TRANSPARENT)
        }
        activity.enableEdgeToEdge(
            statusBarStyle = style,
            navigationBarStyle = style
        )
        onDispose {}
    }
}
