package com.ishaan.clipq.data.repository

import com.ishaan.clipq.data.models.AppearanceMode
import com.ishaan.clipq.data.models.CleanupFilterConfig
import com.ishaan.clipq.data.models.ClipQPreferences
import com.ishaan.clipq.data.models.TimerConfig
import com.ishaan.clipq.data.preferences.ClipQPreferencesDataStore
import kotlinx.coroutines.flow.Flow

interface ClipQPreferencesRepository {
    val preferences: Flow<ClipQPreferences>

    suspend fun updateAppearanceMode(mode: AppearanceMode)
    suspend fun updateDynamicColorEnabled(enabled: Boolean)
    suspend fun updateFloatingOverlayEnabled(enabled: Boolean)
    suspend fun updateRawDraftText(text: String)
    suspend fun updateFilterConfig(config: CleanupFilterConfig)
    suspend fun updateTimerConfig(config: TimerConfig)
}

class DefaultClipQPreferencesRepository(
    private val dataStore: ClipQPreferencesDataStore
) : ClipQPreferencesRepository {

    override val preferences: Flow<ClipQPreferences> = dataStore.preferencesFlow

    override suspend fun updateAppearanceMode(mode: AppearanceMode) {
        dataStore.setAppearanceMode(mode)
    }

    override suspend fun updateDynamicColorEnabled(enabled: Boolean) {
        dataStore.setDynamicColorEnabled(enabled)
    }

    override suspend fun updateFloatingOverlayEnabled(enabled: Boolean) {
        dataStore.setFloatingOverlayEnabled(enabled)
    }

    override suspend fun updateRawDraftText(text: String) {
        dataStore.setRawDraftText(text)
    }

    override suspend fun updateFilterConfig(config: CleanupFilterConfig) {
        dataStore.setFilterConfig(config)
    }

    override suspend fun updateTimerConfig(config: TimerConfig) {
        dataStore.setTimerConfig(config)
    }
}
