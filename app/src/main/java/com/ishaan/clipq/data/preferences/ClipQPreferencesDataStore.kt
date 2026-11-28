package com.ishaan.clipq.data.preferences

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.ishaan.clipq.data.models.AppearanceMode
import com.ishaan.clipq.data.models.CleanupFilterConfig
import com.ishaan.clipq.data.models.ClipQPreferences
import com.ishaan.clipq.data.models.SeparatorConfig
import com.ishaan.clipq.data.models.TimerConfig
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import java.io.IOException

val Context.clipQDataStore: DataStore<Preferences> by preferencesDataStore(name = "clipq_preferences")

class ClipQPreferencesDataStore(
    private val dataStore: DataStore<Preferences>
) {
    val preferencesFlow: Flow<ClipQPreferences> = dataStore.data
        .catch { exception ->
            if (exception is IOException) {
                emit(emptyPreferences())
            } else {
                throw exception
            }
        }
        .map { prefs ->
            val modeName = prefs[Keys.APPEARANCE_MODE] ?: AppearanceMode.SYSTEM.name
            val appearanceMode = runCatching { AppearanceMode.valueOf(modeName) }
                .getOrDefault(AppearanceMode.SYSTEM)

            ClipQPreferences(
                appearanceMode = appearanceMode,
                dynamicColorEnabled = prefs[Keys.DYNAMIC_COLOR_ENABLED] ?: false,
                floatingOverlayEnabled = prefs[Keys.FLOATING_OVERLAY_ENABLED] ?: false,
                rawDraftText = prefs[Keys.RAW_DRAFT_TEXT] ?: "",
                filterConfig = CleanupFilterConfig(
                    splitSameLine = prefs[Keys.FILTER_SPLIT_SAME_LINE] ?: true,
                    separators = SeparatorConfig(
                        spaces = prefs[Keys.SEP_SPACES] ?: true,
                        tabs = prefs[Keys.SEP_TABS] ?: true,
                        commas = prefs[Keys.SEP_COMMAS] ?: true,
                        semicolons = prefs[Keys.SEP_SEMICOLONS] ?: true,
                        pipes = prefs[Keys.SEP_PIPES] ?: true
                    ),
                    removeListNumbering = prefs[Keys.FILTER_REMOVE_NUMBERING] ?: true,
                    removeLeadingAt = prefs[Keys.FILTER_REMOVE_AT] ?: false,
                    removeDuplicates = prefs[Keys.FILTER_REMOVE_DUPLICATES] ?: false,
                    removeBlankEntries = prefs[Keys.FILTER_REMOVE_BLANKS] ?: true,
                    cleanInstagramUrls = prefs[Keys.FILTER_CLEAN_INSTAGRAM] ?: false,
                    trimWhitespace = prefs[Keys.FILTER_TRIM_WHITESPACE] ?: true
                ),
                timerConfig = TimerConfig(
                    seconds = (prefs[Keys.TIMER_SECONDS] ?: 3).coerceIn(0, TimerConfig.MAX_SECONDS),
                    milliseconds = (prefs[Keys.TIMER_MILLISECONDS] ?: 0)
                        .coerceIn(0, TimerConfig.MAX_MILLISECONDS)
                )
            )
        }

    suspend fun setAppearanceMode(mode: AppearanceMode) {
        dataStore.edit { it[Keys.APPEARANCE_MODE] = mode.name }
    }

    suspend fun setDynamicColorEnabled(enabled: Boolean) {
        dataStore.edit { it[Keys.DYNAMIC_COLOR_ENABLED] = enabled }
    }

    suspend fun setFloatingOverlayEnabled(enabled: Boolean) {
        dataStore.edit { it[Keys.FLOATING_OVERLAY_ENABLED] = enabled }
    }

    suspend fun setRawDraftText(text: String) {
        dataStore.edit { it[Keys.RAW_DRAFT_TEXT] = text }
    }

    suspend fun setFilterConfig(config: CleanupFilterConfig) {
        dataStore.edit { prefs ->
            prefs[Keys.FILTER_SPLIT_SAME_LINE] = config.splitSameLine
            prefs[Keys.SEP_SPACES] = config.separators.spaces
            prefs[Keys.SEP_TABS] = config.separators.tabs
            prefs[Keys.SEP_COMMAS] = config.separators.commas
            prefs[Keys.SEP_SEMICOLONS] = config.separators.semicolons
            prefs[Keys.SEP_PIPES] = config.separators.pipes
            prefs[Keys.FILTER_REMOVE_NUMBERING] = config.removeListNumbering
            prefs[Keys.FILTER_REMOVE_AT] = config.removeLeadingAt
            prefs[Keys.FILTER_REMOVE_DUPLICATES] = config.removeDuplicates
            prefs[Keys.FILTER_REMOVE_BLANKS] = config.removeBlankEntries
            prefs[Keys.FILTER_CLEAN_INSTAGRAM] = config.cleanInstagramUrls
            prefs[Keys.FILTER_TRIM_WHITESPACE] = config.trimWhitespace
        }
    }

    suspend fun setTimerConfig(config: TimerConfig) {
        dataStore.edit { prefs ->
            prefs[Keys.TIMER_SECONDS] = config.sanitizedSeconds
            prefs[Keys.TIMER_MILLISECONDS] = config.sanitizedMilliseconds
        }
    }

    private object Keys {
        val APPEARANCE_MODE = stringPreferencesKey("appearance_mode")
        val DYNAMIC_COLOR_ENABLED = booleanPreferencesKey("dynamic_color_enabled")
        val FLOATING_OVERLAY_ENABLED = booleanPreferencesKey("floating_overlay_enabled")
        val RAW_DRAFT_TEXT = stringPreferencesKey("raw_draft_text")

        val FILTER_SPLIT_SAME_LINE = booleanPreferencesKey("filter_split_same_line")
        val SEP_SPACES = booleanPreferencesKey("sep_spaces")
        val SEP_TABS = booleanPreferencesKey("sep_tabs")
        val SEP_COMMAS = booleanPreferencesKey("sep_commas")
        val SEP_SEMICOLONS = booleanPreferencesKey("sep_semicolons")
        val SEP_PIPES = booleanPreferencesKey("sep_pipes")

        val FILTER_REMOVE_NUMBERING = booleanPreferencesKey("filter_remove_numbering")
        val FILTER_REMOVE_AT = booleanPreferencesKey("filter_remove_at")
        val FILTER_REMOVE_DUPLICATES = booleanPreferencesKey("filter_remove_duplicates")
        val FILTER_REMOVE_BLANKS = booleanPreferencesKey("filter_remove_blanks")
        val FILTER_CLEAN_INSTAGRAM = booleanPreferencesKey("filter_clean_instagram")
        val FILTER_TRIM_WHITESPACE = booleanPreferencesKey("filter_trim_whitespace")

        val TIMER_SECONDS = intPreferencesKey("timer_seconds")
        val TIMER_MILLISECONDS = intPreferencesKey("timer_milliseconds")
    }
}
