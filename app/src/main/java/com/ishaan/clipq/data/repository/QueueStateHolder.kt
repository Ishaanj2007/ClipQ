package com.ishaan.clipq.data.repository

import com.ishaan.clipq.data.models.QueueState
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * Process-scoped reactive holder synchronizing runtime queue state between
 * [com.ishaan.clipq.service.ClipboardQueueService] and the Compose UI.
 */
object QueueStateHolder {
    private val _queueState = MutableStateFlow(QueueState())
    val queueState: StateFlow<QueueState> = _queueState.asStateFlow()

    private val _isOverlayVisible = MutableStateFlow(false)
    val isOverlayVisible: StateFlow<Boolean> = _isOverlayVisible.asStateFlow()

    fun updateQueueState(state: QueueState) {
        _queueState.value = state
    }

    fun updateOverlayVisible(visible: Boolean) {
        _isOverlayVisible.value = visible
    }

    fun reset() {
        _queueState.value = QueueState()
        _isOverlayVisible.value = false
    }
}
