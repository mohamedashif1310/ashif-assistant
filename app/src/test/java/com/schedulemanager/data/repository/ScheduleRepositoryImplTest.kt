package com.schedulemanager.data.repository

import com.schedulemanager.data.local.dao.CategoryDao
import com.schedulemanager.data.local.dao.ScheduleDao
import com.schedulemanager.data.local.entity.CategoryEntity
import com.schedulemanager.data.local.entity.ScheduleEntity
import com.schedulemanager.data.model.Category
import com.schedulemanager.data.model.Priority
import com.schedulemanager.data.model.RecurrencePattern
import com.schedulemanager.data.model.Schedule
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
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

class ScheduleRepositoryImplTest {

    private lateinit var scheduleDao: ScheduleDao
    private lateinit var categoryDao: CategoryDao
    private lateinit var repository: ScheduleRepositoryImpl

    @Before
    fun setup() {
        scheduleDao = mock()
        categoryDao = mock()
        repository = ScheduleRepositoryImpl(scheduleDao, categoryDao)
    }

    @Test
    fun `getAllSchedules returns mapped domain models`() = runTest {
        // Given
        val entities = listOf(
            createScheduleEntity(id = 1, title = "Test 1"),
            createScheduleEntity(id = 2, title = "Test 2")
        )
        whenever(scheduleDao.getAllSchedules()).thenReturn(flowOf(entities))
        whenever(categoryDao.getCategoryById(any())).thenReturn(flowOf(null))

        // When
        val result = repository.getAllSchedules().first()

        // Then
        assertEquals(2, result.size)
        assertEquals("Test 1", result[0].title)
        assertEquals("Test 2", result[1].title)
    }

    @Test
    fun `getScheduleById returns single schedule`() = runTest {
        // Given
        val entity = createScheduleEntity(id = 1, title = "Test Schedule")
        whenever(scheduleDao.getScheduleById(1)).thenReturn(flowOf(entity))
        whenever(categoryDao.getCategoryById(any())).thenReturn(flowOf(null))

        // When
        val result = repository.getScheduleById(1).first()

        // Then
        assertNotNull(result)
        assertEquals("Test Schedule", result?.title)
    }

    @Test
    fun `getSchedulesByDate filters by date correctly`() = runTest {
        // Given
        val date = LocalDate.of(2024, 1, 15)
        val entities = listOf(createScheduleEntity(id = 1, title = "Test"))
        whenever(scheduleDao.getSchedulesByDate(date.toEpochDay())).thenReturn(flowOf(entities))
        whenever(categoryDao.getCategoryById(any())).thenReturn(flowOf(null))

        // When
        val result = repository.getSchedulesByDate(date).first()

        // Then
        assertEquals(1, result.size)
        verify(scheduleDao).getSchedulesByDate(date.toEpochDay())
    }

    @Test
    fun `searchSchedules returns filtered results`() = runTest {
        // Given
        val query = "meeting"
        val entities = listOf(createScheduleEntity(id = 1, title = "Team Meeting"))
        whenever(scheduleDao.searchSchedules(query)).thenReturn(flowOf(entities))
        whenever(categoryDao.getCategoryById(any())).thenReturn(flowOf(null))

        // When
        val result = repository.searchSchedules(query).first()

        // Then
        assertEquals(1, result.size)
        assertEquals("Team Meeting", result[0].title)
    }

    @Test
    fun `insertSchedule inserts single non-recurring schedule`() = runTest {
        // Given
        val schedule = createSchedule(recurrencePattern = RecurrencePattern.NONE)
        whenever(scheduleDao.insert(any())).thenReturn(1L)

        // When
        val id = repository.insertSchedule(schedule)

        // Then
        assertEquals(1L, id)
        verify(scheduleDao).insert(any())
    }

    @Test
    fun `markScheduleComplete updates completion status`() = runTest {
        // When
        repository.markScheduleComplete(1L, true)

        // Then
        verify(scheduleDao).updateCompletionStatus(1L, true)
    }

    @Test
    fun `getFilteredSchedules applies priority filter`() = runTest {
        // Given
        val entities = listOf(
            createScheduleEntity(id = 1, priority = "HIGH"),
            createScheduleEntity(id = 2, priority = "LOW")
        )
        whenever(scheduleDao.getFilteredSchedules(null, null, null))
            .thenReturn(flowOf(entities))
        whenever(categoryDao.getCategoryById(any())).thenReturn(flowOf(null))

        // When
        val result = repository.getFilteredSchedules(
            dateRange = null,
            priorities = listOf(Priority.HIGH),
            categories = null,
            isCompleted = null
        ).first()

        // Then
        assertEquals(1, result.size)
        assertEquals(Priority.HIGH, result[0].priority)
    }

    @Test
    fun `getFilteredSchedules applies category filter`() = runTest {
        // Given
        val categoryEntity = CategoryEntity(id = 1, name = "Work", color = 0xFF0000, createdAt = System.currentTimeMillis())
        val entities = listOf(
            createScheduleEntity(id = 1, categoryId = 1),
            createScheduleEntity(id = 2, categoryId = 2)
        )
        whenever(scheduleDao.getFilteredSchedules(null, null, null))
            .thenReturn(flowOf(entities))
        whenever(categoryDao.getCategoryById(1)).thenReturn(flowOf(categoryEntity))
        whenever(categoryDao.getCategoryById(2)).thenReturn(flowOf(null))

        // When
        val result = repository.getFilteredSchedules(
            dateRange = null,
            priorities = null,
            categories = listOf(1L),
            isCompleted = null
        ).first()

        // Then
        assertEquals(1, result.size)
        assertEquals(1L, result[0].category?.id)
    }

    @Test
    fun `recurring schedule generation creates daily instances`() = runTest {
        // Given
        val startDate = LocalDate.of(2024, 1, 1)
        val endDate = LocalDate.of(2024, 1, 5)
        val schedule = createSchedule(
            date = startDate,
            recurrencePattern = RecurrencePattern.DAILY,
            recurrenceEndDate = endDate
        )
        whenever(scheduleDao.insert(any())).thenReturn(1L)

        // When
        repository.insertSchedule(schedule)

        // Then
        // Should insert parent + 4 daily instances (Jan 2, 3, 4, 5)
        verify(scheduleDao, org.mockito.kotlin.times(5)).insert(any())
    }

    @Test
    fun `recurring schedule generation creates weekly instances`() = runTest {
        // Given
        val startDate = LocalDate.of(2024, 1, 1)
        val endDate = LocalDate.of(2024, 1, 29)
        val schedule = createSchedule(
            date = startDate,
            recurrencePattern = RecurrencePattern.WEEKLY,
            recurrenceEndDate = endDate
        )
        whenever(scheduleDao.insert(any())).thenReturn(1L)

        // When
        repository.insertSchedule(schedule)

        // Then
        // Should insert parent + 4 weekly instances
        verify(scheduleDao, org.mockito.kotlin.times(5)).insert(any())
    }

    @Test
    fun `recurring schedule generation creates monthly instances`() = runTest {
        // Given
        val startDate = LocalDate.of(2024, 1, 1)
        val endDate = LocalDate.of(2024, 6, 1)
        val schedule = createSchedule(
            date = startDate,
            recurrencePattern = RecurrencePattern.MONTHLY,
            recurrenceEndDate = endDate
        )
        whenever(scheduleDao.insert(any())).thenReturn(1L)

        // When
        repository.insertSchedule(schedule)

        // Then
        // Should insert parent + 5 monthly instances (Feb, Mar, Apr, May, Jun)
        verify(scheduleDao, org.mockito.kotlin.times(6)).insert(any())
    }

    @Test
    fun `recurring schedule generation respects 1 year limit`() = runTest {
        // Given
        val startDate = LocalDate.of(2024, 1, 1)
        val endDate = LocalDate.of(2026, 1, 1) // 2 years in future
        val schedule = createSchedule(
            date = startDate,
            recurrencePattern = RecurrencePattern.DAILY,
            recurrenceEndDate = endDate
        )
        whenever(scheduleDao.insert(any())).thenReturn(1L)

        // When
        repository.insertSchedule(schedule)

        // Then
        // Should only generate up to 1 year (365 days + parent = 366 inserts)
        verify(scheduleDao, org.mockito.kotlin.times(366)).insert(any())
    }

    // Helper functions
    private fun createScheduleEntity(
        id: Long = 1,
        title: String = "Test Schedule",
        priority: String = "MEDIUM",
        categoryId: Long? = null
    ): ScheduleEntity {
        return ScheduleEntity(
            id = id,
            title = title,
            description = "Test description",
            date = LocalDate.now().toEpochDay(),
            time = LocalTime.of(10, 0).toSecondOfDay(),
            priority = priority,
            categoryId = categoryId,
            isCompleted = false,
            recurrencePattern = null,
            recurrenceEndDate = null,
            parentScheduleId = null,
            createdAt = System.currentTimeMillis(),
            updatedAt = System.currentTimeMillis()
        )
    }

    private fun createSchedule(
        id: Long = 0,
        title: String = "Test Schedule",
        date: LocalDate = LocalDate.now(),
        recurrencePattern: RecurrencePattern = RecurrencePattern.NONE,
        recurrenceEndDate: LocalDate? = null
    ): Schedule {
        return Schedule(
            id = id,
            title = title,
            description = "Test description",
            date = date,
            time = LocalTime.of(10, 0),
            priority = Priority.MEDIUM,
            category = null,
            isCompleted = false,
            recurrencePattern = recurrencePattern,
            recurrenceEndDate = recurrenceEndDate,
            parentScheduleId = null,
            createdAt = LocalDateTime.now(),
            updatedAt = LocalDateTime.now()
        )
    }
}
