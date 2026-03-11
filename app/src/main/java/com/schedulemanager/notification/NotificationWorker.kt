package com.schedulemanager.notification

import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters

class NotificationWorker(
    context: Context,
    params: WorkerParameters
) : CoroutineWorker(context, params) {
    
    override suspend fun doWork(): Result {
        return try {
            val scheduleId = inputData.getLong("scheduleId", -1L)
            val title = inputData.getString("title") ?: return Result.retry()
            val time = inputData.getString("time") ?: return Result.retry()
            
            val notificationHelper = NotificationHelper(applicationContext)
            notificationHelper.showNotification(scheduleId, title, time)
            
            Result.success()
        } catch (e: Exception) {
            Result.retry()
        }
    }
}
