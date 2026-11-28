package com.ishaan.clipq.data.models

enum class AppearanceMode {
    SYSTEM,
    LIGHT,
    DARK
}

data class SeparatorConfig(
    val spaces: Boolean = true,
    val tabs: Boolean = true,
    val commas: Boolean = true,
    val semicolons: Boolean = true,
    val pipes: Boolean = true
)

data class CleanupFilterConfig(
    val splitSameLine: Boolean = true,
    val separators: SeparatorConfig = SeparatorConfig(),
    val removeListNumbering: Boolean = true,
    val removeLeadingAt: Boolean = false,
    val removeDuplicates: Boolean = false,
    val removeBlankEntries: Boolean = true,
    val cleanInstagramUrls: Boolean = false,
    val trimWhitespace: Boolean = true
)

data class TimerConfig(
    val seconds: Int = 3,
    val milliseconds: Int = 0
) {
    val sanitizedSeconds: Int
        get() = seconds.coerceIn(0, MAX_SECONDS)

    val sanitizedMilliseconds: Int
        get() = milliseconds.coerceIn(0, MAX_MILLISECONDS)

    val totalIntervalMs: Long
        get() = sanitizedSeconds.toLong() * 1_000L + sanitizedMilliseconds.toLong()

    val isValid: Boolean
        get() = totalIntervalMs in MIN_INTERVAL_MS..MAX_INTERVAL_MS

    fun formattedInterval(): String {
        val total = totalIntervalMs
        val sec = total / 1_000L
        val ms = total % 1_000L
        return when {
            ms == 0L -> "${sec}s"
            ms % 100L == 0L -> "${sec}.${ms / 100L}s"
            ms % 10L == 0L -> "${sec}.${(ms / 10L).toString().padStart(2, '0')}s"
            else -> "${sec}.${ms.toString().padStart(3, '0')}s"
        }
    }

    companion object {
        const val MIN_INTERVAL_MS = 100L
        const val MAX_SECONDS = 3600
        const val MAX_MILLISECONDS = 999
        const val MAX_INTERVAL_MS = MAX_SECONDS.toLong() * 1_000L + MAX_MILLISECONDS.toLong()
    }
}

enum class QueueStatus {
    IDLE,
    RUNNING,
    PAUSED,
    COMPLETED,
    ERROR
}

data class QueueState(
    val status: QueueStatus = QueueStatus.IDLE,
    val entries: List<String> = emptyList(),
    val copiedCount: Int = 0,
    val intervalMs: Long = 3_000L,
    val remainingMs: Long = 0L,
    val lastErrorMessage: String? = null,
    val failedEntryNumber: Int? = null
) {
    val totalCount: Int
        get() = entries.size

    val remainingEntries: Int
        get() = (totalCount - copiedCount).coerceAtLeast(0)

    val isActive: Boolean
        get() = status == QueueStatus.RUNNING || status == QueueStatus.PAUSED
}

data class ClipQPreferences(
    val appearanceMode: AppearanceMode = AppearanceMode.SYSTEM,
    val dynamicColorEnabled: Boolean = false,
    val floatingOverlayEnabled: Boolean = false,
    val rawDraftText: String = "",
    val filterConfig: CleanupFilterConfig = CleanupFilterConfig(),
    val timerConfig: TimerConfig = TimerConfig()
)
