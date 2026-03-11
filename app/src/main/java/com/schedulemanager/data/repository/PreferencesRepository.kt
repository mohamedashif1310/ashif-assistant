package com.schedulemanager.data.repository

import com.schedulemanager.data.model.ThemeMode
import kotlinx.coroutines.flow.Flow

interface PreferencesRepository {
    /**
     * Get the current theme mode as a Flow.
     * Emits updates whenever the theme preference changes.
     */
    fun getThemeMode(): Flow<ThemeMode>
    
    /**
     * Save the theme mode preference.
     * @param themeMode The theme mode to save (LIGHT, DARK, or SYSTEM)
     */
    suspend fun saveThemeMode(themeMode: ThemeMode)
}
