package com.ishaan.clipq.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.ishaan.clipq.R
import com.ishaan.clipq.data.models.QueueState
import com.ishaan.clipq.data.models.QueueStatus
import com.ishaan.clipq.data.models.TimerConfig
import com.ishaan.clipq.ui.theme.MonoMetricLargeStyle
import java.util.Locale

@Composable
fun PlaybackStatusSection(
    queueState: QueueState,
    parsedEntryCount: Int,
    timerConfig: TimerConfig,
    onStart: () -> Unit,
    onPause: () -> Unit,
    onResume: () -> Unit,
    onSkipNext: () -> Unit,
    onStop: () -> Unit,
    modifier: Modifier = Modifier
) {
    val isRunning = queueState.status == QueueStatus.RUNNING
    val isPaused = queueState.status == QueueStatus.PAUSED
    val isActive = isRunning || isPaused
    val canStart = !isActive && parsedEntryCount > 0 && timerConfig.isValid

    val displayTotal = if (isActive || queueState.status == QueueStatus.COMPLETED || queueState.status == QueueStatus.ERROR) {
        queueState.totalCount
    } else {
        parsedEntryCount
    }
    val displayCopied = if (isActive || queueState.status == QueueStatus.COMPLETED || queueState.status == QueueStatus.ERROR) {
        queueState.copiedCount
    } else {
        0
    }
    val displayRemaining = (displayTotal - displayCopied).coerceAtLeast(0)
    val progressFraction = if (displayTotal > 0) {
        (displayCopied.toFloat() / displayTotal.toFloat()).coerceIn(0f, 1f)
    } else {
        0f
    }

    val statusText = when (queueState.status) {
        QueueStatus.IDLE -> stringResource(R.string.status_idle)
        QueueStatus.RUNNING -> stringResource(R.string.status_running)
        QueueStatus.PAUSED -> stringResource(R.string.status_paused)
        QueueStatus.COMPLETED -> stringResource(R.string.status_completed)
        QueueStatus.ERROR -> stringResource(R.string.status_error)
    }

    val statusContainerColor = when (queueState.status) {
        QueueStatus.RUNNING -> MaterialTheme.colorScheme.primaryContainer
        QueueStatus.PAUSED -> MaterialTheme.colorScheme.secondaryContainer
        QueueStatus.COMPLETED -> MaterialTheme.colorScheme.primaryContainer
        QueueStatus.ERROR -> MaterialTheme.colorScheme.errorContainer
        QueueStatus.IDLE -> MaterialTheme.colorScheme.surfaceContainer
    }
    val statusContentColor = when (queueState.status) {
        QueueStatus.RUNNING -> MaterialTheme.colorScheme.onPrimaryContainer
        QueueStatus.PAUSED -> MaterialTheme.colorScheme.onSecondaryContainer
        QueueStatus.COMPLETED -> MaterialTheme.colorScheme.onPrimaryContainer
        QueueStatus.ERROR -> MaterialTheme.colorScheme.onErrorContainer
        QueueStatus.IDLE -> MaterialTheme.colorScheme.onSurfaceVariant
    }

    val primaryActionLabel = when {
        isRunning -> stringResource(R.string.action_pause)
        isPaused -> stringResource(R.string.action_resume)
        else -> stringResource(R.string.action_start)
    }
    val primaryActionIcon = if (isRunning) Icons.Filled.Pause else Icons.Filled.PlayArrow
    val primaryActionEnabled = isActive || canStart
    val primaryActionClick: () -> Unit = when {
        isRunning -> onPause
        isPaused -> onResume
        else -> onStart
    }
    val primaryActionTag = when {
        isRunning -> "playback_pause_button"
        isPaused -> "playback_resume_button"
        else -> "playback_start_button"
    }

    val countdownText = when (queueState.status) {
        QueueStatus.RUNNING, QueueStatus.PAUSED -> formatCountdown(queueState.remainingMs)
        QueueStatus.IDLE -> if (timerConfig.isValid) {
            timerConfig.formattedInterval()
        } else {
            stringResource(R.string.countdown_done)
        }
        QueueStatus.COMPLETED, QueueStatus.ERROR -> stringResource(R.string.countdown_done)
    }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .testTag("playback_status_section"),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Section header + status pill
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = stringResource(R.string.section_playback),
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onBackground
            )

            Box(
                modifier = Modifier
                    .clip(MaterialTheme.shapes.small)
                    .background(statusContainerColor)
                    .padding(horizontal = 10.dp, vertical = 4.dp)
                    .testTag("queue_status_badge")
            ) {
                Text(
                    text = statusText,
                    style = MaterialTheme.typography.labelMedium,
                    color = statusContentColor
                )
            }
        }

        // Flat status metrics bar
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(MaterialTheme.shapes.medium)
                .background(MaterialTheme.colorScheme.surfaceContainerLow)
                .border(
                    BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    MaterialTheme.shapes.medium
                )
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                MetricColumn(
                    label = stringResource(R.string.progress_label),
                    value = "$displayCopied / $displayTotal",
                    testTag = "queue_progress_text",
                    modifier = Modifier.weight(1f)
                )
                MetricColumn(
                    label = stringResource(R.string.next_copy_label),
                    value = countdownText,
                    testTag = "queue_countdown_text",
                    modifier = Modifier.weight(1f)
                )
                MetricColumn(
                    label = stringResource(R.string.remaining_entries_label),
                    value = "$displayRemaining",
                    testTag = "queue_remaining_text",
                    modifier = Modifier.weight(0.8f)
                )
            }

            LinearProgressIndicator(
                progress = { progressFraction },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(6.dp)
                    .clip(MaterialTheme.shapes.extraSmall)
                    .testTag("queue_progress_bar"),
                color = MaterialTheme.colorScheme.primary,
                trackColor = MaterialTheme.colorScheme.surfaceContainerHigh
            )
        }

        // Primary circular play/pause control + secondary Skip Next and Stop controls
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            OutlinedButton(
                onClick = onStop,
                enabled = isActive,
                shape = MaterialTheme.shapes.small,
                border = BorderStroke(
                    1.dp,
                    if (isActive) {
                        MaterialTheme.colorScheme.outline
                    } else {
                        MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f)
                    }
                ),
                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 12.dp),
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .testTag("playback_stop_button")
            ) {
                Icon(
                    imageVector = Icons.Filled.Stop,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = stringResource(R.string.action_stop),
                    style = MaterialTheme.typography.labelLarge
                )
            }

            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Button(
                    onClick = primaryActionClick,
                    enabled = primaryActionEnabled,
                    shape = CircleShape,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.primary,
                        contentColor = MaterialTheme.colorScheme.onPrimary,
                        disabledContainerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                        disabledContentColor = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f)
                    ),
                    elevation = ButtonDefaults.buttonElevation(
                        defaultElevation = 0.dp,
                        pressedElevation = 0.dp,
                        disabledElevation = 0.dp
                    ),
                    contentPadding = PaddingValues(0.dp),
                    modifier = Modifier
                        .size(64.dp)
                        .testTag(primaryActionTag)
                ) {
                    Icon(
                        imageVector = primaryActionIcon,
                        contentDescription = primaryActionLabel,
                        modifier = Modifier.size(30.dp)
                    )
                }

                Text(
                    text = primaryActionLabel,
                    style = MaterialTheme.typography.labelMedium,
                    color = if (primaryActionEnabled) {
                        MaterialTheme.colorScheme.onBackground
                    } else {
                        MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f)
                    },
                    modifier = Modifier.testTag("playback_primary_label")
                )
            }

            OutlinedButton(
                onClick = onSkipNext,
                enabled = isActive,
                shape = MaterialTheme.shapes.small,
                border = BorderStroke(
                    1.dp,
                    if (isActive) {
                        MaterialTheme.colorScheme.outline
                    } else {
                        MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f)
                    }
                ),
                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 12.dp),
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .testTag("playback_skip_button")
            ) {
                Icon(
                    imageVector = Icons.Filled.SkipNext,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = stringResource(R.string.action_skip_next),
                    style = MaterialTheme.typography.labelLarge
                )
            }
        }

        if (queueState.status == QueueStatus.ERROR) {
            val failedIndex = queueState.failedEntryNumber ?: (queueState.copiedCount + 1)
            Text(
                text = stringResource(R.string.clipboard_write_failed, failedIndex),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onErrorContainer,
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(MaterialTheme.shapes.small)
                    .background(MaterialTheme.colorScheme.errorContainer)
                    .padding(12.dp)
                    .testTag("clipboard_error_banner")
            )
        }

        Text(
            text = stringResource(R.string.clipboard_background_note),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
private fun MetricColumn(
    label: String,
    value: String,
    testTag: String,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier,
        verticalArrangement = Arrangement.spacedBy(2.dp)
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Text(
            text = value,
            style = MonoMetricLargeStyle,
            color = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.testTag(testTag)
        )
    }
}

private fun formatCountdown(remainingMs: Long): String {
    val clamped = remainingMs.coerceAtLeast(0L)
    val seconds = clamped / 1000.0
    return String.format(Locale.US, "%.1fs", seconds)
}
