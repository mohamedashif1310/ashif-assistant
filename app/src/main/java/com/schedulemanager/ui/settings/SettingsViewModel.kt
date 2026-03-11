package com.schedulemanager.ui.settings

import android.content.Context
import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.schedulemanager.data.model.Category
import com.schedulemanager.data.model.ThemeMode
import com.schedulemanager.data.repository.CategoryRepository
import com.schedulemanager.data.repository.PreferencesRepository
import com.schedulemanager.data.repository.ScheduleRepository
import com.schedulemanager.data.service.ExportService
import com.schedulemanager.data.service.ImportService
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import java.time.LocalDateTime
import javax.inject.Inject

/**
 * UI state for the Settings screen.
 * 
 * @property themeMode Current theme mode setting
 * @property categories List of user-defined categories
 * @property exportStatus Current status of export operation
 * @property importStatus Current status of import operation
 * @property error Error message to display, or null if no error
 */
data class SettingsUiState(
    val themeMode: ThemeMode = ThemeMode.SYSTEM,
    val categories: List<Category> = emptyList(),
    val exportStatus: ExportStatus = ExportStatus.Idle,
    val importStatus: ImportStatus = ImportStatus.Idle,
    val error: String? = null
)

/**
 * Represents the status of an export operation.
 */
sealed class ExportStatus {
    object Idle : ExportStatus()
    object InProgress : ExportStatus()
    data class Success(val filePath: String) : ExportStatus()
    data class Error(val message: String) : ExportStatus()
}

/**
 * Represents the status of an import operation.
 */
sealed class ImportStatus {
    object Idle : ImportStatus()
    object InProgress : ImportStatus()
    data class Success(val categoriesImported: Int, val schedulesImported: Int, val duplicatesSkipped: Int) : ImportStatus()
    data class Error(val message: String) : ImportStatus()
}

/**
 * ViewModel for the Settings screen.
 * Manages theme preferences, category CRUD operations, and data export/import.
 */
@HiltViewModel
class SettingsViewModel @Inject constructor(
    private val categoryRepository: CategoryRepository,
    private val scheduleRepository: ScheduleRepository,
    private val preferencesRepository: PreferencesRepository,
    @ApplicationContext private val context: Context
) : ViewModel() {
    
    private val exportService = ExportService(context, scheduleRepository, categoryRepository)
    private val importService = ImportService(context, scheduleRepository, categoryRepository)

    private val _uiState = MutableStateFlow(SettingsUiState())
    val uiState: StateFlow<SettingsUiState> = _uiState.asStateFlow()

    init {
        loadSettings()
    }

    /**
     * Loads all settings including theme mode and categories.
     */
    fun loadSettings() {
        loadThemeMode()
        loadCategories()
    }

    /**
     * Loads the current theme mode from preferences.
     */
    private fun loadThemeMode() {
        viewModelScope.launch {
            preferencesRepository.getThemeMode()
                .catch { exception ->
                    _uiState.value = _uiState.value.copy(
                        error = "Failed to load theme preference: ${exception.message}"
                    )
                }
                .collect { themeMode ->
                    _uiState.value = _uiState.value.copy(themeMode = themeMode)
                }
        }
    }

    /**
     * Updates the theme mode preference.
     * 
     * @param theme The new theme mode to apply
     */
    fun updateTheme(theme: ThemeMode) {
        viewModelScope.launch {
            try {
                preferencesRepository.saveThemeMode(theme)
                // State will be updated automatically via the Flow in loadThemeMode
            } catch (e: Exception) {
                _uiState.value = _uiState.value.copy(
                    error = "Failed to update theme: ${e.message}"
                )
            }
        }
    }

    /**
     * Loads all categories from the repository.
     */
    fun loadCategories() {
        viewModelScope.launch {
            categoryRepository.getAllCategories()
                .catch { exception ->
                    _uiState.value = _uiState.value.copy(
                        error = "Failed to load categories: ${exception.message}"
                    )
                }
                .collect { categories ->
                    _uiState.value = _uiState.value.copy(categories = categories)
                }
        }
    }

    /**
     * Adds a new category.
     * 
     * @param name The name of the category
     * @param color The color value (ARGB) for the category
     */
    fun addCategory(name: String, color: Int) {
        viewModelScope.launch {
            try {
                val category = Category(
                    id = 0,
                    name = name,
                    color = color,
                    createdAt = LocalDateTime.now()
                )
                categoryRepository.insertCategory(category)
                // Categories will be updated automatically via the Flow in loadCategories
            } catch (e: Exception) {
                _uiState.value = _uiState.value.copy(
                    error = "Failed to add category: ${e.message}"
                )
            }
        }
    }

    /**
     * Updates an existing category.
     * 
     * @param category The category to update with new values
     */
    fun updateCategory(category: Category) {
        viewModelScope.launch {
            try {
                categoryRepository.updateCategory(category)
                // Categories will be updated automatically via the Flow in loadCategories
            } catch (e: Exception) {
                _uiState.value = _uiState.value.copy(
                    error = "Failed to update category: ${e.message}"
                )
            }
        }
    }

    /**
     * Deletes a category.
     * Associated schedules will be uncategorized automatically by the repository.
     * 
     * @param categoryId The ID of the category to delete
     */
    fun deleteCategory(categoryId: Long) {
        viewModelScope.launch {
            try {
                categoryRepository.deleteCategory(categoryId)
                // Categories will be updated automatically via the Flow in loadCategories
            } catch (e: Exception) {
                _uiState.value = _uiState.value.copy(
                    error = "Failed to delete category: ${e.message}"
                )
            }
        }
    }

    /**
     * Exports all schedule and category data to a JSON file.
     * The file will be saved to the Downloads folder with a timestamp.
     */
    fun exportData() {
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(
                exportStatus = ExportStatus.InProgress,
                error = null
            )

            val result = exportService.exportData()
            result.onSuccess { filePath ->
                _uiState.value = _uiState.value.copy(
                    exportStatus = ExportStatus.Success(filePath)
                )
            }
            result.onFailure { exception ->
                _uiState.value = _uiState.value.copy(
                    exportStatus = ExportStatus.Error(exception.message ?: "Export failed")
                )
            }
        }
    }

    /**
     * Imports schedule and category data from a JSON file.
     * Duplicate schedules (based on title, date, and time) will be skipped.
     * 
     * @param uri The URI of the JSON file to import
     */
    fun importData(uri: Uri) {
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(
                importStatus = ImportStatus.InProgress,
                error = null
            )

            val result = importService.importData(uri)
            result.onSuccess { summary ->
                _uiState.value = _uiState.value.copy(
                    importStatus = ImportStatus.Success(
                        categoriesImported = summary.categoriesImported,
                        schedulesImported = summary.schedulesImported,
                        duplicatesSkipped = summary.duplicatesSkipped
                    )
                )
                // Reload categories and schedules
                loadCategories()
            }
            result.onFailure { exception ->
                _uiState.value = _uiState.value.copy(
                    importStatus = ImportStatus.Error(exception.message ?: "Import failed")
                )
            }
        }
    }

    /**
     * Resets the export status to idle.
     */
    fun resetExportStatus() {
        _uiState.value = _uiState.value.copy(exportStatus = ExportStatus.Idle)
    }

    /**
     * Resets the import status to idle.
     */
    fun resetImportStatus() {
        _uiState.value = _uiState.value.copy(importStatus = ImportStatus.Idle)
    }

    /**
     * Clears any error message from the UI state.
     */
    fun clearError() {
        _uiState.value = _uiState.value.copy(error = null)
    }
}
