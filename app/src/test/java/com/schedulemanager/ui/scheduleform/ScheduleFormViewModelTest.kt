package com.schedulemanager.ui.scheduleform

import com.schedulemanager.data.model.Category
import com.schedulemanager.data.model.Priority
import com.schedulemanager.data.model.RecurrencePattern
import com.schedulemanager.data.model.Schedule
import com.schedulemanager.data.repository.CategoryRepository
import com.schedulemanager.data.repository.ScheduleRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.*
import org.junit.After
import org.junit.Assert.*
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
class ScheduleFormViewModelTest {

    private lateinit var viewModel: ScheduleFormViewModel
    private lateinit var scheduleRepository: ScheduleRepository
    private lateinit var categoryRepository: CategoryRepository
    private val testDispatcher = StandardTestDispatcher()

    private val testCategory = Category(
        id = 1L,
        name = "Work",
        color = 0xFF0000FF.toInt(),
        createdAt = LocalDateTime.now()
    )

    private val testSchedule = Schedule(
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

    @Before
    fun setup() {
        Dispatchers.setMain(testDispatcher)
        scheduleRepository = mock()
        categoryRepository = mock()

        whenever(categoryRepository.getAllCategories())
            .thenReturn(flowOf(listOf(testCategory)))
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun `initial state should have default values`() = runTest {
        viewModel = ScheduleFormViewModel(scheduleRepository, categoryRepository)
        advanceUntilIdle()

        val uiState = viewModel.uiState.value
        assertEquals("", uiState.title)
        assertEquals("", uiState.description)
        assertEquals(Priority.MEDIUM, uiState.priority)
        assertNull(uiState.categoryId)
        assertEquals(RecurrencePattern.NONE, uiState.recurrencePattern)
        assertNull(uiState.recurrenceEndDate)
        assertFalse(uiState.isSaving)
        assertFalse(uiState.saveSuccess)
    }

    @Test
    fun `loadSchedule should populate form with schedule data`() = runTest {
        whenever(scheduleRepository.getScheduleById(1L))
            .thenReturn(flowOf(testSchedule))

        viewModel = ScheduleFormViewModel(scheduleRepository, categoryRepository)
        advanceUntilIdle()

        viewModel.loadSchedule(1L)
        advanceUntilIdle()

        val uiState = viewModel.uiState.value
        assertEquals(1L, uiState.scheduleId)
        assertEquals("Meeting", uiState.title)
        assertEquals("Team meeting", uiState.description)
        assertEquals(LocalDate.of(2024, 1, 15), uiState.date)
        assertEquals(LocalTime.of(10, 0), uiState.time)
        assertEquals(Priority.HIGH, uiState.priority)
        assertEquals(1L, uiState.categoryId)
    }

    @Test
    fun `updateTitle should update title and clear validation error`() = runTest {
        viewModel = ScheduleFormViewModel(scheduleRepository, categoryRepository)
        advanceUntilIdle()

        viewModel.updateTitle("New Title")

        val uiState = viewModel.uiState.value
        assertEquals("New Title", uiState.title)
        assertFalse(uiState.validationErrors.containsKey("title"))
    }

    @Test
    fun `updateDescription should update description`() = runTest {
        viewModel = ScheduleFormViewModel(scheduleRepository, categoryRepository)
        advanceUntilIdle()

        viewModel.updateDescription("New Description")

        val uiState = viewModel.uiState.value
        assertEquals("New Description", uiState.description)
    }

    @Test
    fun `updateDate should update date and clear validation error`() = runTest {
        viewModel = ScheduleFormViewModel(scheduleRepository, categoryRepository)
        advanceUntilIdle()

        val newDate = LocalDate.of(2024, 2, 1)
        viewModel.updateDate(newDate)

        val uiState = viewModel.uiState.value
        assertEquals(newDate, uiState.date)
        assertFalse(uiState.validationErrors.containsKey("date"))
    }

    @Test
    fun `updateTime should update time`() = runTest {
        viewModel = ScheduleFormViewModel(scheduleRepository, categoryRepository)
        advanceUntilIdle()

        val newTime = LocalTime.of(14, 30)
        viewModel.updateTime(newTime)

        val uiState = viewModel.uiState.value
        assertEquals(newTime, uiState.time)
    }

    @Test
    fun `updatePriority should update priority`() = runTest {
        viewModel = ScheduleFormViewModel(scheduleRepository, categoryRepository)
        advanceUntilIdle()

        viewModel.updatePriority(Priority.LOW)

        val uiState = viewModel.uiState.value
        assertEquals(Priority.LOW, uiState.priority)
    }

    @Test
    fun `updateCategory should update category`() = runTest {
        viewModel = ScheduleFormViewModel(scheduleRepository, categoryRepository)
        advanceUntilIdle()

        viewModel.updateCategory(1L)

        val uiState = viewModel.uiState.value
        assertEquals(1L, uiState.categoryId)
    }

    @Test
    fun `updateRecurrence should update recurrence pattern and end date`() = runTest {
        viewModel = ScheduleFormViewModel(scheduleRepository, categoryRepository)
        advanceUntilIdle()

        val endDate = LocalDate.now().plusMonths(1)
        viewModel.updateRecurrence(RecurrencePattern.WEEKLY, endDate)

        val uiState = viewModel.uiState.value
        assertEquals(RecurrencePattern.WEEKLY, uiState.recurrencePattern)
        assertEquals(endDate, uiState.recurrenceEndDate)
    }

    @Test
    fun `validateForm should return error when title is empty`() = runTest {
        viewModel = ScheduleFormViewModel(scheduleRepository, categoryRepository)
        advanceUntilIdle()

        val result = viewModel.validateForm()

        assertFalse(result.isValid)
        assertTrue(result.errors.containsKey("title"))
        assertEquals("Title is required", result.errors["title"])
    }

    @Test
    fun `validateForm should return error when title exceeds 100 characters`() = runTest {
        viewModel = ScheduleFormViewModel(scheduleRepository, categoryRepository)
        advanceUntilIdle()

        viewModel.updateTitle("a".repeat(101))
        val result = viewModel.validateForm()

        assertFalse(result.isValid)
        assertTrue(result.errors.containsKey("title"))
        assertEquals("Title must not exceed 100 characters", result.errors["title"])
    }

    @Test
    fun `validateForm should return error when description exceeds 500 characters`() = runTest {
        viewModel = ScheduleFormViewModel(scheduleRepository, categoryRepository)
        advanceUntilIdle()

        viewModel.updateTitle("Valid Title")
        viewModel.updateDescription("a".repeat(501))
        val result = viewModel.validateForm()

        assertFalse(result.isValid)
        assertTrue(result.errors.containsKey("description"))
        assertEquals("Description must not exceed 500 characters", result.errors["description"])
    }

    @Test
    fun `validateForm should return error when recurrence end date is missing`() = runTest {
        viewModel = ScheduleFormViewModel(scheduleRepository, categoryRepository)
        advanceUntilIdle()

        viewModel.updateTitle("Valid Title")
        viewModel.updateRecurrence(RecurrencePattern.DAILY, null)
        val result = viewModel.validateForm()

        assertFalse(result.isValid)
        assertTrue(result.errors.containsKey("recurrenceEndDate"))
        assertEquals("End date is required for recurring schedules", result.errors["recurrenceEndDate"])
    }

    @Test
    fun `validateForm should return error when recurrence end date is before start date`() = runTest {
        viewModel = ScheduleFormViewModel(scheduleRepository, categoryRepository)
        advanceUntilIdle()

        viewModel.updateTitle("Valid Title")
        viewModel.updateDate(LocalDate.of(2024, 2, 1))
        viewModel.updateRecurrence(RecurrencePattern.DAILY, LocalDate.of(2024, 1, 1))
        val result = viewModel.validateForm()

        assertFalse(result.isValid)
        assertTrue(result.errors.containsKey("recurrenceEndDate"))
        assertEquals("End date must be after start date", result.errors["recurrenceEndDate"])
    }

    @Test
    fun `validateForm should return success when all fields are valid`() = runTest {
        viewModel = ScheduleFormViewModel(scheduleRepository, categoryRepository)
        advanceUntilIdle()

        viewModel.updateTitle("Valid Title")
        viewModel.updateDescription("Valid Description")
        val result = viewModel.validateForm()

        assertTrue(result.isValid)
        assertTrue(result.errors.isEmpty())
    }

    @Test
    fun `saveSchedule should insert new schedule when scheduleId is null`() = runTest {
        whenever(scheduleRepository.insertSchedule(any())).thenReturn(1L)

        viewModel = ScheduleFormViewModel(scheduleRepository, categoryRepository)
        advanceUntilIdle()

        viewModel.updateTitle("New Schedule")
        viewModel.saveSchedule()
        advanceUntilIdle()

        verify(scheduleRepository).insertSchedule(any())
        assertTrue(viewModel.uiState.value.saveSuccess)
    }

    @Test
    fun `saveSchedule should update existing schedule when scheduleId is not null`() = runTest {
        val nonRecurringSchedule = testSchedule.copy(
            recurrencePattern = RecurrencePattern.NONE,
            parentScheduleId = null
        )
        
        whenever(scheduleRepository.getScheduleById(1L))
            .thenReturn(flowOf(nonRecurringSchedule))
        // Mock getAllCategories for the save operation
        whenever(categoryRepository.getAllCategories())
            .thenReturn(flowOf(listOf(testCategory)))
        // Mock updateSchedule as a suspend function
        whenever(scheduleRepository.updateSchedule(any())).thenAnswer {
            // Do nothing, just return
        }

        viewModel = ScheduleFormViewModel(scheduleRepository, categoryRepository)
        advanceUntilIdle()

        viewModel.loadSchedule(1L)
        advanceUntilIdle()

        // Verify the schedule was loaded
        val stateAfterLoad = viewModel.uiState.value
        assertEquals(1L, stateAfterLoad.scheduleId)
        assertFalse(stateAfterLoad.isRecurringInstance)
        assertEquals("Meeting", stateAfterLoad.title)

        viewModel.updateTitle("Updated Title")
        viewModel.saveSchedule()
        advanceUntilIdle()

        // Check if there was an error
        val finalState = viewModel.uiState.value
        assertNull("Error occurred: ${finalState.error}", finalState.error)
        assertTrue("Save was not successful", finalState.saveSuccess)
        verify(scheduleRepository).updateSchedule(any())
    }

    @Test
    fun `saveSchedule should not save when validation fails`() = runTest {
        viewModel = ScheduleFormViewModel(scheduleRepository, categoryRepository)
        advanceUntilIdle()

        // Don't set title (validation will fail)
        viewModel.saveSchedule()
        advanceUntilIdle()

        assertFalse(viewModel.uiState.value.saveSuccess)
        assertTrue(viewModel.uiState.value.validationErrors.containsKey("title"))
    }
}
