package com.schedulemanager.data.service

import android.content.Context
import android.os.Environment
import com.schedulemanager.data.model.Category
import com.schedulemanager.data.model.Schedule
import com.schedulemanager.data.repository.CategoryRepository
import com.schedulemanager.data.repository.ScheduleRepository
import kotlinx.coroutines.flow.first
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.io.File
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter

@Serializable
data class ExportData(
    val version: String = "1.0",
    val timestamp: String = LocalDateTime.now().toString(),
    val schedules: List<Schedule> = emptyList(),
    val categories: List<Category> = emptyList()
)

class ExportService(
    private val context: Context,
    private val scheduleRepository: ScheduleRepository,
    private val categoryRepository: CategoryRepository
) {
    
    suspend fun exportData(): Result<String> {
        return try {
            val schedules = scheduleRepository.getAllSchedules().first()
            val categories = categoryRepository.getAllCategories().first()
            
            val exportData = ExportData(
                schedules = schedules,
                categories = categories
            )
            
            val json = Json.encodeToString(exportData)
            
            val fileName = "schedules_backup_${
                LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyyMMdd_HHmmss"))
            }.json"
            
            val downloadsDir = Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS)
            val file = File(downloadsDir, fileName)
            
            file.writeText(json)
            
            Result.success(file.absolutePath)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
}
