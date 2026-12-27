package com.example.model

import com.example.domain.AttendanceEngine

data class OverallStats(
    val subjectsCount: Int,
    val totalPresent: Int,
    val totalAbsent: Int,
    val totalHoliday: Int,
    val globalTarget: Double = 75.0,
    val subjectsOnTrack: Int = 0,
    val subjectsAtRisk: Int = 0,
    val completedSubjectsCount: Int = 0
) {
    val totalEffectiveClasses: Int
        get() = totalPresent + totalAbsent

    val overallPercentage: Double
        get() = AttendanceEngine.calculatePercentage(totalPresent, totalEffectiveClasses)

    val isAboveTarget: Boolean
        get() = totalEffectiveClasses > 0 && overallPercentage >= globalTarget

    val isTargetImpossible: Boolean
        get() = AttendanceEngine.isTargetImpossible(totalPresent, totalEffectiveClasses, globalTarget)

    val overallSafeBunks: Int
        get() = AttendanceEngine.calculateSafeBunks(totalPresent, totalEffectiveClasses, globalTarget)

    val overallClassesNeeded: Int
        get() = AttendanceEngine.calculateClassesNeeded(totalPresent, totalEffectiveClasses, globalTarget)
}
