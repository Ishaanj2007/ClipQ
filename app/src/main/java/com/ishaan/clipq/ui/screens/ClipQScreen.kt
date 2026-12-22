package com.ishaan.clipq.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.unit.dp
import com.ishaan.clipq.data.models.AppearanceMode
import com.ishaan.clipq.data.models.CleanupFilterConfig
import com.ishaan.clipq.ui.components.CleanupFiltersSection
import com.ishaan.clipq.ui.components.ClipQHeader
import com.ishaan.clipq.ui.components.PlaybackStatusSection
import com.ishaan.clipq.ui.components.QueueEditorSection
import com.ishaan.clipq.ui.components.QueuePreviewSection
import com.ishaan.clipq.ui.components.TimerConfigSection
import com.ishaan.clipq.ui.settings.AppearanceSettingsSection

@Composable
fun ClipQScreen(
    uiState: ClipQUiState,
    snackbarHostState: SnackbarHostState,
    onAppearanceModeChange: (AppearanceMode) -> Unit,
    onDynamicColorChange: (Boolean) -> Unit,
    onFloatingOverlayToggle: (Boolean) -> Unit,
    onRequestOverlayPermission: () -> Unit,
    onReopenOverlay: () -> Unit,
    onEditorValueChange: (TextFieldValue) -> Unit,
    onFormatAsLines: () -> Unit,
    onPasteFromClipboard: () -> Unit,
    onImportTxt: () -> Unit,
    onSelectAll: () -> Unit,
    onClearEditor: () -> Unit,
    onFilterConfigChange: (CleanupFilterConfig) -> Unit,
    onSecondsInputChange: (String) -> Unit,
    onMillisecondsInputChange: (String) -> Unit,
    onSelectPresetSeconds: (Int) -> Unit,
    onStartQueue: () -> Unit,
    onPauseQueue: () -> Unit,
    onResumeQueue: () -> Unit,
    onSkipNext: () -> Unit,
    onStopQueue: () -> Unit,
    currentVersion: String = "",
    isCheckingUpdate: Boolean = false,
    onCheckForUpdates: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val scrollState = rememberScrollState()

    Scaffold(
        modifier = modifier
            .fillMaxSize()
            .testTag("clipq_root_scaffold"),
        containerColor = MaterialTheme.colorScheme.background,
        contentColor = MaterialTheme.colorScheme.onBackground,
        contentWindowInsets = WindowInsets.safeDrawing,
        snackbarHost = {
            SnackbarHost(
                hostState = snackbarHostState,
                modifier = Modifier
                    .navigationBarsPadding()
                    .imePadding()
            )
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentAlignment = Alignment.TopCenter
        ) {
            Column(
                modifier = Modifier
                    .widthIn(max = 640.dp)
                    .fillMaxWidth()
                    .verticalScroll(scrollState)
                    .imePadding()
                    .padding(horizontal = 20.dp, vertical = 16.dp)
                    .testTag("clipq_main_scroll_column"),
                verticalArrangement = Arrangement.spacedBy(20.dp)
            ) {
                // 1. Top app header
                ClipQHeader()

                SectionDivider()

                // 2. Appearance & optional floating overlay settings
                AppearanceSettingsSection(
                    appearanceMode = uiState.appearanceMode,
                    dynamicColorEnabled = uiState.dynamicColorEnabled,
                    floatingOverlayEnabled = uiState.floatingOverlayEnabled,
                    hasOverlayPermission = uiState.hasOverlayPermission,
                    isQueueActive = uiState.queueState.isActive,
                    isOverlayVisible = uiState.isOverlayVisible,
                    onAppearanceModeChange = onAppearanceModeChange,
                    onDynamicColorChange = onDynamicColorChange,
                    onFloatingOverlayToggle = onFloatingOverlayToggle,
                    onRequestOverlayPermission = onRequestOverlayPermission,
                    onReopenOverlay = onReopenOverlay,
                    currentVersion = currentVersion,
                    isCheckingUpdate = isCheckingUpdate,
                    onCheckForUpdates = onCheckForUpdates
                )

                SectionDivider()

                // 3. Queue playback controls & live status (front and center)
                PlaybackStatusSection(
                    queueState = uiState.queueState,
                    parsedEntryCount = uiState.parsedEntries.size,
                    timerConfig = uiState.timerConfig,
                    onStart = onStartQueue,
                    onPause = onPauseQueue,
                    onResume = onResumeQueue,
                    onSkipNext = onSkipNext,
                    onStop = onStopQueue
                )

                SectionDivider()

                // 4. Live queue preview
                QueuePreviewSection(
                    entries = uiState.parsedEntries,
                    copiedCount = uiState.queueState.copiedCount,
                    isQueueActive = uiState.queueState.isActive
                )

                SectionDivider()

                // 5. Timer configuration
                TimerConfigSection(
                    secondsInput = uiState.secondsInput,
                    millisecondsInput = uiState.millisecondsInput,
                    timerConfig = uiState.timerConfig,
                    enabled = !uiState.queueState.isActive,
                    onSecondsInputChange = onSecondsInputChange,
                    onMillisecondsInputChange = onMillisecondsInputChange,
                    onSelectPresetSeconds = onSelectPresetSeconds
                )

                SectionDivider()

                // 6. Expandable username queue editor
                QueueEditorSection(
                    editorValue = uiState.editorValue,
                    processedEntryCount = uiState.parsedEntries.size,
                    onValueChange = onEditorValueChange,
                    onFormatAsLines = onFormatAsLines,
                    onPasteFromClipboard = onPasteFromClipboard,
                    onImportTxt = onImportTxt,
                    onSelectAll = onSelectAll,
                    onClear = onClearEditor
                )

                SectionDivider()

                // 7. Collapsible cleanup filters
                CleanupFiltersSection(
                    config = uiState.filterConfig,
                    onConfigChange = onFilterConfigChange
                )

                Spacer(modifier = Modifier.height(16.dp))
            }
        }
    }
}

@Composable
private fun SectionDivider() {
    HorizontalDivider(
        thickness = 1.dp,
        color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.7f)
    )
}
