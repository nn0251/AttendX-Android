package com.example.data.local.entity

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "subject_status_history",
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
        Index("effectiveDate")
    ]
)
data class SubjectStatusHistoryEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val subjectId: Long,
    val eventType: String, // COMPLETED, REACTIVATED
    val effectiveDate: String, // YYYY-MM-DD
    val note: String = "",
    val createdAt: Long = System.currentTimeMillis()
)

enum class SubjectLifecycleEvent(val label: String) {
    COMPLETED("Syllabus Completed"),
    REACTIVATED("Reactivated")
}
