package com.ishaan.clipq.service

import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.os.Build
import android.os.IBinder
import androidx.core.app.ServiceCompat
import androidx.core.content.ContextCompat
import com.ishaan.clipq.data.models.QueueStatus
import com.ishaan.clipq.data.repository.QueueStateHolder
import com.ishaan.clipq.domain.queue.QueueTimerEngine
import com.ishaan.clipq.domain.timer.AndroidClipboardWriter
import com.ishaan.clipq.domain.timer.AndroidMonotonicClock
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch

/**
 * Foreground service hosting [QueueTimerEngine], [NotificationController], and [OverlayController].
 * Declared with android:foregroundServiceType="specialUse".
 */
class ClipboardQueueService : Service() {

    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)

    private lateinit var notificationController: NotificationController
    private lateinit var overlayController: OverlayController
    private lateinit var timerEngine: QueueTimerEngine

    private var isInForeground = false
    private var overlayPreferenceEnabled = false
    private var lastNotifiedStatus: QueueStatus? = null
    private var lastNotifiedCopiedCount: Int = -1

    override fun onCreate() {
        super.onCreate()
        notificationController = NotificationController(this)
        notificationController.ensureChannels()

        overlayController = OverlayController(
            context = this,
            onTogglePlayPause = { timerEngine.togglePlayPause() },
            onHiddenByUser = { QueueStateHolder.updateOverlayVisible(false) }
        )

        timerEngine = QueueTimerEngine(
            scope = serviceScope,
            clock = AndroidMonotonicClock,
            clipboardWriter = AndroidClipboardWriter(this)
        )

        observeEngineState()
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            ACTION_START -> {
                val entries = intent.getStringArrayListExtra(EXTRA_ENTRIES).orEmpty()
                val intervalMs = intent.getLongExtra(EXTRA_INTERVAL_MS, 3_000L)
                overlayPreferenceEnabled = intent.getBooleanExtra(EXTRA_OVERLAY_ENABLED, false)

                notificationController.cancelCompletionNotification()
                val started = timerEngine.start(entries, intervalMs)
                if (started) {
                    enterForegroundIfNeeded()
                    syncOverlayVisibility(timerEngine.state.value.status)
                } else {
                    stopSelfSafely()
                }
            }
            ACTION_PAUSE -> {
                timerEngine.pause()
            }
            ACTION_RESUME -> {
                timerEngine.resume()
            }
            ACTION_TOGGLE_PLAY_PAUSE -> {
                timerEngine.togglePlayPause()
            }
            ACTION_SKIP_NEXT -> {
                timerEngine.skipNext()
            }
            ACTION_STOP -> {
                timerEngine.stop()
                stopSelfSafely()
            }
            ACTION_SHOW_OVERLAY -> {
                overlayPreferenceEnabled = true
                syncOverlayVisibility(timerEngine.state.value.status)
            }
            ACTION_HIDE_OVERLAY -> {
                overlayPreferenceEnabled = false
                overlayController.hide()
                QueueStateHolder.updateOverlayVisible(false)
            }
        }
        return START_NOT_STICKY
    }

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onDestroy() {
        val status = timerEngine.state.value.status
        if (status == QueueStatus.RUNNING || status == QueueStatus.PAUSED) {
            timerEngine.stop()
            QueueStateHolder.updateQueueState(timerEngine.state.value)
        }
        overlayController.hide()
        QueueStateHolder.updateOverlayVisible(false)
        serviceScope.cancel()
        super.onDestroy()
    }

    private fun observeEngineState() {
        serviceScope.launch {
            timerEngine.state.collect { state ->
                QueueStateHolder.updateQueueState(state)
                overlayController.updateStatus(state.status)

                when (state.status) {
                    QueueStatus.RUNNING, QueueStatus.PAUSED -> {
                        val shouldRefreshNotification =
                            state.status != lastNotifiedStatus ||
                                state.copiedCount != lastNotifiedCopiedCount
                        if (shouldRefreshNotification) {
                            lastNotifiedStatus = state.status
                            lastNotifiedCopiedCount = state.copiedCount
                            if (isInForeground) {
                                notificationController.updateOngoingNotification(state)
                            } else {
                                enterForegroundIfNeeded()
                            }
                        }
                    }
                    QueueStatus.COMPLETED -> {
                        lastNotifiedStatus = QueueStatus.COMPLETED
                        lastNotifiedCopiedCount = state.copiedCount
                        exitForeground()
                        notificationController.cancelOngoingNotification()
                        notificationController.postCompletionNotification(
                            copiedCount = state.copiedCount,
                            totalCount = state.totalCount
                        )
                        overlayController.hide()
                        QueueStateHolder.updateOverlayVisible(false)
                        stopSelf()
                    }
                    QueueStatus.ERROR -> {
                        lastNotifiedStatus = QueueStatus.ERROR
                        exitForeground()
                        notificationController.cancelOngoingNotification()
                        notificationController.postErrorNotification(
                            failedEntryNumber = state.failedEntryNumber ?: (state.copiedCount + 1),
                            totalCount = state.totalCount
                        )
                        overlayController.hide()
                        QueueStateHolder.updateOverlayVisible(false)
                        stopSelf()
                    }
                    QueueStatus.IDLE -> {
                        lastNotifiedStatus = QueueStatus.IDLE
                        lastNotifiedCopiedCount = -1
                    }
                }
            }
        }
    }

    private fun enterForegroundIfNeeded() {
        val state = timerEngine.state.value
        val notification = notificationController.buildOngoingNotification(state)
        val fgsType = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE
        } else {
            0
        }
        ServiceCompat.startForeground(
            this,
            NotificationController.ONGOING_NOTIFICATION_ID,
            notification,
            fgsType
        )
        isInForeground = true
        lastNotifiedStatus = state.status
        lastNotifiedCopiedCount = state.copiedCount
    }

    private fun exitForeground() {
        if (isInForeground) {
            ServiceCompat.stopForeground(this, ServiceCompat.STOP_FOREGROUND_REMOVE)
            isInForeground = false
        }
    }

    private fun syncOverlayVisibility(status: QueueStatus) {
        if (overlayPreferenceEnabled && overlayController.canDrawOverlays() &&
            (status == QueueStatus.RUNNING || status == QueueStatus.PAUSED)
        ) {
            overlayController.show(status)
            QueueStateHolder.updateOverlayVisible(overlayController.isShowing)
        } else {
            overlayController.hide()
            QueueStateHolder.updateOverlayVisible(false)
        }
    }

    private fun stopSelfSafely() {
        exitForeground()
        notificationController.cancelOngoingNotification()
        overlayController.hide()
        QueueStateHolder.updateOverlayVisible(false)
        stopSelf()
    }

    companion object {
        const val ACTION_START = "com.ishaan.clipq.action.START"
        const val ACTION_PAUSE = "com.ishaan.clipq.action.PAUSE"
        const val ACTION_RESUME = "com.ishaan.clipq.action.RESUME"
        const val ACTION_TOGGLE_PLAY_PAUSE = "com.ishaan.clipq.action.TOGGLE_PLAY_PAUSE"
        const val ACTION_SKIP_NEXT = "com.ishaan.clipq.action.SKIP_NEXT"
        const val ACTION_STOP = "com.ishaan.clipq.action.STOP"
        const val ACTION_SHOW_OVERLAY = "com.ishaan.clipq.action.SHOW_OVERLAY"
        const val ACTION_HIDE_OVERLAY = "com.ishaan.clipq.action.HIDE_OVERLAY"

        const val EXTRA_ENTRIES = "extra_entries"
        const val EXTRA_INTERVAL_MS = "extra_interval_ms"
        const val EXTRA_OVERLAY_ENABLED = "extra_overlay_enabled"

        fun startQueue(
            context: Context,
            entries: List<String>,
            intervalMs: Long,
            overlayEnabled: Boolean
        ) {
            val intent = Intent(context, ClipboardQueueService::class.java).apply {
                action = ACTION_START
                putStringArrayListExtra(EXTRA_ENTRIES, ArrayList(entries))
                putExtra(EXTRA_INTERVAL_MS, intervalMs)
                putExtra(EXTRA_OVERLAY_ENABLED, overlayEnabled)
            }
            ContextCompat.startForegroundService(context, intent)
        }

        fun sendAction(context: Context, action: String) {
            val intent = Intent(context, ClipboardQueueService::class.java).apply {
                this.action = action
            }
            runCatching { context.startService(intent) }
        }
    }
}
