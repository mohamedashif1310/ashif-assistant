package com.schedulemanager.data.local.dao

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import com.schedulemanager.data.local.entity.ScheduleEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface ScheduleDao {
    @Query("SELECT * FROM schedules ORDER BY date DESC, time DESC")
    fun getAllSchedules(): Flow<List<ScheduleEntity>>
    
    @Query("SELECT * FROM schedules WHERE id = :id")
    fun getScheduleById(id: Long): Flow<ScheduleEntity?>
    
    @Query("SELECT * FROM schedules WHERE date = :date ORDER BY time ASC")
    fun getSchedulesByDate(date: Long): Flow<List<ScheduleEntity>>
    
    @Query("SELECT * FROM schedules WHERE date BETWEEN :startDate AND :endDate ORDER BY date ASC, time ASC")
    fun getSchedulesByDateRange(startDate: Long, endDate: Long): Flow<List<ScheduleEntity>>
    
    @Query("SELECT * FROM schedules WHERE title LIKE '%' || :query || '%' OR description LIKE '%' || :query || '%'")
    fun searchSchedules(query: String): Flow<List<ScheduleEntity>>
    
    @Query("""
        SELECT * FROM schedules WHERE 
        (:startDate IS NULL OR date >= :startDate) AND 
        (:endDate IS NULL OR date <= :endDate) AND 
        (:isCompleted IS NULL OR is_completed = :isCompleted) 
        ORDER BY date DESC, time DESC
    """)
    fun getFilteredSchedules(
        startDate: Long?,
        endDate: Long?,
        isCompleted: Boolean?
    ): Flow<List<ScheduleEntity>>
    
    @Query("""
        SELECT * FROM schedules WHERE 
        priority IN (:priorities)
        ORDER BY date DESC, time DESC
    """)
    fun getSchedulesByPriorities(priorities: List<String>): Flow<List<ScheduleEntity>>
    
    @Query("""
        SELECT * FROM schedules WHERE 
        category_id IN (:categoryIds)
        ORDER BY date DESC, time DESC
    """)
    fun getSchedulesByCategories(categoryIds: List<Long>): Flow<List<ScheduleEntity>>
    
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(schedule: ScheduleEntity): Long
    
    @Update
    suspend fun update(schedule: ScheduleEntity)
    
    @Delete
    suspend fun delete(schedule: ScheduleEntity)
    
    @Query("UPDATE schedules SET is_completed = :isCompleted WHERE id = :scheduleId")
    suspend fun updateCompletionStatus(scheduleId: Long, isCompleted: Boolean)
    
    @Query("DELETE FROM schedules WHERE parent_schedule_id = :parentId AND date >= :fromDate")
    suspend fun deleteFutureRecurringInstances(parentId: Long, fromDate: Long)
    
    @Query("DELETE FROM schedules WHERE parent_schedule_id = :parentId")
    suspend fun deleteAllRecurringInstances(parentId: Long)
}
