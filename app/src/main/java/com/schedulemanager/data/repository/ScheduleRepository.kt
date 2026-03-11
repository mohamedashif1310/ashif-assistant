package com.schedulemanager.data.repository

import com.schedulemanager.data.model.Priority
import com.schedulemanager.data.model.Schedule
import kotlinx.coroutines.flow.Flow
import java.time.LocalDate

interface ScheduleRepository {
    fun getAllSchedules(): Flow<List<Schedule>>
    fun getScheduleById(id: Long): Flow<Schedule?>
    fun getSchedulesByDate(date: LocalDate): Flow<List<Schedule>>
    fun getSchedulesByDateRange(startDate: LocalDate, endDate: LocalDate): Flow<List<Schedule>>
    fun searchSchedules(query: String): Flow<List<Schedule>>
    suspend fun insertSchedule(schedule: Schedule): Long
    suspend fun updateSchedule(schedule: Schedule)
    suspend fun deleteSchedule(schedule: Schedule)
    suspend fun markScheduleComplete(scheduleId: Long, isComplete: Boolean)
    suspend fun deleteFutureRecurringInstances(parentId: Long, fromDate: LocalDate)
    suspend fun deleteAllRecurringInstances(parentId: Long)
    fun getFilteredSchedules(
        dateRange: Pair<LocalDate, LocalDate>?,
        priorities: List<Priority>?,
        categories: List<Long>?,
        isCompleted: Boolean?
    ): Flow<List<Schedule>>
}
