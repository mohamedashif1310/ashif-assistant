package com.schedulemanager.data.repository

import com.schedulemanager.data.local.dao.CategoryDao
import com.schedulemanager.data.local.dao.ScheduleDao
import com.schedulemanager.data.local.entity.CategoryEntity
import com.schedulemanager.data.local.entity.ScheduleEntity
import com.schedulemanager.data.model.Category
import com.schedulemanager.data.model.Priority
import com.schedulemanager.data.model.RecurrencePattern
import com.schedulemanager.data.model.Schedule
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import javax.inject.Inject

class ScheduleRepositoryImpl @Inject constructor(
    private val scheduleDao: ScheduleDao,
    private val categoryDao: CategoryDao
) : ScheduleRepository {

    override fun getAllSchedules(): Flow<List<Schedule>> {
        return scheduleDao.getAllSchedules().map { entities ->
            entities.map { entity -> entity.toDomainModel(null) }
        }
    }

    override fun getScheduleById(id: Long): Flow<Schedule?> {
        return scheduleDao.getScheduleById(id).map { entity ->
            entity?.toDomainModel(null)
        }
    }

    override fun getSchedulesByDate(date: LocalDate): Flow<List<Schedule>> {
        return scheduleDao.getSchedulesByDate(date.toEpochDay()).map { entities ->
            entities.map { entity -> entity.toDomainModel(null) }
        }
    }

    override fun getSchedulesByDateRange(
        startDate: LocalDate,
        endDate: LocalDate
    ): Flow<List<Schedule>> {
        return scheduleDao.getSchedulesByDateRange(
            startDate.toEpochDay(),
            endDate.toEpochDay()
        ).map { entities ->
            entities.map { entity -> entity.toDomainModel(null) }
        }
    }

    override fun searchSchedules(query: String): Flow<List<Schedule>> {
        return scheduleDao.searchSchedules(query).map { entities ->
            entities.map { entity -> entity.toDomainModel(null) }
        }
    }

    override suspend fun insertSchedule(schedule: Schedule): Long {
        // If this is a recurring schedule, generate instances
        if (schedule.recurrencePattern != RecurrencePattern.NONE && schedule.recurrenceEndDate != null) {
            return insertRecurringSchedule(schedule)
        }
        
        // Insert single schedule
        val entity = schedule.toEntity()
        return scheduleDao.insert(entity)
    }

    override suspend fun updateSchedule(schedule: Schedule) {
        val entity = schedule.toEntity()
        scheduleDao.update(entity)
    }

    override suspend fun deleteSchedule(schedule: Schedule) {
        val entity = schedule.toEntity()
        scheduleDao.delete(entity)
    }

    override suspend fun markScheduleComplete(scheduleId: Long, isComplete: Boolean) {
        scheduleDao.updateCompletionStatus(scheduleId, isComplete)
    }

    override suspend fun deleteFutureRecurringInstances(parentId: Long, fromDate: LocalDate) {
        scheduleDao.deleteFutureRecurringInstances(parentId, fromDate.toEpochDay())
    }

    override suspend fun deleteAllRecurringInstances(parentId: Long) {
        scheduleDao.deleteAllRecurringInstances(parentId)
    }

    override fun getFilteredSchedules(
        dateRange: Pair<LocalDate, LocalDate>?,
        priorities: List<Priority>?,
        categories: List<Long>?,
        isCompleted: Boolean?
    ): Flow<List<Schedule>> {
        // Start with base query
        val baseFlow = scheduleDao.getFilteredSchedules(
            startDate = dateRange?.first?.toEpochDay(),
            endDate = dateRange?.second?.toEpochDay(),
            isCompleted = isCompleted
        )

        return baseFlow.map { entities ->
            var filtered = entities.map { it.toDomainModel(null) }

            // Apply priority filter
            if (!priorities.isNullOrEmpty()) {
                filtered = filtered.filter { it.priority in priorities }
            }

            // Apply category filter
            if (!categories.isNullOrEmpty()) {
                filtered = filtered.filter { schedule ->
                    schedule.category?.id in categories
                }
            }

            filtered
        }
    }

    /**
     * Inserts a recurring schedule by generating individual instances
     * up to 1 year in advance or until the specified end date.
     */
    private suspend fun insertRecurringSchedule(schedule: Schedule): Long {
        // Insert the parent schedule first
        val parentEntity = schedule.toEntity()
        val parentId = scheduleDao.insert(parentEntity)

        // Generate recurring instances
        val instances = generateRecurringInstances(
            schedule.copy(id = parentId),
            schedule.recurrencePattern,
            schedule.recurrenceEndDate!!
        )

        // Insert all instances
        instances.forEach { instance ->
            val instanceEntity = instance.copy(parentScheduleId = parentId).toEntity()
            scheduleDao.insert(instanceEntity)
        }

        return parentId
    }

    /**
     * Generates recurring schedule instances based on the recurrence pattern.
     * Generates up to 1 year in advance or until the end date, whichever comes first.
     */
    private fun generateRecurringInstances(
        baseSchedule: Schedule,
        pattern: RecurrencePattern,
        endDate: LocalDate
    ): List<Schedule> {
        val instances = mutableListOf<Schedule>()
        val maxDate = minOf(endDate, baseSchedule.date.plusYears(1))
        var currentDate = baseSchedule.date

        when (pattern) {
            RecurrencePattern.DAILY -> {
                currentDate = currentDate.plusDays(1)
                while (currentDate <= maxDate) {
                    instances.add(createInstance(baseSchedule, currentDate))
                    currentDate = currentDate.plusDays(1)
                }
            }
            RecurrencePattern.WEEKLY -> {
                currentDate = currentDate.plusWeeks(1)
                while (currentDate <= maxDate) {
                    instances.add(createInstance(baseSchedule, currentDate))
                    currentDate = currentDate.plusWeeks(1)
                }
            }
            RecurrencePattern.MONTHLY -> {
                currentDate = currentDate.plusMonths(1)
                while (currentDate <= maxDate) {
                    instances.add(createInstance(baseSchedule, currentDate))
                    currentDate = currentDate.plusMonths(1)
                }
            }
            RecurrencePattern.NONE -> {
                // No instances to generate
            }
        }

        return instances
    }

    /**
     * Creates a new schedule instance with the given date.
     */
    private fun createInstance(baseSchedule: Schedule, date: LocalDate): Schedule {
        return baseSchedule.copy(
            id = 0, // New instance gets auto-generated ID
            date = date,
            createdAt = LocalDateTime.now(),
            updatedAt = LocalDateTime.now()
        )
    }

    /**
     * Converts a ScheduleEntity to a Schedule domain model.
     * Category is passed as parameter to avoid suspend function in map.
     */
    private fun ScheduleEntity.toDomainModel(category: Category?): Schedule {
        return Schedule(
            id = this.id,
            title = this.title,
            description = this.description,
            date = LocalDate.ofEpochDay(this.date),
            time = LocalTime.ofSecondOfDay(this.time.toLong()),
            priority = Priority.valueOf(this.priority),
            category = category,
            isCompleted = this.isCompleted,
            recurrencePattern = this.recurrencePattern?.let { RecurrencePattern.valueOf(it) }
                ?: RecurrencePattern.NONE,
            recurrenceEndDate = this.recurrenceEndDate?.let { LocalDate.ofEpochDay(it) },
            parentScheduleId = this.parentScheduleId,
            createdAt = LocalDateTime.ofInstant(
                java.time.Instant.ofEpochMilli(this.createdAt),
                java.time.ZoneId.systemDefault()
            ),
            updatedAt = LocalDateTime.ofInstant(
                java.time.Instant.ofEpochMilli(this.updatedAt),
                java.time.ZoneId.systemDefault()
            )
        )
    }

    /**
     * Converts a CategoryEntity to a Category domain model.
     */
    private fun CategoryEntity.toDomainModel(): Category {
        return Category(
            id = this.id,
            name = this.name,
            color = this.color,
            createdAt = LocalDateTime.ofInstant(
                java.time.Instant.ofEpochMilli(this.createdAt),
                java.time.ZoneId.systemDefault()
            )
        )
    }

    /**
     * Converts a Schedule domain model to a ScheduleEntity.
     */
    private fun Schedule.toEntity(): ScheduleEntity {
        return ScheduleEntity(
            id = this.id,
            title = this.title,
            description = this.description,
            date = this.date.toEpochDay(),
            time = this.time.toSecondOfDay(),
            priority = this.priority.name,
            categoryId = this.category?.id,
            isCompleted = this.isCompleted,
            recurrencePattern = if (this.recurrencePattern != RecurrencePattern.NONE) {
                this.recurrencePattern.name
            } else null,
            recurrenceEndDate = this.recurrenceEndDate?.toEpochDay(),
            parentScheduleId = this.parentScheduleId,
            createdAt = this.createdAt.atZone(java.time.ZoneId.systemDefault())
                .toInstant().toEpochMilli(),
            updatedAt = this.updatedAt.atZone(java.time.ZoneId.systemDefault())
                .toInstant().toEpochMilli()
        )
    }
}
