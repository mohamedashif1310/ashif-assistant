package com.schedulemanager.data.local.entity

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "schedules",
    foreignKeys = [
        ForeignKey(
            entity = CategoryEntity::class,
            parentColumns = ["id"],
            childColumns = ["category_id"],
            onDelete = ForeignKey.SET_NULL
        )
    ],
    indices = [Index("category_id"), Index("date"), Index("is_completed")]
)
data class ScheduleEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    
    @ColumnInfo(name = "title")
    val title: String,
    
    @ColumnInfo(name = "description")
    val description: String,
    
    @ColumnInfo(name = "date")
    val date: Long, // Stored as epoch day
    
    @ColumnInfo(name = "time")
    val time: Int, // Stored as seconds since midnight
    
    @ColumnInfo(name = "priority")
    val priority: String, // HIGH, MEDIUM, LOW
    
    @ColumnInfo(name = "category_id")
    val categoryId: Long?,
    
    @ColumnInfo(name = "is_completed")
    val isCompleted: Boolean = false,
    
    @ColumnInfo(name = "recurrence_pattern")
    val recurrencePattern: String?, // NONE, DAILY, WEEKLY, MONTHLY
    
    @ColumnInfo(name = "recurrence_end_date")
    val recurrenceEndDate: Long?, // Stored as epoch day
    
    @ColumnInfo(name = "parent_schedule_id")
    val parentScheduleId: Long?, // For recurring schedule instances
    
    @ColumnInfo(name = "created_at")
    val createdAt: Long = System.currentTimeMillis(),
    
    @ColumnInfo(name = "updated_at")
    val updatedAt: Long = System.currentTimeMillis()
)
