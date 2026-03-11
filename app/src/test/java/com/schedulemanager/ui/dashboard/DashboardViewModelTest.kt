package com.schedulemanager.ui.dashboard

import com.schedulemanager.data.model.Category
import com.schedulemanager.data.model.Priority
import com.schedulemanager.data.model.RecurrencePattern
import com.schedulemanager.data.model.Schedule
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
class DashboardViewModelTest {

    private lateinit var scheduleRepository: ScheduleRepository
    private lateinit var viewModel: DashboardViewModel
    private val testDispatcher = StandardTestDispatcher()

    @Before
    fun setup() {
        Dispatchers.setMain(testDispatcher)
        scheduleRepository = mock()
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun `initial state has empty schedules and current date`() = runTest {
        // Given
        whenever(scheduleRepository.getSchedulesByDate(any())).thenReturn(flowOf(emptyList()))

        // When
        viewModel = DashboardViewModel(scheduleRepository)
        advanceUntilIdle()

        // Then
        val state = viewModel.uiState.value
        assertTrue(state.schedules.isEmpty())
        assertEquals(LocalDate.now(), state.currentDate)
        assertFalse(state.isLoading)
        assertNull(state.error)
    }

    @Test
    fun `loadTodaySchedules fetches schedules for current date`() = runTest {
        // Given
        val today = LocalDate.now()
        val schedules = listOf(
            createSchedule(id = 1, title = "Morning Task", time = LocalTime.of(9, 0)),
            createSchedule(id = 2, title = "Afternoon Task", time = LocalTime.of(14, 0))
        )
        whenever(scheduleRepository.getSchedulesByDate(today)).thenReturn(flowOf(schedules))

        // When
        viewModel = DashboardViewModel(scheduleRepository)
        advanceUntilIdle()

        // Then
        val state = viewModel.uiState.value
        assertEquals(2, state.schedules.size)
        assertEquals("Morning Task", state.schedules[0].title)
        assertEquals("Afternoon Task", state.schedules[1].title)
        verify(scheduleRepository).getSchedulesByDate(today)
    }

    @Test
    fun `loadTodaySchedules sorts schedules by time in ascending order`() = runTest {
        // Given
        val today = LocalDate.now()
        val schedules = listOf(
            createSchedule(id = 1, title = "Evening Task", time = LocalTime.of(18, 0)),
            createSchedule(id = 2, title = "Morning Task", time = LocalTime.of(9, 0)),
            createSchedule(id = 3, title = "Afternoon Task", time = LocalTime.of(14, 0))
        )
        whenever(scheduleRepository.getSchedulesByDate(today)).thenReturn(flowOf(schedules))

        // When
        viewModel = DashboardViewModel(scheduleRepository)
        advanceUntilIdle()

        // Then
        val state = viewModel.uiState.value
        assertEquals(3, state.schedules.size)
        assertEquals("Morning Task", state.schedules[0].title)
        assertEquals(LocalTime.of(9, 0), state.schedules[0].time)
        assertEquals("Afternoon Task", state.schedules[1].title)
        assertEquals(LocalTime.of(14, 0), state.schedules[1].time)
        assertEquals("Evening Task", state.schedules[2].title)
        assertEquals(LocalTime.of(18, 0), state.schedules[2].time)
    }

    @Test
    fun `loadTodaySchedules sets loading state correctly`() = runTest {
        // Given
        val today = LocalDate.now()
        whenever(scheduleRepository.getSchedulesByDate(today)).thenReturn(flowOf(emptyList()))

        // When
        viewModel = DashboardViewModel(scheduleRepository)
        advanceUntilIdle()
        
        // Then - loading should be false after data loads
        assertFalse(viewModel.uiState.value.isLoading)
    }

    @Test
    fun `loadTodaySchedules handles error correctly`() = runTest {
        // Given
        val today = LocalDate.now()
        val errorMessage = "Database error"
        val errorFlow = kotlinx.coroutines.flow.flow<List<Schedule>> {
            throw Exception(errorMessage)
        }
        whenever(scheduleRepository.getSchedulesByDate(today)).thenReturn(errorFlow)

        // When
        viewModel = DashboardViewModel(scheduleRepository)
        advanceUntilIdle()

        // Then
        val state = viewModel.uiState.value
        assertFalse(state.isLoading)
        assertEquals(errorMessage, state.error)
        assertTrue(state.schedules.isEmpty())
    }

    @Test
    fun `markScheduleComplete calls repository with correct parameters`() = runTest {
        // Given
        val today = LocalDate.now()
        whenever(scheduleRepository.getSchedulesByDate(today)).thenReturn(flowOf(emptyList()))
        viewModel = DashboardViewModel(scheduleRepository)
        advanceUntilIdle()

        // When
        viewModel.markScheduleComplete(scheduleId = 1L, isComplete = true)
        advanceUntilIdle()

        // Then
        verify(scheduleRepository).markScheduleComplete(1L, true)
    }

    @Test
    fun `markScheduleComplete with false marks schedule as incomplete`() = runTest {
        // Given
        val today = LocalDate.now()
        whenever(scheduleRepository.getSchedulesByDate(today)).thenReturn(flowOf(emptyList()))
        viewModel = DashboardViewModel(scheduleRepository)
        advanceUntilIdle()

        // When
        viewModel.markScheduleComplete(scheduleId = 2L, isComplete = false)
        advanceUntilIdle()

        // Then
        verify(scheduleRepository).markScheduleComplete(2L, false)
    }

    @Test
    fun `markScheduleComplete handles error and sets error state`() = runTest {
        // Given
        val today = LocalDate.now()
        val errorMessage = "Update failed"
        whenever(scheduleRepository.getSchedulesByDate(today)).thenReturn(flowOf(emptyList()))
        whenever(scheduleRepository.markScheduleComplete(any(), any()))
            .thenThrow(RuntimeException(errorMessage))
        viewModel = DashboardViewModel(scheduleRepository)
        advanceUntilIdle()

        // When
        viewModel.markScheduleComplete(scheduleId = 1L, isComplete = true)
        advanceUntilIdle()

        // Then
        val state = viewModel.uiState.value
        assertTrue(state.error?.contains("Failed to update schedule") == true)
        assertTrue(state.error?.contains(errorMessage) == true)
    }

    @Test
    fun `deleteSchedule calls repository with correct schedule`() = runTest {
        // Given
        val today = LocalDate.now()
        val schedule = createSchedule(id = 1, title = "Test Schedule")
        whenever(scheduleRepository.getSchedulesByDate(today)).thenReturn(flowOf(emptyList()))
        viewModel = DashboardViewModel(scheduleRepository)
        advanceUntilIdle()

        // When
        viewModel.deleteSchedule(schedule)
        advanceUntilIdle()

        // Then
        verify(scheduleRepository).deleteSchedule(schedule)
    }

    @Test
    fun `deleteSchedule handles error and sets error state`() = runTest {
        // Given
        val today = LocalDate.now()
        val schedule = createSchedule(id = 1, title = "Test Schedule")
        val errorMessage = "Delete failed"
        whenever(scheduleRepository.getSchedulesByDate(today)).thenReturn(flowOf(emptyList()))
        whenever(scheduleRepository.deleteSchedule(any()))
            .thenThrow(RuntimeException(errorMessage))
        viewModel = DashboardViewModel(scheduleRepository)
        advanceUntilIdle()

        // When
        viewModel.deleteSchedule(schedule)
        advanceUntilIdle()

        // Then
        val state = viewModel.uiState.value
        assertTrue(state.error?.contains("Failed to delete schedule") == true)
        assertTrue(state.error?.contains(errorMessage) == true)
    }

    @Test
    fun `clearError removes error from state`() = runTest {
        // Given
        val today = LocalDate.now()
        val errorFlow = kotlinx.coroutines.flow.flow<List<Schedule>> {
            throw Exception("Test error")
        }
        whenever(scheduleRepository.getSchedulesByDate(today)).thenReturn(errorFlow)
        viewModel = DashboardViewModel(scheduleRepository)
        advanceUntilIdle()
        
        // Verify error is set
        assertTrue(viewModel.uiState.value.error != null)

        // When
        viewModel.clearError()

        // Then
        assertNull(viewModel.uiState.value.error)
    }

    @Test
    fun `loadTodaySchedules can be called multiple times`() = runTest {
        // Given
        val today = LocalDate.now()
        val schedules1 = listOf(createSchedule(id = 1, title = "Task 1"))
        val schedules2 = listOf(
            createSchedule(id = 1, title = "Task 1"),
            createSchedule(id = 2, title = "Task 2")
        )
        whenever(scheduleRepository.getSchedulesByDate(today))
            .thenReturn(flowOf(schedules1), flowOf(schedules2))
        
        viewModel = DashboardViewModel(scheduleRepository)
        advanceUntilIdle()
        
        // Verify first load
        assertEquals(1, viewModel.uiState.value.schedules.size)

        // When - reload
        viewModel.loadTodaySchedules()
        advanceUntilIdle()

        // Then - should have updated data
        assertEquals(2, viewModel.uiState.value.schedules.size)
    }

    @Test
    fun `schedules with different priorities are loaded correctly`() = runTest {
        // Given
        val today = LocalDate.now()
        val schedules = listOf(
            createSchedule(id = 1, title = "High Priority", priority = Priority.HIGH),
            createSchedule(id = 2, title = "Medium Priority", priority = Priority.MEDIUM),
            createSchedule(id = 3, title = "Low Priority", priority = Priority.LOW)
        )
        whenever(scheduleRepository.getSchedulesByDate(today)).thenReturn(flowOf(schedules))

        // When
        viewModel = DashboardViewModel(scheduleRepository)
        advanceUntilIdle()

        // Then
        val state = viewModel.uiState.value
        assertEquals(3, state.schedules.size)
        assertEquals(Priority.HIGH, state.schedules[0].priority)
        assertEquals(Priority.MEDIUM, state.schedules[1].priority)
        assertEquals(Priority.LOW, state.schedules[2].priority)
    }

    @Test
    fun `schedules with categories are loaded correctly`() = runTest {
        // Given
        val today = LocalDate.now()
        val category = Category(
            id = 1,
            name = "Work",
            color = 0xFF0000,
            createdAt = LocalDateTime.now()
        )
        val schedules = listOf(
            createSchedule(id = 1, title = "Work Task", category = category),
            createSchedule(id = 2, title = "Personal Task", category = null)
        )
        whenever(scheduleRepository.getSchedulesByDate(today)).thenReturn(flowOf(schedules))

        // When
        viewModel = DashboardViewModel(scheduleRepository)
        advanceUntilIdle()

        // Then
        val state = viewModel.uiState.value
        assertEquals(2, state.schedules.size)
        assertEquals("Work", state.schedules[0].category?.name)
        assertNull(state.schedules[1].category)
    }

    @Test
    fun `completed schedules are loaded correctly`() = runTest {
        // Given
        val today = LocalDate.now()
        val schedules = listOf(
            createSchedule(id = 1, title = "Completed Task", isCompleted = true),
            createSchedule(id = 2, title = "Pending Task", isCompleted = false)
        )
        whenever(scheduleRepository.getSchedulesByDate(today)).thenReturn(flowOf(schedules))

        // When
        viewModel = DashboardViewModel(scheduleRepository)
        advanceUntilIdle()

        // Then
        val state = viewModel.uiState.value
        assertEquals(2, state.schedules.size)
        assertTrue(state.schedules[0].isCompleted)
        assertFalse(state.schedules[1].isCompleted)
    }

    // Helper function
    private fun createSchedule(
        id: Long = 1,
        title: String = "Test Schedule",
        time: LocalTime = LocalTime.of(10, 0),
        priority: Priority = Priority.MEDIUM,
        category: Category? = null,
        isCompleted: Boolean = false
    ): Schedule {
        return Schedule(
            id = id,
            title = title,
            description = "Test description",
            date = LocalDate.now(),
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
}
