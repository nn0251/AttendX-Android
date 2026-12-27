package com.example.data.local.entity

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "working_day_overrides")
data class WorkingDayOverrideEntity(
    @PrimaryKey
    val date: String, // YYYY-MM-DD
    val isWorkingDay: Boolean = true,
    val note: String = "",
    val updatedAt: Long = System.currentTimeMillis()
)
