package com.example

import com.example.data.calendar.CalendarProviderHelper
import com.example.data.local.entity.AttendanceRecordEntity
import com.example.data.local.entity.ExamEntity
import com.example.data.local.entity.HolidayEntity
import com.example.data.local.entity.HolidayStatus
import com.example.data.local.entity.SubjectEntity
import com.example.data.local.entity.SubjectLifecycleEvent
import com.example.data.local.entity.SubjectStatusHistoryEntity
import com.example.data.local.entity.TimetableSlotEntity
import com.example.data.local.entity.VacationEntity
import com.example.data.local.entity.WorkingDayOverrideEntity
import com.example.domain.AttendanceEngine
import com.example.domain.DayExclusionReason
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.YearMonth

class AttendanceEngineTest {

    private val math = SubjectEntity(id = 1, name = "Mathematics", targetPercentage = 75.0)
    private val physics = SubjectEntity(id = 2, name = "Physics", targetPercentage = 75.0)

    @Test
    fun sundayIsExcludedByDefault_andOnlySpecificOverriddenSundayCountsIfScheduled() {
        val sunday1 = LocalDate.of(2026, 3, 1)
        val sunday2 = LocalDate.of(2026, 3, 8)
        assertEquals(DayOfWeek.SUNDAY, sunday1.dayOfWeek)
        assertEquals(DayOfWeek.SUNDAY, sunday2.dayOfWeek)

        val slots = listOf(
            TimetableSlotEntity(id = 1, subjectId = math.id, dayOfWeek = 7, startTime = "10:00", endTime = "11:00")
            // Physics has no Sunday slot
        )

        // Neither Sunday counts by default
        assertFalse(AttendanceEngine.isExpectedClassDate(math, sunday1, slots, emptyList(), emptyList(), emptyMap(), emptyList()))
        assertTrue(AttendanceEngine.getDayExclusionReason(sunday1, emptyList(), emptyList(), emptyMap()) is DayExclusionReason.DefaultSunday)

        // Override only sunday1 as working day
        val overrides = mapOf(sunday1.toString() to WorkingDayOverrideEntity(date = sunday1.toString(), isWorkingDay = true))

        // Math counts on sunday1 (scheduled + overridden), NOT on sunday2
        assertTrue(AttendanceEngine.isExpectedClassDate(math, sunday1, slots, emptyList(), emptyList(), overrides, emptyList()))
        assertFalse(AttendanceEngine.isExpectedClassDate(math, sunday2, slots, emptyList(), emptyList(), overrides, emptyList()))

        // Physics still does NOT count on sunday1 because it has no scheduled slot
        assertFalse(AttendanceEngine.isExpectedClassDate(physics, sunday1, slots, emptyList(), emptyList(), overrides, emptyList()))
    }

    @Test
    fun vacationRanges_includingStartEndOnSunday_andOverlappingRanges_doNotDoubleCount() {
        // 2026-03-01 is Sunday, 2026-03-08 is Sunday
        val v1 = VacationEntity(id = 1, name = "Spring Break", startDate = "2026-03-01", endDate = "2026-03-05")
        val v2 = VacationEntity(id = 2, name = "Festival Extension", startDate = "2026-03-04", endDate = "2026-03-08")

        // Overlapping union is 2026-03-01..2026-03-08 = 8 distinct calendar days (NOT 5 + 5 = 10)
        val distinctDays = AttendanceEngine.countDistinctVacationDaysInRange(
            fromDate = LocalDate.of(2026, 3, 1),
            toDate = LocalDate.of(2026, 3, 31),
            vacations = listOf(v1, v2)
        )
        assertEquals(8, distinctDays)

        val mondayInVacation = LocalDate.of(2026, 3, 2)
        val slots = listOf(TimetableSlotEntity(id = 1, subjectId = math.id, dayOfWeek = 1, startTime = "09:00", endTime = "10:00"))
        assertFalse(
            AttendanceEngine.isExpectedClassDate(math, mondayInVacation, slots, listOf(v1, v2), emptyList(), emptyMap(), emptyList())
        )
        assertNotNull(AttendanceEngine.getDayExclusionReason(mondayInVacation, listOf(v1, v2), emptyList(), emptyMap()))

        // Records inside a vacation remain preserved without penalizing attendance stats
        val records = listOf(
            AttendanceRecordEntity(id = 1, subjectId = math.id, date = "2026-03-02", status = "ABSENT"),
            AttendanceRecordEntity(id = 2, subjectId = math.id, date = "2026-03-09", status = "PRESENT")
        )
        val stats = AttendanceEngine.computeSubjectStats(
            subject = math,
            records = records,
            slots = slots,
            vacations = listOf(v1, v2),
            holidays = emptyList(),
            overrides = emptyList(),
            statusHistory = emptyList(),
            asOfDate = LocalDate.of(2026, 3, 9)
        )
        assertEquals(1, stats.presentCount)
        assertEquals(0, stats.absentCount)
        assertEquals(1, stats.excludedRecordCount)
        assertEquals(100.0, stats.percentage, 0.001)
    }

    @Test
    fun multipleConfirmedHolidaysOnSameDate_andSuggestedRejectedHolidays() {
        val targetDate = LocalDate.of(2026, 3, 4) // Wednesday
        val slots = listOf(TimetableSlotEntity(id = 1, subjectId = math.id, dayOfWeek = 3, startTime = "09:00", endTime = "10:00"))

        val suggestedOnly = listOf(
            HolidayEntity(id = 1, date = targetDate.toString(), name = "Unconfirmed Event", status = HolidayStatus.SUGGESTED.name),
            HolidayEntity(id = 2, date = targetDate.toString(), name = "Rejected Event", status = HolidayStatus.REJECTED.name)
        )
        // SUGGESTED and REJECTED holidays MUST NOT affect expected classes
        assertNull(AttendanceEngine.getDayExclusionReason(targetDate, emptyList(), suggestedOnly, emptyMap()))
        assertTrue(AttendanceEngine.isExpectedClassDate(math, targetDate, slots, emptyList(), suggestedOnly, emptyMap(), emptyList()))

        // Two CONFIRMED holidays on same date exclude it ONCE
        val confirmed = listOf(
            HolidayEntity(id = 3, date = targetDate.toString(), name = "Holi", status = HolidayStatus.CONFIRMED.name),
            HolidayEntity(id = 4, date = targetDate.toString(), name = "Local Holiday", status = HolidayStatus.CONFIRMED.name)
        )
        assertFalse(AttendanceEngine.isExpectedClassDate(math, targetDate, slots, emptyList(), confirmed, emptyMap(), emptyList()))

        val summary = AttendanceEngine.computeMonthlySummary(
            yearMonth = YearMonth.of(2026, 3),
            subjects = listOf(math),
            records = emptyList(),
            slots = slots,
            vacations = emptyList(),
            holidays = confirmed,
            overrides = emptyList(),
            statusHistory = emptyList(),
            exams = emptyList()
        )
        assertEquals(1, summary.confirmedHolidayDays)
    }

    @Test
    fun syllabusCompletionMidSemester_andReactivation_onlyAffectsTargetSubject() {
        val slots = listOf(
            TimetableSlotEntity(id = 1, subjectId = math.id, dayOfWeek = 1, startTime = "09:00", endTime = "10:00"),
            TimetableSlotEntity(id = 2, subjectId = physics.id, dayOfWeek = 1, startTime = "11:00", endTime = "12:00")
        )
        // Complete Math on Monday 2026-03-09, Reactivate on Monday 2026-03-23
        val history = listOf(
            SubjectStatusHistoryEntity(
                id = 1,
                subjectId = math.id,
                eventType = SubjectLifecycleEvent.COMPLETED.name,
                effectiveDate = "2026-03-09",
                createdAt = 100L
            ),
            SubjectStatusHistoryEntity(
                id = 2,
                subjectId = math.id,
                eventType = SubjectLifecycleEvent.REACTIVATED.name,
                effectiveDate = "2026-03-23",
                createdAt = 200L
            )
        )

        // Completion day itself still counts
        assertTrue(AttendanceEngine.isExpectedClassDate(math, LocalDate.of(2026, 3, 9), slots, emptyList(), emptyList(), emptyMap(), history))
        // After completion and before reactivation: Math inactive, Physics STILL active
        assertFalse(AttendanceEngine.isExpectedClassDate(math, LocalDate.of(2026, 3, 16), slots, emptyList(), emptyList(), emptyMap(), history))
        assertTrue(AttendanceEngine.isExpectedClassDate(physics, LocalDate.of(2026, 3, 16), slots, emptyList(), emptyList(), emptyMap(), history))
        // On reactivation date: Math active again
        assertTrue(AttendanceEngine.isExpectedClassDate(math, LocalDate.of(2026, 3, 23), slots, emptyList(), emptyList(), emptyMap(), history))
    }

    @Test
    fun examsNeverAffectAttendanceCalculations() {
        val slots = listOf(TimetableSlotEntity(id = 1, subjectId = math.id, dayOfWeek = 1, startTime = "09:00", endTime = "10:00"))
        val records = listOf(
            AttendanceRecordEntity(id = 1, subjectId = math.id, date = "2026-03-02", status = "PRESENT"),
            AttendanceRecordEntity(id = 2, subjectId = math.id, date = "2026-03-09", status = "ABSENT")
        )
        val exams = listOf(
            ExamEntity(id = 1, subjectId = math.id, name = "Midterm", type = "MIDTERM", date = "2026-03-10")
        )

        val summary = AttendanceEngine.computeMonthlySummary(
            yearMonth = YearMonth.of(2026, 3),
            subjects = listOf(math),
            records = records,
            slots = slots,
            vacations = emptyList(),
            holidays = emptyList(),
            overrides = emptyList(),
            statusHistory = emptyList(),
            exams = exams
        )
        assertEquals(1, summary.examCount)
        assertEquals(1, summary.presentCount)
        assertEquals(1, summary.absentCount)
        assertEquals(50.0, summary.percentage, 0.001)
    }

    @Test
    fun plannerSimulation_andImpossibleHundredPercentTarget() {
        val sim = AttendanceEngine.simulateFuture(
            basePresent = 9,
            baseTotal = 10,
            targetPercentage = 100.0,
            attendMore = 5,
            bunkMore = 0
        )
        assertTrue(sim.isTargetImpossible)
        assertEquals(14, sim.newPresent)
        assertEquals(15, sim.newTotal)
        assertEquals(0, sim.safeBunksAfter)
        assertEquals(Int.MAX_VALUE, sim.classesNeededAfter)

        val zeroSim = AttendanceEngine.simulateFuture(
            basePresent = 0,
            baseTotal = 0,
            targetPercentage = 75.0,
            attendMore = 0,
            bunkMore = 0
        )
        assertEquals(0.0, zeroSim.basePercentage, 0.001)
        assertEquals(0.0, zeroSim.newPercentage, 0.001)
    }

    @Test
    fun invalidDateRange_isRejected() {
        val validation = AttendanceEngine.validateDateRange(
            startDate = LocalDate.of(2026, 5, 10),
            endDate = LocalDate.of(2026, 5, 5)
        )
        assertFalse(validation.isValid)
        assertNotNull(validation.errorMessage)
    }

    @Test
    fun calendarEventDeduplication_andPersonalEventFiltering() {
        val key1 = AttendanceEngine.buildCalendarEventKey("evt-42", "2026-01-26", "Republic Day")
        val key2 = AttendanceEngine.buildCalendarEventKey("evt-42", "2026-01-26", "Republic Day")
        assertEquals(key1, key2)

        assertTrue(CalendarProviderHelper.isLikelyIndianOrPublicHoliday("Diwali", "Gazetted holiday", false))
        assertTrue(CalendarProviderHelper.isLikelyIndianOrPublicHoliday("Republic Day", "", true))
        assertFalse(CalendarProviderHelper.isLikelyIndianOrPublicHoliday("Mom Birthday", "", true))
        assertFalse(CalendarProviderHelper.isLikelyIndianOrPublicHoliday("Dentist Appointment", "", false))
    }
}
