package com.example.model

import com.example.data.local.entity.AttendanceRecordEntity
import com.example.data.local.entity.SubjectEntity
import com.example.data.local.entity.TimetableSlotEntity

data class ScheduledClassItem(
    val slot: TimetableSlotEntity?,
    val subject: SubjectEntity,
    val existingRecord: AttendanceRecordEntity?
) {
    val status: AttendanceStatus?
        get() = existingRecord?.let {
            try {
                AttendanceStatus.valueOf(it.status)
            } catch (_: Exception) {
                null
            }
        }
}
