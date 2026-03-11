package com.schedulemanager.data.model

import kotlinx.serialization.Serializable
import java.time.LocalDateTime

@Serializable
data class Category(
    val id: Long = 0,
    val name: String,
    val color: Int,
    @Serializable(with = LocalDateTimeSerializer::class)
    val createdAt: LocalDateTime
)
