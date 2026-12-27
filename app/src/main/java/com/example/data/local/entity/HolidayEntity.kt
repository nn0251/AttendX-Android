package com.example.data.local.entity

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "holidays",
    indices = [
        Index("date"),
        Index("externalEventId")
    ]
)
data class HolidayEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val date: String, // YYYY-MM-DD
    val name: String,
    val source: String = HolidaySource.MANUAL.name,
    val stateRegion: String = "",
    val status: String = HolidayStatus.CONFIRMED.name,
    val externalEventId: String? = null,
    val notes: String = "",
    val updatedAt: Long = System.currentTimeMillis()
)

enum class HolidaySource {
    MANUAL,
    GOOGLE_CALENDAR
}

enum class HolidayStatus {
    CONFIRMED,
    SUGGESTED,
    REJECTED
}
