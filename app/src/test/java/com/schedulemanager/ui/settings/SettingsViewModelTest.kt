package com.schedulemanager.ui.settings

import android.net.Uri
import com.schedulemanager.data.model.Category
import com.schedulemanager.data.model.Priority
import com.schedulemanager.data.model.RecurrencePattern
import com.schedulemanager.data.model.Schedule
import com.schedulemanager.data.model.ThemeMode
import com.schedulemanager.data.repository.CategoryRepository
import com.schedulemanager.data.repository.PreferencesRepository
import com.schedulemanager.data.repository.ScheduleRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.mockito.kotlin.any
import org.mockito.kotlin.mock
import org.mockito.kotlin.verify
import org.mockito.kotlin.whenever
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime

@OptIn(ExperimentalCoroutinesApi::class)
class SettingsViewModelTest {

    private lateinit var categoryRepository: CategoryRepository
    private lateinit var scheduleRepository: ScheduleRepository
    private lateinit var preferencesRepository: PreferencesRepository
    private lateinit var viewModel: SettingsViewModel
    private val testDispatcher = StandardTestDispatcher()

    @Before
    fun setup() {
        Dispatchers.setMain(testDispatcher)
        categoryRepository = mock()
        scheduleRepository = mock()
        preferencesRepository = mock()
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun `initial state has default values`() = runTest {
        // Given
        whenever(preferencesRepository.getThemeMode()).thenReturn(flowOf(ThemeMode.SYSTEM))
        whenever(categoryRepository.getAllCategories()).thenReturn(flowOf(emptyList()))

        // When
        viewModel = SettingsViewModel(categoryRepository, scheduleRepository, preferencesRepository)
        advanceUntilIdle()

        // Then
        val state = viewModel.uiState.value
        assertEquals(ThemeMode.SYSTEM, state.themeMode)
        assertTrue(state.categories.isEmpty())
        assertTrue(state.exportStatus is ExportStatus.Idle)
        assertTrue(state.importStatus is ImportStatus.Idle)
        assertNull(state.error)
    }

    @Test
    fun `loadSettings loads theme mode and categories`() = runTest {
        // Given
        val categories = listOf(
            createCategory(id = 1, name = "Work", color = 0xFF0000),
            createCategory(id = 2, name = "Personal", color = 0x00FF00)
        )
        whenever(preferencesRepository.getThemeMode()).thenReturn(flowOf(ThemeMode.DARK))
        whenever(categoryRepository.getAllCategories()).thenReturn(flowOf(categories))

        // When
        viewModel = SettingsViewModel(categoryRepository, scheduleRepository, preferencesRepository)
        advanceUntilIdle()

        // Then
        val state = viewModel.uiState.value
        assertEquals(ThemeMode.DARK, state.themeMode)
        assertEquals(2, state.categories.size)
        assertEquals("Work", state.categories[0].name)
        assertEquals("Personal", state.categories[1].name)
    }

    @Test
    fun `updateTheme saves theme mode to preferences`() = runTest {
        // Given
        whenever(preferencesRepository.getThemeMode()).thenReturn(flowOf(ThemeMode.SYSTEM))
        whenever(categoryRepository.getAllCategories()).thenReturn(flowOf(emptyList()))
        viewModel = SettingsViewModel(categoryRepository, scheduleRepository, preferencesRepository)
        advanceUntilIdle()

        // When
        viewModel.updateTheme(ThemeMode.LIGHT)
        advanceUntilIdle()

        // Then
        verify(preferencesRepository).saveThemeMode(ThemeMode.LIGHT)
    }

    @Test
    fun `updateTheme handles error correctly`() = runTest {
        // Given
        val errorMessage = "Failed to save preference"
        whenever(preferencesRepository.getThemeMode()).thenReturn(flowOf(ThemeMode.SYSTEM))
        whenever(categoryRepository.getAllCategories()).thenReturn(flowOf(emptyList()))
        whenever(preferencesRepository.saveThemeMode(any()))
            .thenThrow(RuntimeException(errorMessage))
        viewModel = SettingsViewModel(categoryRepository, scheduleRepository, preferencesRepository)
        advanceUntilIdle()

        // When
        viewModel.updateTheme(ThemeMode.DARK)
        advanceUntilIdle()

        // Then
        val state = viewModel.uiState.value
        assertTrue(state.error?.contains("Failed to update theme") == true)
        assertTrue(state.error?.contains(errorMessage) == true)
    }

    @Test
    fun `loadCategories fetches all categories`() = runTest {
        // Given
        val categories = listOf(
            createCategory(id = 1, name = "Work", color = 0xFF0000),
            createCategory(id = 2, name = "Personal", color = 0x00FF00),
            createCategory(id = 3, name = "Health", color = 0x0000FF)
        )
        whenever(preferencesRepository.getThemeMode()).thenReturn(flowOf(ThemeMode.SYSTEM))
        whenever(categoryRepository.getAllCategories()).thenReturn(flowOf(categories))

        // When
        viewModel = SettingsViewModel(categoryRepository, scheduleRepository, preferencesRepository)
        advanceUntilIdle()

        // Then
        val state = viewModel.uiState.value
        assertEquals(3, state.categories.size)
        assertEquals("Work", state.categories[0].name)
        assertEquals("Personal", state.categories[1].name)
        assertEquals("Health", state.categories[2].name)
    }

    @Test
    fun `loadCategories handles error correctly`() = runTest {
        // Given
        val errorMessage = "Database error"
        val errorFlow = kotlinx.coroutines.flow.flow<List<Category>> {
            throw Exception(errorMessage)
        }
        whenever(preferencesRepository.getThemeMode()).thenReturn(flowOf(ThemeMode.SYSTEM))
        whenever(categoryRepository.getAllCategories()).thenReturn(errorFlow)

        // When
        viewModel = SettingsViewModel(categoryRepository, scheduleRepository, preferencesRepository)
        advanceUntilIdle()

        // Then
        val state = viewModel.uiState.value
        assertTrue(state.error?.contains("Failed to load categories") == true)
        assertTrue(state.error?.contains(errorMessage) == true)
    }

    @Test
    fun `addCategory inserts new category with correct data`() = runTest {
        // Given
        whenever(preferencesRepository.getThemeMode()).thenReturn(flowOf(ThemeMode.SYSTEM))
        whenever(categoryRepository.getAllCategories()).thenReturn(flowOf(emptyList()))
        viewModel = SettingsViewModel(categoryRepository, scheduleRepository, preferencesRepository)
        advanceUntilIdle()

        // When
        viewModel.addCategory("Work", 0xFF0000)
        advanceUntilIdle()

        // Then
        verify(categoryRepository).insertCategory(any())
    }

    @Test
    fun `addCategory handles error correctly`() = runTest {
        // Given
        val errorMessage = "Insert failed"
        whenever(preferencesRepository.getThemeMode()).thenReturn(flowOf(ThemeMode.SYSTEM))
        whenever(categoryRepository.getAllCategories()).thenReturn(flowOf(emptyList()))
        whenever(categoryRepository.insertCategory(any()))
            .thenThrow(RuntimeException(errorMessage))
        viewModel = SettingsViewModel(categoryRepository, scheduleRepository, preferencesRepository)
        advanceUntilIdle()

        // When
        viewModel.addCategory("Work", 0xFF0000)
        advanceUntilIdle()

        // Then
        val state = viewModel.uiState.value
        assertTrue(state.error?.contains("Failed to add category") == true)
        assertTrue(state.error?.contains(errorMessage) == true)
    }

    @Test
    fun `updateCategory updates existing category`() = runTest {
        // Given
        val category = createCategory(id = 1, name = "Work", color = 0xFF0000)
        whenever(preferencesRepository.getThemeMode()).thenReturn(flowOf(ThemeMode.SYSTEM))
        whenever(categoryRepository.getAllCategories()).thenReturn(flowOf(listOf(category)))
        viewModel = SettingsViewModel(categoryRepository, scheduleRepository, preferencesRepository)
        advanceUntilIdle()

        // When
        val updatedCategory = category.copy(name = "Work Updated", color = 0x00FF00)
        viewModel.updateCategory(updatedCategory)
        advanceUntilIdle()

        // Then
        verify(categoryRepository).updateCategory(updatedCategory)
    }

    @Test
    fun `updateCategory handles error correctly`() = runTest {
        // Given
        val errorMessage = "Update failed"
        val category = createCategory(id = 1, name = "Work", color = 0xFF0000)
        whenever(preferencesRepository.getThemeMode()).thenReturn(flowOf(ThemeMode.SYSTEM))
        whenever(categoryRepository.getAllCategories()).thenReturn(flowOf(emptyList()))
        whenever(categoryRepository.updateCategory(any()))
            .thenThrow(RuntimeException(errorMessage))
        viewModel = SettingsViewModel(categoryRepository, scheduleRepository, preferencesRepository)
        advanceUntilIdle()

        // When
        viewModel.updateCategory(category)
        advanceUntilIdle()

        // Then
        val state = viewModel.uiState.value
        assertTrue(state.error?.contains("Failed to update category") == true)
        assertTrue(state.error?.contains(errorMessage) == true)
    }

    @Test
    fun `deleteCategory removes category from repository`() = runTest {
        // Given
        val category = createCategory(id = 1, name = "Work", color = 0xFF0000)
        whenever(preferencesRepository.getThemeMode()).thenReturn(flowOf(ThemeMode.SYSTEM))
        whenever(categoryRepository.getAllCategories()).thenReturn(flowOf(listOf(category)))
        viewModel = SettingsViewModel(categoryRepository, scheduleRepository, preferencesRepository)
        advanceUntilIdle()

        // When
        viewModel.deleteCategory(1L)
        advanceUntilIdle()

        // Then
        verify(categoryRepository).deleteCategory(1L)
    }

    @Test
    fun `deleteCategory handles error correctly`() = runTest {
        // Given
        val errorMessage = "Delete failed"
        whenever(preferencesRepository.getThemeMode()).thenReturn(flowOf(ThemeMode.SYSTEM))
        whenever(categoryRepository.getAllCategories()).thenReturn(flowOf(emptyList()))
        whenever(categoryRepository.deleteCategory(any()))
            .thenThrow(RuntimeException(errorMessage))
        viewModel = SettingsViewModel(categoryRepository, scheduleRepository, preferencesRepository)
        advanceUntilIdle()

        // When
        viewModel.deleteCategory(1L)
        advanceUntilIdle()

        // Then
        val state = viewModel.uiState.value
        assertTrue(state.error?.contains("Failed to delete category") == true)
        assertTrue(state.error?.contains(errorMessage) == true)
    }

    @Test
    fun `exportData sets status to InProgress then Success`() = runTest {
        // Given
        whenever(preferencesRepository.getThemeMode()).thenReturn(flowOf(ThemeMode.SYSTEM))
        whenever(categoryRepository.getAllCategories()).thenReturn(flowOf(emptyList()))
        whenever(scheduleRepository.getAllSchedules()).thenReturn(flowOf(emptyList()))
        viewModel = SettingsViewModel(categoryRepository, scheduleRepository, preferencesRepository)
        advanceUntilIdle()

        // When
        viewModel.exportData()
        advanceUntilIdle()

        // Then
        val state = viewModel.uiState.value
        assertTrue(state.exportStatus is ExportStatus.Success)
    }

    @Test
    fun `exportData handles error correctly`() = runTest {
        // Given
        val errorMessage = "Export failed"
        val errorFlow = kotlinx.coroutines.flow.flow<List<Schedule>> {
            throw Exception(errorMessage)
        }
        whenever(preferencesRepository.getThemeMode()).thenReturn(flowOf(ThemeMode.SYSTEM))
        whenever(categoryRepository.getAllCategories()).thenReturn(flowOf(emptyList()))
        whenever(scheduleRepository.getAllSchedules()).thenReturn(errorFlow)
        viewModel = SettingsViewModel(categoryRepository, scheduleRepository, preferencesRepository)
        advanceUntilIdle()

        // When
        viewModel.exportData()
        advanceUntilIdle()

        // Then
        val state = viewModel.uiState.value
        assertTrue(state.exportStatus is ExportStatus.Error)
        assertEquals(errorMessage, (state.exportStatus as ExportStatus.Error).message)
    }

    @Test
    fun `importData sets status to InProgress then Success`() = runTest {
        // Given
        val mockUri = mock<Uri>()
        whenever(preferencesRepository.getThemeMode()).thenReturn(flowOf(ThemeMode.SYSTEM))
        whenever(categoryRepository.getAllCategories()).thenReturn(flowOf(emptyList()))
        viewModel = SettingsViewModel(categoryRepository, scheduleRepository, preferencesRepository)
        advanceUntilIdle()

        // When
        viewModel.importData(mockUri)
        advanceUntilIdle()

        // Then
        val state = viewModel.uiState.value
        assertTrue(state.importStatus is ImportStatus.Success)
    }

    @Test
    fun `resetExportStatus clears export status`() = runTest {
        // Given
        whenever(preferencesRepository.getThemeMode()).thenReturn(flowOf(ThemeMode.SYSTEM))
        whenever(categoryRepository.getAllCategories()).thenReturn(flowOf(emptyList()))
        whenever(scheduleRepository.getAllSchedules()).thenReturn(flowOf(emptyList()))
        viewModel = SettingsViewModel(categoryRepository, scheduleRepository, preferencesRepository)
        advanceUntilIdle()
        
        viewModel.exportData()
        advanceUntilIdle()
        
        // Verify export status is not Idle
        assertTrue(viewModel.uiState.value.exportStatus !is ExportStatus.Idle)

        // When
        viewModel.resetExportStatus()

        // Then
        assertTrue(viewModel.uiState.value.exportStatus is ExportStatus.Idle)
    }

    @Test
    fun `resetImportStatus clears import status`() = runTest {
        // Given
        val mockUri = mock<Uri>()
        whenever(preferencesRepository.getThemeMode()).thenReturn(flowOf(ThemeMode.SYSTEM))
        whenever(categoryRepository.getAllCategories()).thenReturn(flowOf(emptyList()))
        viewModel = SettingsViewModel(categoryRepository, scheduleRepository, preferencesRepository)
        advanceUntilIdle()
        
        viewModel.importData(mockUri)
        advanceUntilIdle()
        
        // Verify import status is not Idle
        assertTrue(viewModel.uiState.value.importStatus !is ImportStatus.Idle)

        // When
        viewModel.resetImportStatus()

        // Then
        assertTrue(viewModel.uiState.value.importStatus is ImportStatus.Idle)
    }

    @Test
    fun `clearError removes error from state`() = runTest {
        // Given
        val errorFlow = kotlinx.coroutines.flow.flow<List<Category>> {
            throw Exception("Test error")
        }
        whenever(preferencesRepository.getThemeMode()).thenReturn(flowOf(ThemeMode.SYSTEM))
        whenever(categoryRepository.getAllCategories()).thenReturn(errorFlow)
        viewModel = SettingsViewModel(categoryRepository, scheduleRepository, preferencesRepository)
        advanceUntilIdle()
        
        // Verify error is set
        assertTrue(viewModel.uiState.value.error != null)

        // When
        viewModel.clearError()

        // Then
        assertNull(viewModel.uiState.value.error)
    }

    @Test
    fun `all theme modes can be saved and retrieved`() = runTest {
        // Given
        whenever(categoryRepository.getAllCategories()).thenReturn(flowOf(emptyList()))

        // Test LIGHT theme
        whenever(preferencesRepository.getThemeMode()).thenReturn(flowOf(ThemeMode.LIGHT))
        viewModel = SettingsViewModel(categoryRepository, scheduleRepository, preferencesRepository)
        advanceUntilIdle()
        assertEquals(ThemeMode.LIGHT, viewModel.uiState.value.themeMode)

        // Test DARK theme
        whenever(preferencesRepository.getThemeMode()).thenReturn(flowOf(ThemeMode.DARK))
        viewModel = SettingsViewModel(categoryRepository, scheduleRepository, preferencesRepository)
        advanceUntilIdle()
        assertEquals(ThemeMode.DARK, viewModel.uiState.value.themeMode)

        // Test SYSTEM theme
        whenever(preferencesRepository.getThemeMode()).thenReturn(flowOf(ThemeMode.SYSTEM))
        viewModel = SettingsViewModel(categoryRepository, scheduleRepository, preferencesRepository)
        advanceUntilIdle()
        assertEquals(ThemeMode.SYSTEM, viewModel.uiState.value.themeMode)
    }

    @Test
    fun `categories with different colors are loaded correctly`() = runTest {
        // Given
        val categories = listOf(
            createCategory(id = 1, name = "Red Category", color = 0xFFFF0000.toInt()),
            createCategory(id = 2, name = "Green Category", color = 0xFF00FF00.toInt()),
            createCategory(id = 3, name = "Blue Category", color = 0xFF0000FF.toInt())
        )
        whenever(preferencesRepository.getThemeMode()).thenReturn(flowOf(ThemeMode.SYSTEM))
        whenever(categoryRepository.getAllCategories()).thenReturn(flowOf(categories))

        // When
        viewModel = SettingsViewModel(categoryRepository, scheduleRepository, preferencesRepository)
        advanceUntilIdle()

        // Then
        val state = viewModel.uiState.value
        assertEquals(3, state.categories.size)
        assertEquals(0xFFFF0000.toInt(), state.categories[0].color)
        assertEquals(0xFF00FF00.toInt(), state.categories[1].color)
        assertEquals(0xFF0000FF.toInt(), state.categories[2].color)
    }

    @Test
    fun `loadSettings can be called multiple times`() = runTest {
        // Given
        val categories1 = listOf(createCategory(id = 1, name = "Category 1"))
        val categories2 = listOf(
            createCategory(id = 1, name = "Category 1"),
            createCategory(id = 2, name = "Category 2")
        )
        whenever(preferencesRepository.getThemeMode()).thenReturn(flowOf(ThemeMode.SYSTEM))
        whenever(categoryRepository.getAllCategories())
            .thenReturn(flowOf(categories1), flowOf(categories2))
        
        viewModel = SettingsViewModel(categoryRepository, scheduleRepository, preferencesRepository)
        advanceUntilIdle()
        
        // Verify first load
        assertEquals(1, viewModel.uiState.value.categories.size)

        // When - reload
        viewModel.loadSettings()
        advanceUntilIdle()

        // Then - should have updated data
        assertEquals(2, viewModel.uiState.value.categories.size)
    }

    // Helper functions
    private fun createCategory(
        id: Long = 1,
        name: String = "Test Category",
        color: Int = 0xFF0000
    ): Category {
        return Category(
            id = id,
            name = name,
            color = color,
            createdAt = LocalDateTime.now()
        )
    }
}
