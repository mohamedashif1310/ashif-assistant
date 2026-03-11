package com.schedulemanager.data.service

import android.content.Context
import android.net.Uri
import com.schedulemanager.data.model.Category
import com.schedulemanager.data.model.Schedule
import com.schedulemanager.data.repository.CategoryRepository
import com.schedulemanager.data.repository.ScheduleRepository
import kotlinx.coroutines.flow.first
import kotlinx.serialization.decodeFromString
import kotlinx.serialization.json.Json

data class ImportSummary(
    val categoriesImported: Int,
    val schedulesImported: Int,
    val duplicatesSkipped: Int
)

class ImportService(
    private val context: Context,
    private val scheduleRepository: ScheduleRepository,
    private val categoryRepository: CategoryRepository
) {
    
    suspend fun importData(uri: Uri): Result<ImportSummary> {
        return try {
            val inputStream = context.contentResolver.openInputStream(uri)
                ?: return Result.failure(Exception("Cannot open file"))
            
            val jsonString = inputStream.bufferedReader().use { it.readText() }
            inputStream.close()
            
            val exportData: ExportData = Json.decodeFromString(jsonString)
            
            var categoriesImported = 0
            var schedulesImported = 0
            var duplicatesSkipped = 0
            
            // Import categories first
            val existingCategories = categoryRepository.getAllCategories().first()
            for (category in exportData.categories) {
                val exists = existingCategories.any { 
                    it.name.equals(category.name, ignoreCase = true)
                }
                if (!exists) {
                    categoryRepository.insertCategory(category)
                    categoriesImported++
                }
            }
            
            // Import schedules, checking for duplicates
            val existingSchedules = scheduleRepository.getAllSchedules().first()
            for (schedule in exportData.schedules) {
                val isDuplicate = existingSchedules.any { existing ->
                    existing.title == schedule.title &&
                    existing.date == schedule.date &&
                    existing.time == schedule.time
                }
                
                if (!isDuplicate) {
                    scheduleRepository.insertSchedule(schedule)
                    schedulesImported++
                } else {
                    duplicatesSkipped++
                }
            }
            
            Result.success(ImportSummary(
                categoriesImported = categoriesImported,
                schedulesImported = schedulesImported,
                duplicatesSkipped = duplicatesSkipped
            ))
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
}
