package com.example.model

import com.example.data.local.entity.SubjectEntity
import com.example.domain.AttendanceEngine

enum class AttendanceHealthStatus(val label: String) {
    NO_DATA("No Data"),
    COMPLETED("Syllabus Completed"),
    EXCELLENT("Excellent"),
    ON_TRACK("On Track"),
    AT_RISK("At Risk"),
    CRITICAL("Low Attendance")
}

data class SubjectWithStats(
    val subject: SubjectEntity,
    val presentCount: Int,
    val absentCount: Int,
    val holidayCount: Int,
    val expectedClassCount: Int = 0,
    val excludedRecordCount: Int = 0
) {
    val totalEffectiveClasses: Int
        get() = presentCount + absentCount

    val percentage: Double
        get() = AttendanceEngine.calculatePercentage(presentCount, totalEffectiveClasses)

    val targetPercentage: Double
        get() = subject.targetPercentage

    val isAboveTarget: Boolean
        get() = totalEffectiveClasses > 0 && percentage >= targetPercentage

    val isTargetImpossible: Boolean
        get() = AttendanceEngine.isTargetImpossible(presentCount, totalEffectiveClasses, targetPercentage)

    val safeBunks: Int
        get() = AttendanceEngine.calculateSafeBunks(presentCount, totalEffectiveClasses, targetPercentage)

    val classesNeeded: Int
        get() = AttendanceEngine.calculateClassesNeeded(presentCount, totalEffectiveClasses, targetPercentage)

    val healthStatus: AttendanceHealthStatus
        get() = when {
            subject.isCompleted -> AttendanceHealthStatus.COMPLETED
            totalEffectiveClasses == 0 -> AttendanceHealthStatus.NO_DATA
            percentage >= targetPercentage + 10.0 -> AttendanceHealthStatus.EXCELLENT
            percentage >= targetPercentage -> AttendanceHealthStatus.ON_TRACK
            percentage >= targetPercentage - 10.0 -> AttendanceHealthStatus.AT_RISK
            else -> AttendanceHealthStatus.CRITICAL
        }
}
