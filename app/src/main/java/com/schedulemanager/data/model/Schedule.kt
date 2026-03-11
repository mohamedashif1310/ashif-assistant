package com.schedulemanager.data.model

import kotlinx.serialization.Serializable
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime

@Serializable
data class Schedule(
    val id: Long = 0,
    val title: String,
    val description: String,
    @Serializable(with = LocalDateSerializer::class)
    val date: LocalDate,
    @Serializable(with = LocalTimeSerializer::class)
    val time: LocalTime,
    val priority: Priority,
    val category: Category?,
    val isCompleted: Boolean = false,
    val recurrencePattern: RecurrencePattern = RecurrencePattern.NONE,
    @Serializable(with = LocalDateSerializer::class)
    val recurrenceEndDate: LocalDate? = null,
    val parentScheduleId: Long? = null,
    @Serializable(with = LocalDateTimeSerializer::class)
    val createdAt: LocalDateTime,
    @Serializable(with = LocalDateTimeSerializer::class)
    val updatedAt: LocalDateTime
)
