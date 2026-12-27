package com.example.data.local.entity

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "examinations",
    foreignKeys = [
        ForeignKey(
            entity = SubjectEntity::class,
            parentColumns = ["id"],
            childColumns = ["subjectId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [
        Index("subjectId"),
        Index("date")
    ]
)
data class ExamEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val subjectId: Long,
    val name: String,
    val type: String = ExamType.INTERNAL.name,
    val date: String, // YYYY-MM-DD
    val startTime: String = "",
    val endTime: String = "",
    val notes: String = "",
    val reminderEnabled: Boolean = false,
    val googleCalendarEventId: String? = null,
    val updatedAt: Long = System.currentTimeMillis()
)

enum class ExamType(val displayName: String) {
    INTERNAL("Internal Examination"),
    PRACTICAL("Practical Examination"),
    MIDTERM("Midterm Examination"),
    FINAL("Final Examination");

    companion object {
        fun fromString(raw: String): ExamType = entries.firstOrNull { it.name == raw } ?: INTERNAL
    }
}
