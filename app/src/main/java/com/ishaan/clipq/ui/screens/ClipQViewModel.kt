package com.ishaan.clipq.ui.screens

import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.input.TextFieldValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.ishaan.clipq.data.models.AppearanceMode
import com.ishaan.clipq.data.models.CleanupFilterConfig
import com.ishaan.clipq.data.models.ClipQPreferences
import com.ishaan.clipq.data.models.QueueState
import com.ishaan.clipq.data.models.TimerConfig
import com.ishaan.clipq.data.repository.ClipQPreferencesRepository
import com.ishaan.clipq.data.repository.QueueStateHolder
import com.ishaan.clipq.domain.parser.QueueParser
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class ClipQUiState(
    val appearanceMode: AppearanceMode = AppearanceMode.SYSTEM,
    val dynamicColorEnabled: Boolean = false,
    val floatingOverlayEnabled: Boolean = false,
    val hasOverlayPermission: Boolean = false,
    val isOverlayVisible: Boolean = false,
    val editorValue: TextFieldValue = TextFieldValue(""),
    val filterConfig: CleanupFilterConfig = CleanupFilterConfig(),
    val parsedEntries: List<String> = emptyList(),
    val secondsInput: String = "3",
    val millisecondsInput: String = "0",
    val timerConfig: TimerConfig = TimerConfig(seconds = 3, milliseconds = 0),
    val queueState: QueueState = QueueState()
)

class ClipQViewModel(
    private val preferencesRepository: ClipQPreferencesRepository,
    private val queueStateFlow: StateFlow<QueueState> = QueueStateHolder.queueState,
    private val overlayVisibleFlow: StateFlow<Boolean> = QueueStateHolder.isOverlayVisible
) : ViewModel() {

    private val editorValueFlow = MutableStateFlow(TextFieldValue(""))
    private val secondsInputFlow = MutableStateFlow("3")
    private val millisecondsInputFlow = MutableStateFlow("0")
    private val overlayPermissionFlow = MutableStateFlow(false)
    private var hasUserEditedTimer = false
    private var draftPersistJob: Job? = null

    private val parsedEntriesFlow = combine(
        editorValueFlow.map { it.text }.distinctUntilChanged(),
        preferencesRepository.preferences.map { it.filterConfig }.distinctUntilChanged()
    ) { rawText, filterConfig ->
        QueueParser.parse(rawText, filterConfig)
    }.distinctUntilChanged()

    private data class LocalInputs(
        val editorValue: TextFieldValue,
        val secondsInput: String,
        val millisecondsInput: String,
        val hasOverlayPermission: Boolean,
        val parsedEntries: List<String>
    )

    private val localInputsFlow = combine(
        editorValueFlow,
        secondsInputFlow,
        millisecondsInputFlow,
        overlayPermissionFlow,
        parsedEntriesFlow
    ) { editor, seconds, millis, hasPermission, parsedEntries ->
        LocalInputs(editor, seconds, millis, hasPermission, parsedEntries)
    }

    val uiState: StateFlow<ClipQUiState> = combine(
        preferencesRepository.preferences,
        localInputsFlow,
        queueStateFlow,
        overlayVisibleFlow
    ) { prefs: ClipQPreferences, local: LocalInputs, queueState: QueueState, overlayVisible: Boolean ->
        val parsedSeconds = local.secondsInput.toIntOrNull() ?: 0
        val parsedMillis = local.millisecondsInput.toIntOrNull() ?: 0
        val timerConfig = TimerConfig(
            seconds = parsedSeconds.coerceIn(0, TimerConfig.MAX_SECONDS),
            milliseconds = parsedMillis.coerceIn(0, TimerConfig.MAX_MILLISECONDS)
        )
        ClipQUiState(
            appearanceMode = prefs.appearanceMode,
            dynamicColorEnabled = prefs.dynamicColorEnabled,
            floatingOverlayEnabled = prefs.floatingOverlayEnabled,
            hasOverlayPermission = local.hasOverlayPermission,
            isOverlayVisible = overlayVisible,
            editorValue = local.editorValue,
            filterConfig = prefs.filterConfig,
            parsedEntries = local.parsedEntries,
            secondsInput = local.secondsInput,
            millisecondsInput = local.millisecondsInput,
            timerConfig = timerConfig,
            queueState = queueState
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000L),
        initialValue = ClipQUiState()
    )

    init {
        viewModelScope.launch {
            val saved = preferencesRepository.preferences.first()
            if (editorValueFlow.value.text.isEmpty() && saved.rawDraftText.isNotEmpty()) {
                editorValueFlow.value = TextFieldValue(
                    text = saved.rawDraftText,
                    selection = TextRange(saved.rawDraftText.length)
                )
            }
            if (!hasUserEditedTimer) {
                secondsInputFlow.value = saved.timerConfig.sanitizedSeconds.toString()
                millisecondsInputFlow.value = saved.timerConfig.sanitizedMilliseconds.toString()
            }
        }
    }

    fun onEditorValueChange(newValue: TextFieldValue) {
        val textChanged = newValue.text != editorValueFlow.value.text
        editorValueFlow.value = newValue
        if (textChanged) {
            scheduleDraftPersist(newValue.text)
        }
    }

    private fun scheduleDraftPersist(text: String) {
        draftPersistJob?.cancel()
        draftPersistJob = viewModelScope.launch {
            delay(180L)
            preferencesRepository.updateRawDraftText(text)
        }
    }

    private fun persistDraftImmediately(text: String) {
        draftPersistJob?.cancel()
        draftPersistJob = viewModelScope.launch {
            preferencesRepository.updateRawDraftText(text)
        }
    }

    fun formatAsLines(): Int {
        val current = uiState.value
        val formatted = QueueParser.formatAsLines(current.editorValue.text, current.filterConfig)
        val count = QueueParser.parse(current.editorValue.text, current.filterConfig).size
        editorValueFlow.value = TextFieldValue(
            text = formatted,
            selection = TextRange(formatted.length)
        )
        persistDraftImmediately(formatted)
        return count
    }

    fun clearEditor() {
        editorValueFlow.value = TextFieldValue("")
        persistDraftImmediately("")
    }

    fun selectAllEditorText() {
        val current = editorValueFlow.value
        editorValueFlow.value = current.copy(
            selection = TextRange(0, current.text.length)
        )
    }

    fun insertPastedText(pastedText: String) {
        val current = editorValueFlow.value
        val start = current.selection.min.coerceIn(0, current.text.length)
        val end = current.selection.max.coerceIn(0, current.text.length)
        val updated = buildString {
            append(current.text.substring(0, start))
            append(pastedText)
            append(current.text.substring(end))
        }
        val cursor = start + pastedText.length
        editorValueFlow.value = TextFieldValue(
            text = updated,
            selection = TextRange(cursor)
        )
        persistDraftImmediately(updated)
    }

    fun replaceWithImportedText(importedText: String) {
        editorValueFlow.value = TextFieldValue(
            text = importedText,
            selection = TextRange(importedText.length)
        )
        persistDraftImmediately(importedText)
    }

    fun onAppearanceModeChange(mode: AppearanceMode) {
        viewModelScope.launch {
            preferencesRepository.updateAppearanceMode(mode)
        }
    }

    fun onDynamicColorChange(enabled: Boolean) {
        viewModelScope.launch {
            preferencesRepository.updateDynamicColorEnabled(enabled)
        }
    }

    fun onFloatingOverlayToggle(enabled: Boolean) {
        viewModelScope.launch {
            preferencesRepository.updateFloatingOverlayEnabled(enabled)
        }
    }

    fun updateOverlayPermissionStatus(granted: Boolean) {
        overlayPermissionFlow.value = granted
    }

    fun onFilterConfigChange(config: CleanupFilterConfig) {
        viewModelScope.launch {
            preferencesRepository.updateFilterConfig(config)
        }
    }

    fun onSecondsInputChange(raw: String) {
        hasUserEditedTimer = true
        val digitsOnly = raw.filter { it.isDigit() }.take(4)
        val clamped = digitsOnly.toIntOrNull()?.coerceAtMost(TimerConfig.MAX_SECONDS)
        val display = if (digitsOnly.isEmpty()) "" else clamped.toString()
        secondsInputFlow.value = display
        persistCurrentTimer(
            seconds = clamped ?: 0,
            milliseconds = millisecondsInputFlow.value.toIntOrNull() ?: 0
        )
    }

    fun onMillisecondsInputChange(raw: String) {
        hasUserEditedTimer = true
        val digitsOnly = raw.filter { it.isDigit() }.take(3)
        val clamped = digitsOnly.toIntOrNull()?.coerceAtMost(TimerConfig.MAX_MILLISECONDS)
        val display = if (digitsOnly.isEmpty()) "" else clamped.toString()
        millisecondsInputFlow.value = display
        persistCurrentTimer(
            seconds = secondsInputFlow.value.toIntOrNull() ?: 0,
            milliseconds = clamped ?: 0
        )
    }

    fun onSelectPresetSeconds(presetSeconds: Int) {
        hasUserEditedTimer = true
        val clamped = presetSeconds.coerceIn(1, TimerConfig.MAX_SECONDS)
        secondsInputFlow.value = clamped.toString()
        millisecondsInputFlow.value = "0"
        persistCurrentTimer(seconds = clamped, milliseconds = 0)
    }

    private fun persistCurrentTimer(seconds: Int, milliseconds: Int) {
        val config = TimerConfig(seconds = seconds, milliseconds = milliseconds)
        viewModelScope.launch {
            preferencesRepository.updateTimerConfig(config)
        }
    }

    class Factory(
        private val preferencesRepository: ClipQPreferencesRepository
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return ClipQViewModel(preferencesRepository = preferencesRepository) as T
        }
    }
}
