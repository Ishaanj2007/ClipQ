package com.ishaan.clipq.ui

import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.assertTextContains
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.text.input.TextFieldValue
import com.ishaan.clipq.data.models.AppearanceMode
import com.ishaan.clipq.data.models.QueueState
import com.ishaan.clipq.data.models.QueueStatus
import com.ishaan.clipq.data.models.TimerConfig
import com.ishaan.clipq.ui.screens.ClipQScreen
import com.ishaan.clipq.ui.screens.ClipQUiState
import com.ishaan.clipq.ui.theme.ClipQDarkColorScheme
import com.ishaan.clipq.ui.theme.ClipQLightColorScheme
import com.ishaan.clipq.ui.theme.ClipQTheme
import com.ishaan.clipq.ui.theme.clipQTextFieldColors
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ClipQScreenRobolectricTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    @Test
    fun `dark light system and dynamic themes preserve consistent non-white editor container colors`() {
        val modes = listOf(
            AppearanceMode.LIGHT to false,
            AppearanceMode.DARK to false,
            AppearanceMode.SYSTEM to false,
            AppearanceMode.DARK to true,
            AppearanceMode.LIGHT to true
        )

        val currentMode = androidx.compose.runtime.mutableStateOf(AppearanceMode.LIGHT)
        val currentDynamic = androidx.compose.runtime.mutableStateOf(false)
        var capturedScheme: ColorScheme? = null
        var focusedContainer: Color? = null
        var unfocusedContainer: Color? = null

        composeTestRule.setContent {
            ClipQTheme(
                appearanceMode = currentMode.value,
                dynamicColorEnabled = currentDynamic.value
            ) {
                capturedScheme = MaterialTheme.colorScheme
                val tfColors = clipQTextFieldColors(MaterialTheme.colorScheme)
                focusedContainer = tfColors.focusedContainerColor
                unfocusedContainer = tfColors.unfocusedContainerColor
            }
        }

        modes.forEach { (mode, dynamic) ->
            currentMode.value = mode
            currentDynamic.value = dynamic
            composeTestRule.waitForIdle()

            assertEquals(
                "Focused and unfocused container color must match in $mode (dynamic=$dynamic)",
                unfocusedContainer,
                focusedContainer
            )

            if (mode == AppearanceMode.DARK && !dynamic) {
                assertEquals(ClipQDarkColorScheme.surfaceContainerLow, focusedContainer)
                assertNotEquals(Color.White, focusedContainer)
            }
            if (mode == AppearanceMode.LIGHT && !dynamic) {
                assertEquals(ClipQLightColorScheme.surfaceContainerLow, focusedContainer)
                assertEquals(ClipQLightColorScheme.primary, capturedScheme?.primary)
            }
        }
    }

    @Test
    fun `editor accepts input and focus while playback controls reflect idle running and paused states`() {
        var typedText = ""
        val sampleEntries = listOf("ishaan", "another_user")

        composeTestRule.setContent {
            ClipQTheme(appearanceMode = AppearanceMode.DARK, dynamicColorEnabled = false) {
                ClipQScreen(
                    uiState = ClipQUiState(
                        appearanceMode = AppearanceMode.DARK,
                        editorValue = TextFieldValue("ishaan\nanother_user"),
                        parsedEntries = sampleEntries,
                        timerConfig = TimerConfig(seconds = 3, milliseconds = 500),
                        queueState = QueueState(
                            status = QueueStatus.IDLE,
                            entries = emptyList(),
                            copiedCount = 0
                        )
                    ),
                    snackbarHostState = remember { SnackbarHostState() },
                    onAppearanceModeChange = {},
                    onDynamicColorChange = {},
                    onFloatingOverlayToggle = {},
                    onRequestOverlayPermission = {},
                    onReopenOverlay = {},
                    onEditorValueChange = { typedText = it.text },
                    onFormatAsLines = {},
                    onPasteFromClipboard = {},
                    onImportTxt = {},
                    onSelectAll = {},
                    onClearEditor = {},
                    onFilterConfigChange = {},
                    onSecondsInputChange = {},
                    onMillisecondsInputChange = {},
                    onSelectPresetSeconds = {},
                    onStartQueue = {},
                    onPauseQueue = {},
                    onResumeQueue = {},
                    onSkipNext = {},
                    onStopQueue = {}
                )
            }
        }
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("clipq_header").assertIsDisplayed()
        composeTestRule.onNodeWithTag("queue_editor_input").performScrollTo().performClick()
        composeTestRule.onNodeWithTag("queue_editor_input").performTextInput(" test")
        composeTestRule.waitForIdle()
        assert(typedText.contains("test"))

        composeTestRule.onNodeWithTag("playback_start_button").performScrollTo().assertIsEnabled()
        composeTestRule.onNodeWithTag("playback_stop_button").performScrollTo().assertIsNotEnabled()
        composeTestRule.onNodeWithTag("playback_primary_label").assertTextContains("Start")
    }

    @Test
    fun `running state shows Pause and hides Start while paused state shows Resume`() {
        composeTestRule.setContent {
            ClipQTheme(appearanceMode = AppearanceMode.LIGHT, dynamicColorEnabled = false) {
                ClipQScreen(
                    uiState = ClipQUiState(
                        appearanceMode = AppearanceMode.LIGHT,
                        parsedEntries = listOf("a", "b", "c"),
                        queueState = QueueState(
                            status = QueueStatus.RUNNING,
                            entries = listOf("a", "b", "c"),
                            copiedCount = 1,
                            intervalMs = 3_000L,
                            remainingMs = 2_400L
                        )
                    ),
                    snackbarHostState = remember { SnackbarHostState() },
                    onAppearanceModeChange = {},
                    onDynamicColorChange = {},
                    onFloatingOverlayToggle = {},
                    onRequestOverlayPermission = {},
                    onReopenOverlay = {},
                    onEditorValueChange = {},
                    onFormatAsLines = {},
                    onPasteFromClipboard = {},
                    onImportTxt = {},
                    onSelectAll = {},
                    onClearEditor = {},
                    onFilterConfigChange = {},
                    onSecondsInputChange = {},
                    onMillisecondsInputChange = {},
                    onSelectPresetSeconds = {},
                    onStartQueue = {},
                    onPauseQueue = {},
                    onResumeQueue = {},
                    onSkipNext = {},
                    onStopQueue = {}
                )
            }
        }
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("playback_pause_button").performScrollTo().assertIsEnabled()
        composeTestRule.onNodeWithTag("playback_start_button").assertDoesNotExist()
        composeTestRule.onNodeWithTag("playback_resume_button").assertDoesNotExist()
        composeTestRule.onNodeWithTag("playback_skip_button").performScrollTo().assertIsEnabled()
        composeTestRule.onNodeWithTag("playback_stop_button").performScrollTo().assertIsEnabled()
        composeTestRule.onNodeWithTag("queue_progress_text").assertTextContains("1 / 3")
    }

    @Test
    @Config(qualifiers = "w640dp-h360dp-land")
    fun `renders cleanly in landscape and compact small screen configurations`() {
        composeTestRule.setContent {
            ClipQTheme(appearanceMode = AppearanceMode.DARK, dynamicColorEnabled = false) {
                ClipQScreen(
                    uiState = ClipQUiState(
                        appearanceMode = AppearanceMode.DARK,
                        parsedEntries = listOf("user_one", "user_two"),
                        queueState = QueueState(
                            status = QueueStatus.PAUSED,
                            entries = listOf("user_one", "user_two"),
                            copiedCount = 1,
                            intervalMs = 3_000L,
                            remainingMs = 1_500L
                        )
                    ),
                    snackbarHostState = remember { SnackbarHostState() },
                    onAppearanceModeChange = {},
                    onDynamicColorChange = {},
                    onFloatingOverlayToggle = {},
                    onRequestOverlayPermission = {},
                    onReopenOverlay = {},
                    onEditorValueChange = {},
                    onFormatAsLines = {},
                    onPasteFromClipboard = {},
                    onImportTxt = {},
                    onSelectAll = {},
                    onClearEditor = {},
                    onFilterConfigChange = {},
                    onSecondsInputChange = {},
                    onMillisecondsInputChange = {},
                    onSelectPresetSeconds = {},
                    onStartQueue = {},
                    onPauseQueue = {},
                    onResumeQueue = {},
                    onSkipNext = {},
                    onStopQueue = {}
                )
            }
        }
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("clipq_header").assertIsDisplayed()
        composeTestRule.onNodeWithTag("playback_resume_button").performScrollTo().assertIsEnabled()
        composeTestRule.onNodeWithTag("playback_primary_label").assertTextContains("Resume")
    }
}
