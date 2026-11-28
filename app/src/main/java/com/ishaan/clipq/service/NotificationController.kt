package com.ishaan.clipq.service

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import androidx.core.app.NotificationCompat
import com.ishaan.clipq.MainActivity
import com.ishaan.clipq.R
import com.ishaan.clipq.data.models.QueueState
import com.ishaan.clipq.data.models.QueueStatus

/**
 * Manages ClipQ's persistent silent progress notification and queue completion alert.
 * Never places actual username strings into notifications to protect lock-screen privacy.
 */
class NotificationController(private val context: Context) {

    private val notificationManager =
        context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager

    fun ensureChannels() {
        val progressChannel = NotificationChannel(
            CHANNEL_ID_PROGRESS,
            context.getString(R.string.notif_channel_progress_name),
            NotificationManager.IMPORTANCE_LOW
        ).apply {
            description = context.getString(R.string.notif_channel_progress_desc)
            setSound(null, null)
            enableVibration(false)
            setShowBadge(false)
        }

        val completionChannel = NotificationChannel(
            CHANNEL_ID_COMPLETE,
            context.getString(R.string.notif_channel_complete_name),
            NotificationManager.IMPORTANCE_DEFAULT
        ).apply {
            description = context.getString(R.string.notif_channel_complete_desc)
            setShowBadge(true)
        }

        notificationManager.createNotificationChannel(progressChannel)
        notificationManager.createNotificationChannel(completionChannel)
    }

    fun buildOngoingNotification(state: QueueState): Notification {
        ensureChannels()

        val contentText = when (state.status) {
            QueueStatus.PAUSED -> context.getString(
                R.string.notif_paused_text,
                state.copiedCount,
                state.totalCount
            )
            QueueStatus.RUNNING -> {
                val activeNumber = (state.copiedCount + 1).coerceAtMost(state.totalCount.coerceAtLeast(1))
                context.getString(
                    R.string.notif_running_text,
                    activeNumber,
                    state.totalCount
                )
            }
            else -> context.getString(
                R.string.notif_running_text,
                state.copiedCount.coerceAtLeast(1),
                state.totalCount.coerceAtLeast(1)
            )
        }

        val builder = NotificationCompat.Builder(context, CHANNEL_ID_PROGRESS)
            .setSmallIcon(R.drawable.ic_clipq_mark)
            .setContentTitle(context.getString(R.string.app_name))
            .setContentText(contentText)
            .setContentIntent(createLaunchActivityIntent())
            .setOngoing(true)
            .setOnlyAlertOnce(true)
            .setSilent(true)
            .setCategory(NotificationCompat.CATEGORY_PROGRESS)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .setProgress(state.totalCount.coerceAtLeast(1), state.copiedCount, false)

        if (state.status == QueueStatus.PAUSED) {
            builder.addAction(
                R.drawable.ic_notif_play,
                context.getString(R.string.action_resume),
                createServiceActionPendingIntent(
                    action = ClipboardQueueService.ACTION_RESUME,
                    requestCode = REQ_PAUSE_RESUME
                )
            )
        } else {
            builder.addAction(
                R.drawable.ic_notif_pause,
                context.getString(R.string.action_pause),
                createServiceActionPendingIntent(
                    action = ClipboardQueueService.ACTION_PAUSE,
                    requestCode = REQ_PAUSE_RESUME
                )
            )
        }

        builder.addAction(
            R.drawable.ic_notif_skip,
            context.getString(R.string.action_skip_next),
            createServiceActionPendingIntent(
                action = ClipboardQueueService.ACTION_SKIP_NEXT,
                requestCode = REQ_SKIP
            )
        )

        builder.addAction(
            R.drawable.ic_notif_stop,
            context.getString(R.string.action_stop),
            createServiceActionPendingIntent(
                action = ClipboardQueueService.ACTION_STOP,
                requestCode = REQ_STOP
            )
        )

        return builder.build()
    }

    fun updateOngoingNotification(state: QueueState) {
        notificationManager.notify(ONGOING_NOTIFICATION_ID, buildOngoingNotification(state))
    }

    fun cancelOngoingNotification() {
        notificationManager.cancel(ONGOING_NOTIFICATION_ID)
    }

    fun postCompletionNotification(copiedCount: Int, totalCount: Int) {
        ensureChannels()
        val notification = NotificationCompat.Builder(context, CHANNEL_ID_COMPLETE)
            .setSmallIcon(R.drawable.ic_clipq_mark)
            .setContentTitle(context.getString(R.string.app_name))
            .setContentText(
                context.getString(R.string.notif_completed_text, copiedCount, totalCount)
            )
            .setContentIntent(createLaunchActivityIntent())
            .setOngoing(false)
            .setAutoCancel(true)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .build()

        notificationManager.notify(COMPLETION_NOTIFICATION_ID, notification)
    }

    fun postErrorNotification(failedEntryNumber: Int, totalCount: Int) {
        ensureChannels()
        val notification = NotificationCompat.Builder(context, CHANNEL_ID_COMPLETE)
            .setSmallIcon(R.drawable.ic_clipq_mark)
            .setContentTitle(context.getString(R.string.app_name))
            .setContentText(
                context.getString(R.string.notif_error_text, failedEntryNumber, totalCount)
            )
            .setContentIntent(createLaunchActivityIntent())
            .setOngoing(false)
            .setAutoCancel(true)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .build()

        notificationManager.notify(COMPLETION_NOTIFICATION_ID, notification)
    }

    fun cancelCompletionNotification() {
        notificationManager.cancel(COMPLETION_NOTIFICATION_ID)
    }

    private fun createLaunchActivityIntent(): PendingIntent {
        val intent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        return PendingIntent.getActivity(
            context,
            REQ_OPEN_APP,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }

    private fun createServiceActionPendingIntent(action: String, requestCode: Int): PendingIntent {
        val intent = Intent(context, ClipboardQueueService::class.java).apply {
            this.action = action
        }
        return PendingIntent.getService(
            context,
            requestCode,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }

    companion object {
        const val CHANNEL_ID_PROGRESS = "clipq_queue_progress"
        const val CHANNEL_ID_COMPLETE = "clipq_queue_complete"
        const val ONGOING_NOTIFICATION_ID = 1001
        const val COMPLETION_NOTIFICATION_ID = 1002

        private const val REQ_OPEN_APP = 100
        private const val REQ_PAUSE_RESUME = 101
        private const val REQ_SKIP = 102
        private const val REQ_STOP = 103
    }
}
