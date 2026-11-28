package com.ishaan.clipq.domain.queue

import com.ishaan.clipq.data.models.QueueState
import com.ishaan.clipq.data.models.QueueStatus
import com.ishaan.clipq.data.models.TimerConfig
import com.ishaan.clipq.domain.timer.ClipboardWriteResult
import com.ishaan.clipq.domain.timer.ClipboardWriter
import com.ishaan.clipq.domain.timer.MonotonicClock
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

/**
 * Monotonic coroutine-driven clipboard queue scheduler.
 *
 * Guarantees:
 * - Delayed-first-copy: [start] NEVER copies the first entry immediately; it always waits one
 *   full configured interval before performing the first clipboard update.
 * - Pause preserves exact remaining milliseconds using [MonotonicClock].
 * - Resume continues from the preserved remaining time without restarting the interval or
 *   duplicating any entry.
 * - Skip Next copies the next entry immediately as an explicit user action and schedules a fresh
 *   full interval for the subsequent entry.
 * - Single-job exclusivity: any prior scheduled job is cancelled before starting a new one.
 */
class QueueTimerEngine(
    private val scope: CoroutineScope,
    private val clock: MonotonicClock,
    private val clipboardWriter: ClipboardWriter,
    private val uiTickMs: Long = 100L
) {
    private val lock = Any()

    private val _state = MutableStateFlow(QueueState())
    val state: StateFlow<QueueState> = _state.asStateFlow()

    private var schedulerJob: Job? = null
    private var sessionGeneration: Long = 0L
    private var nextCopyDeadlineMs: Long = 0L

    fun start(entries: List<String>, intervalMs: Long): Boolean {
        if (entries.isEmpty()) return false
        if (intervalMs !in TimerConfig.MIN_INTERVAL_MS..TimerConfig.MAX_INTERVAL_MS) return false

        val snapshotEntries = entries.toList()
        val generation: Long
        synchronized(lock) {
            cancelActiveJobLocked()
            sessionGeneration += 1L
            generation = sessionGeneration
            nextCopyDeadlineMs = clock.elapsedRealtimeMs() + intervalMs
            _state.value = QueueState(
                status = QueueStatus.RUNNING,
                entries = snapshotEntries,
                copiedCount = 0,
                intervalMs = intervalMs,
                remainingMs = intervalMs,
                lastErrorMessage = null,
                failedEntryNumber = null
            )
            schedulerJob = launchSchedulerLoopLocked(generation)
        }
        return true
    }

    fun pause() {
        synchronized(lock) {
            val current = _state.value
            if (current.status != QueueStatus.RUNNING) return

            val remaining = (nextCopyDeadlineMs - clock.elapsedRealtimeMs())
                .coerceIn(0L, current.intervalMs)

            cancelActiveJobLocked()
            sessionGeneration += 1L
            _state.value = current.copy(
                status = QueueStatus.PAUSED,
                remainingMs = remaining
            )
        }
    }

    fun resume() {
        synchronized(lock) {
            val current = _state.value
            if (current.status != QueueStatus.PAUSED) return
            if (current.copiedCount >= current.entries.size) {
                completeQueueLocked(current)
                return
            }

            cancelActiveJobLocked()
            sessionGeneration += 1L
            val generation = sessionGeneration
            val remaining = current.remainingMs.coerceAtLeast(0L)
            nextCopyDeadlineMs = clock.elapsedRealtimeMs() + remaining
            _state.value = current.copy(
                status = QueueStatus.RUNNING,
                remainingMs = remaining
            )
            schedulerJob = launchSchedulerLoopLocked(generation)
        }
    }

    fun togglePlayPause() {
        when (_state.value.status) {
            QueueStatus.RUNNING -> pause()
            QueueStatus.PAUSED -> resume()
            else -> Unit
        }
    }

    fun skipNext() {
        val wasRunning: Boolean
        val nextIndex: Int
        val entryToCopy: String
        val intervalMs: Long
        val totalSize: Int

        synchronized(lock) {
            val current = _state.value
            if (current.status != QueueStatus.RUNNING && current.status != QueueStatus.PAUSED) {
                return
            }
            if (current.copiedCount >= current.entries.size) {
                completeQueueLocked(current)
                return
            }

            wasRunning = current.status == QueueStatus.RUNNING
            nextIndex = current.copiedCount
            entryToCopy = current.entries[nextIndex]
            intervalMs = current.intervalMs
            totalSize = current.entries.size

            cancelActiveJobLocked()
            sessionGeneration += 1L
        }

        val result = clipboardWriter.copy(entryToCopy)

        synchronized(lock) {
            val current = _state.value
            when (result) {
                is ClipboardWriteResult.Success -> {
                    val newCopied = nextIndex + 1
                    if (newCopied >= totalSize) {
                        completeQueueLocked(current.copy(copiedCount = newCopied))
                    } else if (wasRunning) {
                        val generation = ++sessionGeneration
                        nextCopyDeadlineMs = clock.elapsedRealtimeMs() + intervalMs
                        _state.value = current.copy(
                            status = QueueStatus.RUNNING,
                            copiedCount = newCopied,
                            remainingMs = intervalMs,
                            lastErrorMessage = null,
                            failedEntryNumber = null
                        )
                        schedulerJob = launchSchedulerLoopLocked(generation)
                    } else {
                        _state.value = current.copy(
                            status = QueueStatus.PAUSED,
                            copiedCount = newCopied,
                            remainingMs = intervalMs,
                            lastErrorMessage = null,
                            failedEntryNumber = null
                        )
                    }
                }
                is ClipboardWriteResult.Failure -> {
                    _state.value = current.copy(
                        status = QueueStatus.ERROR,
                        remainingMs = 0L,
                        lastErrorMessage = result.reason,
                        failedEntryNumber = nextIndex + 1
                    )
                }
            }
        }
    }

    fun stop() {
        synchronized(lock) {
            cancelActiveJobLocked()
            sessionGeneration += 1L
            nextCopyDeadlineMs = 0L
            val interval = _state.value.intervalMs
            _state.value = QueueState(
                status = QueueStatus.IDLE,
                entries = emptyList(),
                copiedCount = 0,
                intervalMs = interval,
                remainingMs = 0L,
                lastErrorMessage = null,
                failedEntryNumber = null
            )
        }
    }

    private fun launchSchedulerLoopLocked(generation: Long): Job {
        return scope.launch {
            while (true) {
                val sleepDuration: Long
                val shouldCopyNow: Boolean

                synchronized(lock) {
                    val current = _state.value
                    if (generation != sessionGeneration || current.status != QueueStatus.RUNNING) {
                        return@launch
                    }
                    val now = clock.elapsedRealtimeMs()
                    val remaining = (nextCopyDeadlineMs - now).coerceAtLeast(0L)
                    if (remaining == 0L) {
                        shouldCopyNow = true
                        sleepDuration = 0L
                    } else {
                        shouldCopyNow = false
                        sleepDuration = minOf(remaining, uiTickMs)
                        if (current.remainingMs != remaining) {
                            _state.value = current.copy(remainingMs = remaining)
                        }
                    }
                }

                if (shouldCopyNow) {
                    val keepRunning = executeScheduledCopy(generation)
                    if (!keepRunning) return@launch
                } else {
                    delay(sleepDuration)
                }
            }
        }
    }

    private fun executeScheduledCopy(generation: Long): Boolean {
        val nextIndex: Int
        val entry: String
        val intervalMs: Long
        val totalSize: Int

        synchronized(lock) {
            val current = _state.value
            if (generation != sessionGeneration || current.status != QueueStatus.RUNNING) {
                return false
            }
            if (current.copiedCount >= current.entries.size) {
                completeQueueLocked(current)
                return false
            }
            nextIndex = current.copiedCount
            entry = current.entries[nextIndex]
            intervalMs = current.intervalMs
            totalSize = current.entries.size
        }

        val result = clipboardWriter.copy(entry)

        synchronized(lock) {
            val current = _state.value
            if (generation != sessionGeneration || current.status != QueueStatus.RUNNING) {
                return false
            }
            return when (result) {
                is ClipboardWriteResult.Success -> {
                    val newCopied = nextIndex + 1
                    if (newCopied >= totalSize) {
                        completeQueueLocked(current.copy(copiedCount = newCopied))
                        false
                    } else {
                        nextCopyDeadlineMs = clock.elapsedRealtimeMs() + intervalMs
                        _state.value = current.copy(
                            copiedCount = newCopied,
                            remainingMs = intervalMs,
                            lastErrorMessage = null,
                            failedEntryNumber = null
                        )
                        true
                    }
                }
                is ClipboardWriteResult.Failure -> {
                    schedulerJob = null
                    _state.value = current.copy(
                        status = QueueStatus.ERROR,
                        remainingMs = 0L,
                        lastErrorMessage = result.reason,
                        failedEntryNumber = nextIndex + 1
                    )
                    false
                }
            }
        }
    }

    private fun completeQueueLocked(current: QueueState) {
        cancelActiveJobLocked()
        sessionGeneration += 1L
        nextCopyDeadlineMs = 0L
        _state.value = current.copy(
            status = QueueStatus.COMPLETED,
            remainingMs = 0L,
            lastErrorMessage = null,
            failedEntryNumber = null
        )
    }

    private fun cancelActiveJobLocked() {
        schedulerJob?.cancel()
        schedulerJob = null
    }
}
