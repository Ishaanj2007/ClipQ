package com.ishaan.clipq.service

import android.app.Notification
import android.app.NotificationManager
import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.ishaan.clipq.data.models.QueueState
import com.ishaan.clipq.data.models.QueueStatus
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class NotificationControllerRobolectricTest {

    @Test
    fun `creates silent progress channel and alert completion channel`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val controller = NotificationController(context)
        controller.ensureChannels()

        val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        val progressChannel = manager.getNotificationChannel(NotificationController.CHANNEL_ID_PROGRESS)
        val completeChannel = manager.getNotificationChannel(NotificationController.CHANNEL_ID_COMPLETE)

        assertNotNull(progressChannel)
        assertEquals(NotificationManager.IMPORTANCE_LOW, progressChannel.importance)
        assertNotNull(completeChannel)
        assertEquals(NotificationManager.IMPORTANCE_DEFAULT, completeChannel.importance)
    }

    @Test
    fun `running notification hides sensitive usernames and exposes Pause Skip Stop actions`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val controller = NotificationController(context)

        val secretUsername = "private_secret_handle_999"
        val state = QueueState(
            status = QueueStatus.RUNNING,
            entries = listOf(secretUsername, "second_handle", "third_handle"),
            copiedCount = 1,
            intervalMs = 3_000L,
            remainingMs = 2_000L
        )

        val notification = controller.buildOngoingNotification(state)
        val title = notification.extras.getString(Notification.EXTRA_TITLE)
        val text = notification.extras.getString(Notification.EXTRA_TEXT)

        assertEquals("ClipQ", title)
        assertEquals("Copying username 2 of 3", text)
        assertFalse("Username must never appear in notification text", text.orEmpty().contains(secretUsername))
        assertTrue((notification.flags and Notification.FLAG_ONGOING_EVENT) != 0)

        val actionTitles = notification.actions.map { it.title.toString() }
        assertEquals(listOf("Pause", "Skip next", "Stop"), actionTitles)
    }

    @Test
    fun `paused notification switches first action from Pause to Resume`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val controller = NotificationController(context)

        val state = QueueState(
            status = QueueStatus.PAUSED,
            entries = listOf("user1", "user2"),
            copiedCount = 1,
            intervalMs = 3_000L,
            remainingMs = 1_500L
        )

        val notification = controller.buildOngoingNotification(state)
        val actionTitles = notification.actions.map { it.title.toString() }
        assertEquals(listOf("Resume", "Skip next", "Stop"), actionTitles)
    }

    @Test
    fun `completion notification posts to notification manager`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val controller = NotificationController(context)
        val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager

        controller.postCompletionNotification(copiedCount = 5, totalCount = 5)
        val shadowManager = shadowOf(manager)
        val posted = shadowManager.getNotification(NotificationController.COMPLETION_NOTIFICATION_ID)

        assertNotNull(posted)
        assertEquals(
            "Completed • Copied 5 of 5 entries",
            posted.extras.getString(Notification.EXTRA_TEXT)
        )
    }
}
