package com.schedulemanager.notification

import android.content.Context
import androidx.work.Data
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager
import java.time.LocalDateTime
import java.time.temporal.ChronoUnit

class NotificationScheduler(private val context: Context) {
    
    private val workManager = WorkManager.getInstance(context)
    
    fun scheduleNotification(
        scheduleId: Long,
        title: String,
        scheduledTime: LocalDateTime
    ) {
        // Schedule notification 15 minutes before the scheduled time
        val notificationTime = scheduledTime.minus(15, ChronoUnit.MINUTES)
        val now = LocalDateTime.now()
        
        if (notificationTime.isAfter(now)) {
            val delayMinutes = ChronoUnit.MINUTES.between(now, notificationTime)
            
            val inputData = Data.Builder()
                .putLong("scheduleId", scheduleId)
                .putString("title", title)
                .putString("time", scheduledTime.toString())
                .build()
            
            val notificationWork = OneTimeWorkRequestBuilder<NotificationWorker>()
                .setInitialDelay(delayMinutes, java.util.concurrent.TimeUnit.MINUTES)
                .setInputData(inputData)
                .addTag("notification_$scheduleId")
                .build()
            
            workManager.enqueueUniqueWork(
                "notification_$scheduleId",
                androidx.work.ExistingWorkPolicy.REPLACE,
                notificationWork
            )
        }
    }
    
    fun cancelNotification(scheduleId: Long) {
        workManager.cancelUniqueWork("notification_$scheduleId")
    }
    
    fun rescheduleNotification(
        scheduleId: Long,
        title: String,
        newScheduledTime: LocalDateTime
    ) {
        cancelNotification(scheduleId)
        scheduleNotification(scheduleId, title, newScheduledTime)
    }
}
