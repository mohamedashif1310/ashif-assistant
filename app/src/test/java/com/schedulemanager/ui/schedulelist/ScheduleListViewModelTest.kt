package com.schedulemanager.ui.schedulelist

import com.schedulemanager.data.model.Category
import com.schedulemanager.data.model.CompletionStatus
import com.schedulemanager.data.model.Priority
import com.schedulemanager.data.model.RecurrencePattern
import com.schedulemanager.data.model.Schedule
import com.schedulemanager.data.repository.CategoryRepository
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
import org.junit.Assert.assertFalse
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
class ScheduleListViewModelTest {

    private lateinit var scheduleRepository: ScheduleRepository
    private lateinit var categoryRepository: CategoryRepository
    private lateinit var viewModel: ScheduleListViewModel
    private val testDispatcher = StandardTestDispatcher()

    @Before
    fun setup() {
        Dispatchers.setMain(testDispatcher)
        scheduleRepository = mock()
        categoryRepository = mock()
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun `initial state has empty schedules and default filters`() = runTest {
        // Given
        whenever(scheduleRepository.getAllSchedules()).thenReturn(flowOf(emptyList()))
        whenever(categoryRepository.getAllCategories()).thenReturn(flowOf(emptyList()))

        // When
        viewModel = ScheduleListViewModel(scheduleRepository, categoryRepository)
        advanceUntilIdle()

        // Then
        val state = viewModel.uiState.value
        assertTrue(state.schedules.isEmpty())
        assertTrue(state.filteredSchedules.isEmpty())
        assertEquals("", state.searchQuery)
        assertEquals(ScheduleFilters(), state.filters)
        assertFalse(state.isLoading)
        assertNull(state.error)
    }

    @Test
    fun `loadSchedules fetches all schedules sorted by date and time descending`() = runTest {
        // Given
        val schedules = listOf(
            createSchedule(id = 1, title = "Old Task", date = LocalDate.of(2024, 1, 1), time = LocalTime.of(9, 0)),
            createSchedule(id = 2, title = "Recent Task", date = LocalDate.of(2024, 12, 31), time = LocalTime.of(14, 0)),
            createSchedule(id = 3, title = "Recent Morning", date = LocalDate.of(2024, 12, 31), time = LocalTime.of(9, 0))
        )
        whenever(scheduleRepository.getAllSchedules()).thenReturn(flowOf(schedules))
        whenever(categoryRepository.getAllCategories()).thenReturn(flowOf(emptyList()))

        // When
        viewModel = ScheduleListViewModel(scheduleRepository, categoryRepository)
        advanceUntilIdle()

        // Then
        val state = viewModel.uiState.value
        assertEquals(3, state.schedules.size)
        // Should be sorted by date desc, then time desc
        assertEquals("Recent Task", state.schedules[0].title)
        assertEquals(LocalDate.of(2024, 12, 31), state.schedules[0].date)
        assertEquals(LocalTime.of(14, 0), state.schedules[0].time)
        assertEquals("Recent Morning", state.schedules[1].title)
        assertEquals("Old Task", state.schedules[2].title)
    }

    @Test
    fun `searchSchedules filters by title case-insensitive`() = runTest {
        // Given
        val schedules = listOf(
            createSchedule(id = 1, title = "Meeting with Team"),
            createSchedule(id = 2, title = "Doctor Appointment"),
            createSchedule(id = 3, title = "Team Lunch")
        )
        whenever(scheduleRepository.getAllSchedules()).thenReturn(flowOf(schedules))
        whenever(categoryRepository.getAllCategories()).thenReturn(flowOf(emptyList()))
        viewModel = ScheduleListViewModel(scheduleRepository, categoryRepository)
        advanceUntilIdle()

        // When
        viewModel.searchSchedules("team")
        advanceUntilIdle()

        // Then
        val state = viewModel.uiState.value
        assertEquals("team", state.searchQuery)
        assertEquals(2, state.filteredSchedules.size)
        assertTrue(state.filteredSchedules.any { it.title == "Meeting with Team" })
        assertTrue(state.filteredSchedules.any { it.title == "Team Lunch" })
    }

    @Test
    fun `searchSchedules filters by description case-insensitive`() = runTest {
        // Given
        val schedules = listOf(
            createSchedule(id = 1, title = "Task 1", description = "Important meeting"),
            createSchedule(id = 2, title = "Task 2", description = "Regular work"),
            createSchedule(id = 3, title = "Task 3", description = "MEETING notes")
        )
        whenever(scheduleRepository.getAllSchedules()).thenReturn(flowOf(schedules))
        whenever(categoryRepository.getAllCategories()).thenReturn(flowOf(emptyList()))
        viewModel = ScheduleListViewModel(scheduleRepository, categoryRepository)
        advanceUntilIdle()

        // When
        viewModel.searchSchedules("meeting")
        advanceUntilIdle()

        // Then
        val state = viewModel.uiState.value
        assertEquals(2, state.filteredSchedules.size)
        assertTrue(state.filteredSchedules.any { it.description.contains("Important meeting") })
        assertTrue(state.filteredSchedules.any { it.description.contains("MEETING notes") })
    }

    @Test
    fun `searchSchedules with empty query shows all schedules`() = runTest {
        // Given
        val schedules = listOf(
            createSchedule(id = 1, title = "Task 1"),
            createSchedule(id = 2, title = "Task 2")
        )
        whenever(scheduleRepository.getAllSchedules()).thenReturn(flowOf(schedules))
        whenever(categoryRepository.getAllCategories()).thenReturn(flowOf(emptyList()))
        viewModel = ScheduleListViewModel(scheduleRepository, categoryRepository)
        advanceUntilIdle()

        // When
        viewModel.searchSchedules("")
        advanceUntilIdle()

        // Then
        val state = viewModel.uiState.value
        assertEquals(2, state.filteredSchedules.size)
    }

    @Test
    fun `applyFilters filters by date range`() = runTest {
        // Given
        val schedules = listOf(
            createSchedule(id = 1, title = "Jan Task", date = LocalDate.of(2024, 1, 15)),
            createSchedule(id = 2, title = "Feb Task", date = LocalDate.of(2024, 2, 15)),
            createSchedule(id = 3, title = "Mar Task", date = LocalDate.of(2024, 3, 15))
        )
        whenever(scheduleRepository.getAllSchedules()).thenReturn(flowOf(schedules))
        whenever(categoryRepository.getAllCategories()).thenReturn(flowOf(emptyList()))
        viewModel = ScheduleListViewModel(scheduleRepository, categoryRepository)
        advanceUntilIdle()

        // When
        val filters = ScheduleFilters(
            dateRange = Pair(LocalDate.of(2024, 2, 1), LocalDate.of(2024, 2, 28))
        )
        viewModel.applyFilters(filters)
        advanceUntilIdle()

        // Then
        val state = viewModel.uiState.value
        assertEquals(1, state.filteredSchedules.size)
        assertEquals("Feb Task", state.filteredSchedules[0].title)
    }

    @Test
    fun `applyFilters filters by priority`() = runTest {
        // Given
        val schedules = listOf(
            createSchedule(id = 1, title = "High Task", priority = Priority.HIGH),
            createSchedule(id = 2, title = "Medium Task", priority = Priority.MEDIUM),
            createSchedule(id = 3, title = "Low Task", priority = Priority.LOW)
        )
        whenever(scheduleRepository.getAllSchedules()).thenReturn(flowOf(schedules))
        whenever(categoryRepository.getAllCategories()).thenReturn(flowOf(emptyList()))
        viewModel = ScheduleListViewModel(scheduleRepository, categoryRepository)
        advanceUntilIdle()

        // When
        val filters = ScheduleFilters(priorities = listOf(Priority.HIGH, Priority.LOW))
        viewModel.applyFilters(filters)
        advanceUntilIdle()

        // Then
        val state = viewModel.uiState.value
        assertEquals(2, state.filteredSchedules.size)
        assertTrue(state.filteredSchedules.any { it.title == "High Task" })
        assertTrue(state.filteredSchedules.any { it.title == "Low Task" })
    }

    @Test
    fun `applyFilters filters by category`() = runTest {
        // Given
        val workCategory = createCategory(id = 1, name = "Work")
        val personalCategory = createCategory(id = 2, name = "Personal")
        val schedules = listOf(
            createSchedule(id = 1, title = "Work Task", category = workCategory),
            createSchedule(id = 2, title = "Personal Task", category = personalCategory),
            createSchedule(id = 3, title = "No Category", category = null)
        )
        whenever(scheduleRepository.getAllSchedules()).thenReturn(flowOf(schedules))
        whenever(categoryRepository.getAllCategories()).thenReturn(flowOf(emptyList()))
        viewModel = ScheduleListViewModel(scheduleRepository, categoryRepository)
        advanceUntilIdle()

        // When
        val filters = ScheduleFilters(categories = listOf(1L))
        viewModel.applyFilters(filters)
        advanceUntilIdle()

        // Then
        val state = viewModel.uiState.value
        assertEquals(1, state.filteredSchedules.size)
        assertEquals("Work Task", state.filteredSchedules[0].title)
    }

    @Test
    fun `applyFilters filters by completion status PENDING`() = runTest {
        // Given
        val schedules = listOf(
            createSchedule(id = 1, title = "Completed Task", isCompleted = true),
            createSchedule(id = 2, title = "Pending Task 1", isCompleted = false),
            createSchedule(id = 3, title = "Pending Task 2", isCompleted = false)
        )
        whenever(scheduleRepository.getAllSchedules()).thenReturn(flowOf(schedules))
        whenever(categoryRepository.getAllCategories()).thenReturn(flowOf(emptyList()))
        viewModel = ScheduleListViewModel(scheduleRepository, categoryRepository)
        advanceUntilIdle()

        // When
        val filters = ScheduleFilters(completionStatus = CompletionStatus.PENDING)
        viewModel.applyFilters(filters)
        advanceUntilIdle()

        // Then
        val state = viewModel.uiState.value
        assertEquals(2, state.filteredSchedules.size)
        assertTrue(state.filteredSchedules.all { !it.isCompleted })
    }

    @Test
    fun `applyFilters filters by completion status COMPLETED`() = runTest {
        // Given
        val schedules = listOf(
            createSchedule(id = 1, title = "Completed Task 1", isCompleted = true),
            createSchedule(id = 2, title = "Completed Task 2", isCompleted = true),
            createSchedule(id = 3, title = "Pending Task", isCompleted = false)
        )
        whenever(scheduleRepository.getAllSchedules()).thenReturn(flowOf(schedules))
        whenever(categoryRepository.getAllCategories()).thenReturn(flowOf(emptyList()))
        viewModel = ScheduleListViewModel(scheduleRepository, categoryRepository)
        advanceUntilIdle()

        // When
        val filters = ScheduleFilters(completionStatus = CompletionStatus.COMPLETED)
        viewModel.applyFilters(filters)
        advanceUntilIdle()

        // Then
        val state = viewModel.uiState.value
        assertEquals(2, state.filteredSchedules.size)
        assertTrue(state.filteredSchedules.all { it.isCompleted })
    }

    @Test
    fun `applyFilters with multiple filters combines them correctly`() = runTest {
        // Given
        val workCategory = createCategory(id = 1, name = "Work")
        val schedules = listOf(
            createSchedule(
                id = 1,
                title = "High Priority Work",
                priority = Priority.HIGH,
                category = workCategory,
                date = LocalDate.of(2024, 2, 15),
                isCompleted = false
            ),
            createSchedule(
                id = 2,
                title = "Low Priority Work",
                priority = Priority.LOW,
                category = workCategory,
                date = LocalDate.of(2024, 2, 15),
                isCompleted = false
            ),
            createSchedule(
                id = 3,
                title = "High Priority Personal",
                priority = Priority.HIGH,
                category = null,
                date = LocalDate.of(2024, 2, 15),
                isCompleted = false
            )
        )
        whenever(scheduleRepository.getAllSchedules()).thenReturn(flowOf(schedules))
        whenever(categoryRepository.getAllCategories()).thenReturn(flowOf(emptyList()))
        viewModel = ScheduleListViewModel(scheduleRepository, categoryRepository)
        advanceUntilIdle()

        // When - filter by HIGH priority AND Work category
        val filters = ScheduleFilters(
            priorities = listOf(Priority.HIGH),
            categories = listOf(1L)
        )
        viewModel.applyFilters(filters)
        advanceUntilIdle()

        // Then - should only match schedules with BOTH conditions
        val state = viewModel.uiState.value
        assertEquals(1, state.filteredSchedules.size)
        assertEquals("High Priority Work", state.filteredSchedules[0].title)
    }

    @Test
    fun `search and filters work together`() = runTest {
        // Given
        val schedules = listOf(
            createSchedule(id = 1, title = "Meeting High", priority = Priority.HIGH),
            createSchedule(id = 2, title = "Meeting Low", priority = Priority.LOW),
            createSchedule(id = 3, title = "Task High", priority = Priority.HIGH)
        )
        whenever(scheduleRepository.getAllSchedules()).thenReturn(flowOf(schedules))
        whenever(categoryRepository.getAllCategories()).thenReturn(flowOf(emptyList()))
        viewModel = ScheduleListViewModel(scheduleRepository, categoryRepository)
        advanceUntilIdle()

        // When - search for "meeting" AND filter by HIGH priority
        viewModel.searchSchedules("meeting")
        advanceUntilIdle()
        val filters = ScheduleFilters(priorities = listOf(Priority.HIGH))
        viewModel.applyFilters(filters)
        advanceUntilIdle()

        // Then
        val state = viewModel.uiState.value
        assertEquals(1, state.filteredSchedules.size)
        assertEquals("Meeting High", state.filteredSchedules[0].title)
    }

    @Test
    fun `markScheduleComplete calls repository with correct parameters`() = runTest {
        // Given
        whenever(scheduleRepository.getAllSchedules()).thenReturn(flowOf(emptyList()))
        whenever(categoryRepository.getAllCategories()).thenReturn(flowOf(emptyList()))
        viewModel = ScheduleListViewModel(scheduleRepository, categoryRepository)
        advanceUntilIdle()

        // When
        viewModel.markScheduleComplete(scheduleId = 1L, isComplete = true)
        advanceUntilIdle()

        // Then
        verify(scheduleRepository).markScheduleComplete(1L, true)
    }

    @Test
    fun `deleteSchedule calls repository with correct schedule`() = runTest {
        // Given
        val schedule = createSchedule(id = 1, title = "Test Schedule")
        whenever(scheduleRepository.getAllSchedules()).thenReturn(flowOf(emptyList()))
        whenever(categoryRepository.getAllCategories()).thenReturn(flowOf(emptyList()))
        viewModel = ScheduleListViewModel(scheduleRepository, categoryRepository)
        advanceUntilIdle()

        // When
        viewModel.deleteSchedule(schedule)
        advanceUntilIdle()

        // Then
        verify(scheduleRepository).deleteSchedule(schedule)
    }

    @Test
    fun `clearSearch resets search query and shows all schedules`() = runTest {
        // Given
        val schedules = listOf(
            createSchedule(id = 1, title = "Meeting"),
            createSchedule(id = 2, title = "Task")
        )
        whenever(scheduleRepository.getAllSchedules()).thenReturn(flowOf(schedules))
        whenever(categoryRepository.getAllCategories()).thenReturn(flowOf(emptyList()))
        viewModel = ScheduleListViewModel(scheduleRepository, categoryRepository)
        advanceUntilIdle()
        viewModel.searchSchedules("meeting")
        advanceUntilIdle()

        // When
        viewModel.clearSearch()
        advanceUntilIdle()

        // Then
        val state = viewModel.uiState.value
        assertEquals("", state.searchQuery)
        assertEquals(2, state.filteredSchedules.size)
    }

    @Test
    fun `clearFilters resets all filters to default`() = runTest {
        // Given
        val schedules = listOf(createSchedule(id = 1, title = "Task"))
        whenever(scheduleRepository.getAllSchedules()).thenReturn(flowOf(schedules))
        whenever(categoryRepository.getAllCategories()).thenReturn(flowOf(emptyList()))
        viewModel = ScheduleListViewModel(scheduleRepository, categoryRepository)
        advanceUntilIdle()
        val filters = ScheduleFilters(
            priorities = listOf(Priority.HIGH),
            completionStatus = CompletionStatus.COMPLETED
        )
        viewModel.applyFilters(filters)
        advanceUntilIdle()

        // When
        viewModel.clearFilters()
        advanceUntilIdle()

        // Then
        val state = viewModel.uiState.value
        assertEquals(ScheduleFilters(), state.filters)
    }

    @Test
    fun `loadSchedules handles error correctly`() = runTest {
        // Given
        val errorMessage = "Database error"
        val errorFlow = kotlinx.coroutines.flow.flow<List<Schedule>> {
            throw Exception(errorMessage)
        }
        whenever(scheduleRepository.getAllSchedules()).thenReturn(errorFlow)
        whenever(categoryRepository.getAllCategories()).thenReturn(flowOf(emptyList()))

        // When
        viewModel = ScheduleListViewModel(scheduleRepository, categoryRepository)
        advanceUntilIdle()

        // Then
        val state = viewModel.uiState.value
        assertFalse(state.isLoading)
        assertEquals(errorMessage, state.error)
        assertTrue(state.schedules.isEmpty())
    }

    @Test
    fun `categories are loaded on initialization`() = runTest {
        // Given
        val categories = listOf(
            createCategory(id = 1, name = "Work"),
            createCategory(id = 2, name = "Personal")
        )
        whenever(scheduleRepository.getAllSchedules()).thenReturn(flowOf(emptyList()))
        whenever(categoryRepository.getAllCategories()).thenReturn(flowOf(categories))

        // When
        viewModel = ScheduleListViewModel(scheduleRepository, categoryRepository)
        advanceUntilIdle()

        // Then
        val state = viewModel.uiState.value
        assertEquals(2, state.categories.size)
        assertEquals("Work", state.categories[0].name)
        assertEquals("Personal", state.categories[1].name)
    }

    @Test
    fun `clearError removes error from state`() = runTest {
        // Given
        val errorFlow = kotlinx.coroutines.flow.flow<List<Schedule>> {
            throw Exception("Test error")
        }
        whenever(scheduleRepository.getAllSchedules()).thenReturn(errorFlow)
        whenever(categoryRepository.getAllCategories()).thenReturn(flowOf(emptyList()))
        viewModel = ScheduleListViewModel(scheduleRepository, categoryRepository)
        advanceUntilIdle()
        
        // Verify error is set
        assertTrue(viewModel.uiState.value.error != null)

        // When
        viewModel.clearError()

        // Then
        assertNull(viewModel.uiState.value.error)
    }

    // Helper functions
    private fun createSchedule(
        id: Long = 1,
        title: String = "Test Schedule",
        description: String = "Test description",
        date: LocalDate = LocalDate.now(),
        time: LocalTime = LocalTime.of(10, 0),
        priority: Priority = Priority.MEDIUM,
        category: Category? = null,
        isCompleted: Boolean = false
    ): Schedule {
        return Schedule(
            id = id,
            title = title,
            description = description,
            date = date,
            time = time,
            priority = priority,
            category = category,
            isCompleted = isCompleted,
            recurrencePattern = RecurrencePattern.NONE,
            recurrenceEndDate = null,
            parentScheduleId = null,
            createdAt = LocalDateTime.now(),
            updatedAt = LocalDateTime.now()
        )
    }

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
