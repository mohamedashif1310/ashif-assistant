package com.schedulemanager.data.local.dao

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.schedulemanager.data.local.database.AppDatabase
import com.schedulemanager.data.local.entity.ScheduleEntity
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.junit.Assert.*
import java.time.LocalDate
import java.time.LocalTime

@RunWith(AndroidJUnit4::class)
class ScheduleDaoTest {
    
    private lateinit var database: AppDatabase
    private lateinit var scheduleDao: ScheduleDao
    
    @Before
    fun setup() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        database = Room.inMemoryDatabaseBuilder(
            context,
            AppDatabase::class.java
        ).build()
        scheduleDao = database.scheduleDao()
    }
    
    @After
    fun teardown() {
        database.close()
    }
    
    @Test
    fun insertAndGetSchedule() = runTest {
        val schedule = ScheduleEntity(
            title = "Test Schedule",
            description = "Test Description",
            date = LocalDate.now().toEpochDay(),
            time = LocalTime.now().toSecondOfDay(),
            priority = "HIGH",
            categoryId = null,
            isCompleted = false,
            recurrencePattern = null,
            recurrenceEndDate = null,
            parentScheduleId = null
        )
        
        val id = scheduleDao.insert(schedule)
        val retrieved = scheduleDao.getScheduleById(id).first()
        
        assertNotNull(retrieved)
        assertEquals("Test Schedule", retrieved?.title)
        assertEquals("Test Description", retrieved?.description)
    }

    
    @Test
    fun searchSchedules() = runTest {
        val schedule1 = ScheduleEntity(
            title = "Meeting with team",
            description = "Discuss project",
            date = LocalDate.now().toEpochDay(),
            time = LocalTime.now().toSecondOfDay(),
            priority = "HIGH",
            categoryId = null,
            isCompleted = false,
            recurrencePattern = null,
            recurrenceEndDate = null,
            parentScheduleId = null
        )
        
        val schedule2 = ScheduleEntity(
            title = "Lunch break",
            description = "Team lunch",
            date = LocalDate.now().toEpochDay(),
            time = LocalTime.now().toSecondOfDay(),
            priority = "LOW",
            categoryId = null,
            isCompleted = false,
            recurrencePattern = null,
            recurrenceEndDate = null,
            parentScheduleId = null
        )
        
        scheduleDao.insert(schedule1)
        scheduleDao.insert(schedule2)
        
        val results = scheduleDao.searchSchedules("team").first()
        
        assertEquals(2, results.size)
        assertTrue(results.any { it.title.contains("team", ignoreCase = true) })
    }
    
    @Test
    fun updateCompletionStatus() = runTest {
        val schedule = ScheduleEntity(
            title = "Test Schedule",
            description = "Test Description",
            date = LocalDate.now().toEpochDay(),
            time = LocalTime.now().toSecondOfDay(),
            priority = "MEDIUM",
            categoryId = null,
            isCompleted = false,
            recurrencePattern = null,
            recurrenceEndDate = null,
            parentScheduleId = null
        )
        
        val id = scheduleDao.insert(schedule)
        scheduleDao.updateCompletionStatus(id, true)
        
        val updated = scheduleDao.getScheduleById(id).first()
        
        assertNotNull(updated)
        assertTrue(updated!!.isCompleted)
    }
    
    @Test
    fun getSchedulesByDate() = runTest {
        val today = LocalDate.now()
        val tomorrow = today.plusDays(1)
        
        val schedule1 = ScheduleEntity(
            title = "Today's Schedule",
            description = "Test",
            date = today.toEpochDay(),
            time = LocalTime.of(10, 0).toSecondOfDay(),
            priority = "HIGH",
            categoryId = null,
            isCompleted = false,
            recurrencePattern = null,
            recurrenceEndDate = null,
            parentScheduleId = null
        )
        
        val schedule2 = ScheduleEntity(
            title = "Tomorrow's Schedule",
            description = "Test",
            date = tomorrow.toEpochDay(),
            time = LocalTime.of(14, 0).toSecondOfDay(),
            priority = "LOW",
            categoryId = null,
            isCompleted = false,
            recurrencePattern = null,
            recurrenceEndDate = null,
            parentScheduleId = null
        )
        
        scheduleDao.insert(schedule1)
        scheduleDao.insert(schedule2)
        
        val todaySchedules = scheduleDao.getSchedulesByDate(today.toEpochDay()).first()
        
        assertEquals(1, todaySchedules.size)
        assertEquals("Today's Schedule", todaySchedules[0].title)
    }
}
