package com.example.data.local.entity

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "subjects")
data class SubjectEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val name: String,
    val code: String = "",
    val targetPercentage: Double = 75.0,
    val colorHex: String = "#10B981",
    val faculty: String = "",
    val room: String = "",
    val notes: String = "",
    val createdAt: Long = System.currentTimeMillis(),
    val isCompleted: Boolean = false,
    val syllabusCompletedDate: String? = null, // YYYY-MM-DD
    val reactivatedDate: String? = null, // YYYY-MM-DD
    val effectiveStartDate: String? = null, // YYYY-MM-DD
    val updatedAt: Long = System.currentTimeMillis()
)
