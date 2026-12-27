package com.example

import com.example.data.local.entity.SubjectEntity
import com.example.model.AttendanceHealthStatus
import com.example.model.OverallStats
import com.example.model.SubjectWithStats
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ExampleUnitTest {

    @Test
    fun testScenario1_NoAttendanceRecords_IsZeroPercent() {
        val subject = SubjectEntity(id = 1, name = "Physics", targetPercentage = 75.0)
        val subjectStats = SubjectWithStats(
            subject = subject,
            presentCount = 0,
            absentCount = 0,
            holidayCount = 0
        )
        // Scenario 1: No attendance records -> 0%
        assertEquals(0.0, subjectStats.percentage, 0.001)
        assertFalse(subjectStats.isAboveTarget)
        assertEquals(0, subjectStats.safeBunks)
        assertEquals(0, subjectStats.classesNeeded)
        assertEquals(AttendanceHealthStatus.NO_DATA, subjectStats.healthStatus)

        // Overall stats with no records
        val overall = OverallStats(
            subjectsCount = 1,
            totalPresent = 0,
            totalAbsent = 0,
            totalHoliday = 0,
            globalTarget = 75.0
        )
        assertEquals(0.0, overall.overallPercentage, 0.001)
        assertFalse(overall.isAboveTarget)
        assertEquals(0, overall.overallSafeBunks)
        assertEquals(0, overall.overallClassesNeeded)
    }

    @Test
    fun testScenario2_ZeroAttendedOutOf10_IsZeroPercent() {
        val subject = SubjectEntity(id = 2, name = "Chemistry", targetPercentage = 75.0)
        val subjectStats = SubjectWithStats(
            subject = subject,
            presentCount = 0,
            absentCount = 10,
            holidayCount = 0
        )
        // Scenario 2: 0 attended out of 10 -> 0%
        assertEquals(0.0, subjectStats.percentage, 0.001)
        assertFalse(subjectStats.isAboveTarget)
        assertEquals(0, subjectStats.safeBunks)
        // Needed = ceil((0.75 * 10 - 0) / (1 - 0.75)) = ceil(7.5 / 0.25) = 30
        assertEquals(30, subjectStats.classesNeeded)
    }

    @Test
    fun testScenario3_FiveAttendedOutOf10_IsFiftyPercent() {
        val subject = SubjectEntity(id = 3, name = "Math", targetPercentage = 75.0)
        val subjectStats = SubjectWithStats(
            subject = subject,
            presentCount = 5,
            absentCount = 5,
            holidayCount = 0
        )
        // Scenario 3: 5 attended out of 10 -> 50%
        assertEquals(50.0, subjectStats.percentage, 0.001)
        assertFalse(subjectStats.isAboveTarget)
        assertEquals(0, subjectStats.safeBunks)
        // Needed = ceil((0.75 * 10 - 5) / (1 - 0.75)) = ceil(2.5 / 0.25) = 10
        assertEquals(10, subjectStats.classesNeeded)
    }

    @Test
    fun testScenario4_EightAttendedOutOf10_IsEightyPercent() {
        val subject = SubjectEntity(id = 4, name = "Biology", targetPercentage = 75.0)
        val subjectStats = SubjectWithStats(
            subject = subject,
            presentCount = 8,
            absentCount = 2,
            holidayCount = 0
        )
        // Scenario 4: 8 attended out of 10 -> 80%
        assertEquals(80.0, subjectStats.percentage, 0.001)
        assertTrue(subjectStats.isAboveTarget)
        // Safe bunks = floor(8 / 0.75 - 10) = floor(10.66 - 10) = 0
        assertEquals(0, subjectStats.safeBunks)
        assertEquals(0, subjectStats.classesNeeded)
    }

    @Test
    fun testScenario5_TenAttendedOutOf10_IsHundredPercent() {
        val subject = SubjectEntity(id = 5, name = "Computer Science", targetPercentage = 75.0)
        val subjectStats = SubjectWithStats(
            subject = subject,
            presentCount = 10,
            absentCount = 0,
            holidayCount = 0
        )
        // Scenario 5: 10 attended out of 10 -> 100%
        assertEquals(100.0, subjectStats.percentage, 0.001)
        assertTrue(subjectStats.isAboveTarget)
        // Safe bunks = floor(10 / 0.75 - 10) = floor(13.33 - 10) = 3
        assertEquals(3, subjectStats.safeBunks)
        assertEquals(0, subjectStats.classesNeeded)
    }

    @Test
    fun testOverallStats_Aggregation() {
        val overall = OverallStats(
            subjectsCount = 5,
            totalPresent = 32,
            totalAbsent = 8,
            totalHoliday = 3,
            globalTarget = 75.0,
            subjectsOnTrack = 4,
            subjectsAtRisk = 1
        )

        // 32 / (32 + 8) = 32 / 40 = 80.0%
        assertEquals(80.0, overall.overallPercentage, 0.001)
        assertTrue(overall.isAboveTarget)
        // 32 / 0.75 - 40 = 42.66 - 40 = 2 safe bunks
        assertEquals(2, overall.overallSafeBunks)
        assertEquals(0, overall.overallClassesNeeded)
    }
}
