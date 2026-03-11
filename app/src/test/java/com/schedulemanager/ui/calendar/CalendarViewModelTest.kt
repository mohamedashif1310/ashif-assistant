package com.schedulemanager.ui.calendar

import com.schedulemanager.data.model.Category
import com.schedulemanager.data.model.Priority
import com.schedulemanager.data.model.RecurrencePattern
import com.schedulemanager.data.model.Schedule
import com.schedulemanager.data.repository.ScheduleRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.*
import org.junit.After
import org.junit.Assert.*
import org.junit.Before
import org.junit.Test
import org.mockito.kotlin.mock
import org.mockito.kotlin.verify
import org.mockito.kotlin.whenever
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.YearMonth

@OptIn(ExperimentalCoroutinesApi::class)
class CalendarViewModelTest {

    private lateinit var viewModel: CalendarViewModel
    private lateinit var scheduleRepository: ScheduleRepository
    private val testDispatcher = StandardTestDispatcher()

    private val testCategory = Category(
        id = 1L,
        name = "Work",
        color = 0xFF0000FF.toInt(),
        createdAt = LocalDateTime.now()
    )

    private val testSchedule1 = Schedule(
        id = 1L,
        title = "Meeting",
        description = "Team meeting",
        date = LocalDate.of(2024, 1, 15),
        time = LocalTime.of(10, 0),
        priority = Priority.HIGH,
        category = testCategory,
        isCompleted = false,
        recurrencePattern = RecurrencePattern.NONE,
        recurrenceEndDate = null,
        parentScheduleId = null,
        createdAt = LocalDateTime.now(),
        updatedAt = LocalDateTime.now()
    )

    private val testSchedule2 = Schedule(
        id = 2L,
        title = "Lunch",
        description = "Team lunch",
        date = LocalDate.of(2024, 1, 15),
        time = LocalTime.of(12, 0),
        priority = Priority.MEDIUM,
        category = testCategory,
        isCompleted = false,
        recurrencePattern = RecurrencePattern.NONE,
        recurrenceEndDate = null,
        parentScheduleId = null,
        createdAt = LocalDateTime.now(),
        updatedAt = LocalDateTime.now()
    )

    private val testSchedule3 = Schedule(
        id = 3L,
        title = "Review",
        description = "Code review",
        date = LocalDate.of(2024, 1, 20),
        time = LocalTime.of(14, 0),
        priority = Priority.LOW,
        category = testCategory,
        isCompleted = false,
        recurrencePattern = RecurrencePattern.NONE,
        recurrenceEndDate = null,
        parentScheduleId = null,
        createdAt = LocalDateTime.now(),
        updatedAt = LocalDateTime.now()
    )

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
    fun `loadMonth should load schedules for the month and update datesWithSchedules`() = runTest {
        val yearMonth = YearMonth.of(2024, 1)
        val startDate = yearMonth.atDay(1)
        val endDate = yearMonth.atEndOfMonth()
        val schedules = listOf(testSchedule1, testSchedule2, testSchedule3)

        whenever(scheduleRepository.getSchedulesByDateRange(startDate, endDate))
            .thenReturn(flowOf(schedules))
        whenever(scheduleRepository.getSchedulesByDate(LocalDate.now()))
            .thenReturn(flowOf(emptyList()))

        viewModel = CalendarViewModel(scheduleRepository)
        advanceUntilIdle()

        viewModel.loadMonth(yearMonth)
        advanceUntilIdle()

        val uiState = viewModel.uiState.value
        assertEquals(yearMonth, uiState.currentMonth)
        assertEquals(2, uiState.datesWithSchedules.size)
        assertTrue(uiState.datesWithSchedules.contains(LocalDate.of(2024, 1, 15)))
        assertTrue(uiState.datesWithSchedules.contains(LocalDate.of(2024, 1, 20)))
        assertFalse(uiState.isLoading)
        assertNull(uiState.error)

        verify(scheduleRepository).getSchedulesByDateRange(startDate, endDate)
    }

    @Test
    fun `selectDate should load schedules for the selected date`() = runTest {
        val selectedDate = LocalDate.of(2024, 1, 15)
        val schedules = listOf(testSchedule1, testSchedule2)

        whenever(scheduleRepository.getSchedulesByDate(selectedDate))
            .thenReturn(flowOf(schedules))
        whenever(scheduleRepository.getSchedulesByDate(LocalDate.now()))
            .thenReturn(flowOf(emptyList()))
        whenever(scheduleRepository.getSchedulesByDateRange(YearMonth.now().atDay(1), YearMonth.now().atEndOfMonth()))
            .thenReturn(flowOf(emptyList()))

        viewModel = CalendarViewModel(scheduleRepository)
        advanceUntilIdle()

        viewModel.selectDate(selectedDate)
        advanceUntilIdle()

        val uiState = viewModel.uiState.value
        assertEquals(selectedDate, uiState.selectedDate)
        assertEquals(2, uiState.schedulesForSelectedDate.size)
        assertEquals("Meeting", uiState.schedulesForSelectedDate[0].title)
        assertEquals("Lunch", uiState.schedulesForSelectedDate[1].title)
        assertFalse(uiState.isLoading)

        verify(scheduleRepository).getSchedulesByDate(selectedDate)
    }

    @Test
    fun `getSchedulesForDate should return schedules for the given date`() = runTest {
        val selectedDate = LocalDate.of(2024, 1, 15)
        val schedules = listOf(testSchedule1, testSchedule2)

        whenever(scheduleRepository.getSchedulesByDate(selectedDate))
            .thenReturn(flowOf(schedules))
        whenever(scheduleRepository.getSchedulesByDate(LocalDate.now()))
            .thenReturn(flowOf(emptyList()))
        whenever(scheduleRepository.getSchedulesByDateRange(YearMonth.now().atDay(1), YearMonth.now().atEndOfMonth()))
            .thenReturn(flowOf(emptyList()))

        viewModel = CalendarViewModel(scheduleRepository)
        advanceUntilIdle()

        viewModel.selectDate(selectedDate)
        advanceUntilIdle()

        val result = viewModel.getSchedulesForDate(selectedDate)
        assertEquals(2, result.size)
        assertEquals("Meeting", result[0].title)
        assertEquals("Lunch", result[1].title)
    }

    @Test
    fun `initial state should have current month and today's date`() = runTest {
        whenever(scheduleRepository.getSchedulesByDate(LocalDate.now()))
            .thenReturn(flowOf(emptyList()))
        whenever(scheduleRepository.getSchedulesByDateRange(YearMonth.now().atDay(1), YearMonth.now().atEndOfMonth()))
            .thenReturn(flowOf(emptyList()))

        viewModel = CalendarViewModel(scheduleRepository)
        advanceUntilIdle()

        val uiState = viewModel.uiState.value
        assertEquals(YearMonth.now(), uiState.currentMonth)
        assertEquals(LocalDate.now(), uiState.selectedDate)
    }

    @Test
    fun `loadMonth should set loading state correctly`() = runTest {
        val yearMonth = YearMonth.of(2024, 1)
        val startDate = yearMonth.atDay(1)
        val endDate = yearMonth.atEndOfMonth()

        whenever(scheduleRepository.getSchedulesByDateRange(startDate, endDate))
            .thenReturn(flowOf(emptyList()))
        whenever(scheduleRepository.getSchedulesByDate(LocalDate.now()))
            .thenReturn(flowOf(emptyList()))
        whenever(scheduleRepository.getSchedulesByDateRange(YearMonth.now().atDay(1), YearMonth.now().atEndOfMonth()))
            .thenReturn(flowOf(emptyList()))

        viewModel = CalendarViewModel(scheduleRepository)
        advanceUntilIdle()

        viewModel.loadMonth(yearMonth)
        advanceUntilIdle()

        assertFalse(viewModel.uiState.value.isLoading)
    }

    @Test
    fun `loadMonth should handle error correctly`() = runTest {
        val yearMonth = YearMonth.of(2024, 1)
        val startDate = yearMonth.atDay(1)
        val endDate = yearMonth.atEndOfMonth()
        val errorMessage = "Failed to load schedules"

        val errorFlow = kotlinx.coroutines.flow.flow<List<Schedule>> {
            throw Exception(errorMessage)
        }

        whenever(scheduleRepository.getSchedulesByDateRange(startDate, endDate))
            .thenReturn(errorFlow)
        whenever(scheduleRepository.getSchedulesByDate(LocalDate.now()))
            .thenReturn(flowOf(emptyList()))
        whenever(scheduleRepository.getSchedulesByDateRange(YearMonth.now().atDay(1), YearMonth.now().atEndOfMonth()))
            .thenReturn(flowOf(emptyList()))

        viewModel = CalendarViewModel(scheduleRepository)
        advanceUntilIdle()

        viewModel.loadMonth(yearMonth)
        advanceUntilIdle()

        val uiState = viewModel.uiState.value
        assertFalse(uiState.isLoading)
        assertEquals(errorMessage, uiState.error)
    }

    @Test
    fun `loadMonth with empty schedules should have empty datesWithSchedules`() = runTest {
        val yearMonth = YearMonth.of(2024, 1)
        val startDate = yearMonth.atDay(1)
        val endDate = yearMonth.atEndOfMonth()

        whenever(scheduleRepository.getSchedulesByDateRange(startDate, endDate))
            .thenReturn(flowOf(emptyList()))
        whenever(scheduleRepository.getSchedulesByDate(LocalDate.now()))
            .thenReturn(flowOf(emptyList()))
        whenever(scheduleRepository.getSchedulesByDateRange(YearMonth.now().atDay(1), YearMonth.now().atEndOfMonth()))
            .thenReturn(flowOf(emptyList()))

        viewModel = CalendarViewModel(scheduleRepository)
        advanceUntilIdle()

        viewModel.loadMonth(yearMonth)
        advanceUntilIdle()

        val uiState = viewModel.uiState.value
        assertTrue(uiState.datesWithSchedules.isEmpty())
        assertEquals(yearMonth, uiState.currentMonth)
    }

    @Test
    fun `loadMonth should handle multiple schedules on same date`() = runTest {
        val yearMonth = YearMonth.of(2024, 1)
        val startDate = yearMonth.atDay(1)
        val endDate = yearMonth.atEndOfMonth()
        val schedules = listOf(testSchedule1, testSchedule2) // Both on Jan 15

        whenever(scheduleRepository.getSchedulesByDateRange(startDate, endDate))
            .thenReturn(flowOf(schedules))
        whenever(scheduleRepository.getSchedulesByDate(LocalDate.now()))
            .thenReturn(flowOf(emptyList()))
        whenever(scheduleRepository.getSchedulesByDateRange(YearMonth.now().atDay(1), YearMonth.now().atEndOfMonth()))
            .thenReturn(flowOf(emptyList()))

        viewModel = CalendarViewModel(scheduleRepository)
        advanceUntilIdle()

        viewModel.loadMonth(yearMonth)
        advanceUntilIdle()

        val uiState = viewModel.uiState.value
        assertEquals(1, uiState.datesWithSchedules.size)
        assertTrue(uiState.datesWithSchedules.contains(LocalDate.of(2024, 1, 15)))
    }

    @Test
    fun `selectDate should set loading state correctly`() = runTest {
        val selectedDate = LocalDate.of(2024, 1, 15)

        whenever(scheduleRepository.getSchedulesByDate(selectedDate))
            .thenReturn(flowOf(emptyList()))
        whenever(scheduleRepository.getSchedulesByDate(LocalDate.now()))
            .thenReturn(flowOf(emptyList()))
        whenever(scheduleRepository.getSchedulesByDateRange(YearMonth.now().atDay(1), YearMonth.now().atEndOfMonth()))
            .thenReturn(flowOf(emptyList()))

        viewModel = CalendarViewModel(scheduleRepository)
        advanceUntilIdle()

        viewModel.selectDate(selectedDate)
        advanceUntilIdle()

        assertFalse(viewModel.uiState.value.isLoading)
    }

    @Test
    fun `selectDate should handle error correctly`() = runTest {
        val selectedDate = LocalDate.of(2024, 1, 15)
        val errorMessage = "Failed to load schedules for selected date"

        val errorFlow = kotlinx.coroutines.flow.flow<List<Schedule>> {
            throw Exception(errorMessage)
        }

        whenever(scheduleRepository.getSchedulesByDate(selectedDate))
            .thenReturn(errorFlow)
        whenever(scheduleRepository.getSchedulesByDate(LocalDate.now()))
            .thenReturn(flowOf(emptyList()))
        whenever(scheduleRepository.getSchedulesByDateRange(YearMonth.now().atDay(1), YearMonth.now().atEndOfMonth()))
            .thenReturn(flowOf(emptyList()))

        viewModel = CalendarViewModel(scheduleRepository)
        advanceUntilIdle()

        viewModel.selectDate(selectedDate)
        advanceUntilIdle()

        val uiState = viewModel.uiState.value
        assertFalse(uiState.isLoading)
        assertEquals(errorMessage, uiState.error)
    }

    @Test
    fun `selectDate with empty schedules should have empty schedulesForSelectedDate`() = runTest {
        val selectedDate = LocalDate.of(2024, 1, 15)

        whenever(scheduleRepository.getSchedulesByDate(selectedDate))
            .thenReturn(flowOf(emptyList()))
        whenever(scheduleRepository.getSchedulesByDate(LocalDate.now()))
            .thenReturn(flowOf(emptyList()))
        whenever(scheduleRepository.getSchedulesByDateRange(YearMonth.now().atDay(1), YearMonth.now().atEndOfMonth()))
            .thenReturn(flowOf(emptyList()))

        viewModel = CalendarViewModel(scheduleRepository)
        advanceUntilIdle()

        viewModel.selectDate(selectedDate)
        advanceUntilIdle()

        val uiState = viewModel.uiState.value
        assertTrue(uiState.schedulesForSelectedDate.isEmpty())
        assertEquals(selectedDate, uiState.selectedDate)
    }

    @Test
    fun `selectDate should update selected date in state`() = runTest {
        val selectedDate = LocalDate.of(2024, 1, 20)

        whenever(scheduleRepository.getSchedulesByDate(selectedDate))
            .thenReturn(flowOf(listOf(testSchedule3)))
        whenever(scheduleRepository.getSchedulesByDate(LocalDate.now()))
            .thenReturn(flowOf(emptyList()))
        whenever(scheduleRepository.getSchedulesByDateRange(YearMonth.now().atDay(1), YearMonth.now().atEndOfMonth()))
            .thenReturn(flowOf(emptyList()))

        viewModel = CalendarViewModel(scheduleRepository)
        advanceUntilIdle()

        viewModel.selectDate(selectedDate)
        advanceUntilIdle()

        val uiState = viewModel.uiState.value
        assertEquals(selectedDate, uiState.selectedDate)
        verify(scheduleRepository).getSchedulesByDate(selectedDate)
    }

    @Test
    fun `getSchedulesForDate should return empty list when no schedules match`() = runTest {
        val selectedDate = LocalDate.of(2024, 1, 15)
        val differentDate = LocalDate.of(2024, 1, 20)

        whenever(scheduleRepository.getSchedulesByDate(selectedDate))
            .thenReturn(flowOf(listOf(testSchedule1, testSchedule2)))
        whenever(scheduleRepository.getSchedulesByDate(LocalDate.now()))
            .thenReturn(flowOf(emptyList()))
        whenever(scheduleRepository.getSchedulesByDateRange(YearMonth.now().atDay(1), YearMonth.now().atEndOfMonth()))
            .thenReturn(flowOf(emptyList()))

        viewModel = CalendarViewModel(scheduleRepository)
        advanceUntilIdle()

        viewModel.selectDate(selectedDate)
        advanceUntilIdle()

        val result = viewModel.getSchedulesForDate(differentDate)
        assertTrue(result.isEmpty())
    }

    @Test
    fun `loadMonth can be called multiple times with different months`() = runTest {
        val yearMonth1 = YearMonth.of(2024, 1)
        val yearMonth2 = YearMonth.of(2024, 2)

        whenever(scheduleRepository.getSchedulesByDateRange(yearMonth1.atDay(1), yearMonth1.atEndOfMonth()))
            .thenReturn(flowOf(listOf(testSchedule1)))
        whenever(scheduleRepository.getSchedulesByDateRange(yearMonth2.atDay(1), yearMonth2.atEndOfMonth()))
            .thenReturn(flowOf(listOf(testSchedule3)))
        whenever(scheduleRepository.getSchedulesByDate(LocalDate.now()))
            .thenReturn(flowOf(emptyList()))
        whenever(scheduleRepository.getSchedulesByDateRange(YearMonth.now().atDay(1), YearMonth.now().atEndOfMonth()))
            .thenReturn(flowOf(emptyList()))

        viewModel = CalendarViewModel(scheduleRepository)
        advanceUntilIdle()

        viewModel.loadMonth(yearMonth1)
        advanceUntilIdle()
        assertEquals(yearMonth1, viewModel.uiState.value.currentMonth)

        viewModel.loadMonth(yearMonth2)
        advanceUntilIdle()
        assertEquals(yearMonth2, viewModel.uiState.value.currentMonth)
    }

    @Test
    fun `selectDate can be called multiple times with different dates`() = runTest {
        val date1 = LocalDate.of(2024, 1, 15)
        val date2 = LocalDate.of(2024, 1, 20)

        whenever(scheduleRepository.getSchedulesByDate(date1))
            .thenReturn(flowOf(listOf(testSchedule1)))
        whenever(scheduleRepository.getSchedulesByDate(date2))
            .thenReturn(flowOf(listOf(testSchedule3)))
        whenever(scheduleRepository.getSchedulesByDate(LocalDate.now()))
            .thenReturn(flowOf(emptyList()))
        whenever(scheduleRepository.getSchedulesByDateRange(YearMonth.now().atDay(1), YearMonth.now().atEndOfMonth()))
            .thenReturn(flowOf(emptyList()))

        viewModel = CalendarViewModel(scheduleRepository)
        advanceUntilIdle()

        viewModel.selectDate(date1)
        advanceUntilIdle()
        assertEquals(date1, viewModel.uiState.value.selectedDate)
        assertEquals(1, viewModel.uiState.value.schedulesForSelectedDate.size)

        viewModel.selectDate(date2)
        advanceUntilIdle()
        assertEquals(date2, viewModel.uiState.value.selectedDate)
        assertEquals(1, viewModel.uiState.value.schedulesForSelectedDate.size)
    }

    @Test
    fun `loadMonth should clear previous error state`() = runTest {
        val yearMonth = YearMonth.of(2024, 1)
        val startDate = yearMonth.atDay(1)
        val endDate = yearMonth.atEndOfMonth()

        whenever(scheduleRepository.getSchedulesByDateRange(startDate, endDate))
            .thenReturn(flowOf(emptyList()))
        whenever(scheduleRepository.getSchedulesByDate(LocalDate.now()))
            .thenReturn(flowOf(emptyList()))
        whenever(scheduleRepository.getSchedulesByDateRange(YearMonth.now().atDay(1), YearMonth.now().atEndOfMonth()))
            .thenReturn(flowOf(emptyList()))

        viewModel = CalendarViewModel(scheduleRepository)
        advanceUntilIdle()

        viewModel.loadMonth(yearMonth)
        advanceUntilIdle()

        val uiState = viewModel.uiState.value
        assertNull(uiState.error)
    }

    @Test
    fun `schedules with different priorities are filtered correctly by date`() = runTest {
        val selectedDate = LocalDate.of(2024, 1, 15)
        val schedule1 = testSchedule1.copy(priority = Priority.HIGH)
        val schedule2 = testSchedule2.copy(priority = Priority.LOW)

        whenever(scheduleRepository.getSchedulesByDate(selectedDate))
            .thenReturn(flowOf(listOf(schedule1, schedule2)))
        whenever(scheduleRepository.getSchedulesByDate(LocalDate.now()))
            .thenReturn(flowOf(emptyList()))
        whenever(scheduleRepository.getSchedulesByDateRange(YearMonth.now().atDay(1), YearMonth.now().atEndOfMonth()))
            .thenReturn(flowOf(emptyList()))

        viewModel = CalendarViewModel(scheduleRepository)
        advanceUntilIdle()

        viewModel.selectDate(selectedDate)
        advanceUntilIdle()

        val uiState = viewModel.uiState.value
        assertEquals(2, uiState.schedulesForSelectedDate.size)
        assertEquals(Priority.HIGH, uiState.schedulesForSelectedDate[0].priority)
        assertEquals(Priority.LOW, uiState.schedulesForSelectedDate[1].priority)
    }
}
