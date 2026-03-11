package com.schedulemanager.data.local.database

import androidx.room.Database
import androidx.room.RoomDatabase
import androidx.room.TypeConverters
import com.schedulemanager.data.local.dao.CategoryDao
import com.schedulemanager.data.local.dao.ScheduleDao
import com.schedulemanager.data.local.entity.CategoryEntity
import com.schedulemanager.data.local.entity.Converters
import com.schedulemanager.data.local.entity.ScheduleEntity

@Database(
    entities = [ScheduleEntity::class, CategoryEntity::class],
    version = 1,
    exportSchema = false
)
@TypeConverters(Converters::class)
abstract class AppDatabase : RoomDatabase() {
    abstract fun scheduleDao(): ScheduleDao
    abstract fun categoryDao(): CategoryDao
}
