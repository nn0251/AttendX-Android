package com.example.domain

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
import com.example.model.AttendanceStatus
import com.example.model.OverallStats
import com.example.model.SubjectWithStats
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.YearMonth
import kotlin.math.ceil
import kotlin.math.floor

sealed class DayExclusionReason {
    data object DefaultSunday : DayExclusionReason()
    data class Vacation(val name: String, val vacationId: Long) : DayExclusionReason()
    data class ConfirmedHoliday(val names: List<String>) : DayExclusionReason()
}

data class DateRangeValidation(
    val isValid: Boolean,
    val errorMessage: String? = null
)

data class SimulationResult(
    val basePresent: Int,
    val baseTotal: Int,
    val basePercentage: Double,
    val newPresent: Int,
    val newTotal: Int,
    val newPercentage: Double,
    val deltaPercentage: Double,
    val targetPercentage: Double,
    val safeBunksAfter: Int,
    val classesNeededAfter: Int,
    val isTargetImpossible: Boolean
)

data class MonthlyAttendanceSummary(
    val yearMonth: YearMonth,
    val presentCount: Int,
    val absentCount: Int,
    val holidayRecordCount: Int,
    val expectedClassDays: Int,
    val sundayCount: Int,
    val workingSundayOverrides: Int,
    val vacationDays: Int,
    val confirmedHolidayDays: Int,
    val examCount: Int
) {
    val totalEffectiveClasses: Int get() = presentCount + absentCount
    val percentage: Double get() = AttendanceEngine.calculatePercentage(presentCount, totalEffectiveClasses)
}

/**
 * Single authoritative attendance calculation engine for AttendX.
 * Pure Kotlin with no Android framework dependencies for deterministic testing.
 *
 * Rules enforced consistently across Home, Calendar, Subjects, Statistics, and Planner:
 * 1. Zero effective classes always yields 0.0% (never 100.0%).
 * 2. Sundays are holidays by default unless overridden as a working day for that specific date.
 * 3. Long vacations exclude every covered date for all subjects; overlapping ranges never double-count.
 * 4. Only CONFIRMED holidays exclude a date (SUGGESTED/REJECTED never affect calculations).
 *    Multiple confirmed holidays on the same date count as a single excluded date.
 * 5. Subject syllabus completion stops expecting classes strictly AFTER the completion date.
 *    Reactivation resumes expecting classes ON and AFTER the reactivation date.
 * 6. Examinations are completely independent and never enter attendance counts or percentages.
 * 7. Unscheduled days are never counted as absences.
 */
object AttendanceEngine {

    fun parseDateOrNull(raw: String?): LocalDate? {
        if (raw.isNullOrBlank()) return null
        return try {
            LocalDate.parse(raw.trim())
        } catch (_: Exception) {
            null
        }
    }

    fun validateDateRange(startDate: LocalDate?, endDate: LocalDate?): DateRangeValidation {
        if (startDate == null || endDate == null) {
            return DateRangeValidation(false, "Please select both start and end dates.")
        }
        if (endDate.isBefore(startDate)) {
            return DateRangeValidation(false, "End date cannot be earlier than start date.")
        }
        return DateRangeValidation(true)
    }

    fun calculatePercentage(present: Int, totalEffective: Int): Double {
        if (totalEffective <= 0) return 0.0
        return ((present.toDouble() / totalEffective.toDouble()) * 100.0).coerceIn(0.0, 100.0)
    }

    fun calculateSafeBunks(present: Int, totalEffective: Int, targetPercentage: Double): Int {
        if (totalEffective <= 0) return 0
        if (targetPercentage <= 0.0) return 99
        val t = targetPercentage / 100.0
        val current = calculatePercentage(present, totalEffective)
        if (current < targetPercentage) return 0
        val maxMiss = floor((present / t) - totalEffective).toInt()
        return maxMiss.coerceAtLeast(0)
    }

    fun calculateClassesNeeded(present: Int, totalEffective: Int, targetPercentage: Double): Int {
        if (totalEffective <= 0) return 0
        val current = calculatePercentage(present, totalEffective)
        if (current >= targetPercentage) return 0
        val t = targetPercentage / 100.0
        if (t >= 1.0) return Int.MAX_VALUE // Impossible to reach 100% once at least 1 class is missed
        val needed = ceil((t * totalEffective - present) / (1.0 - t)).toInt()
        return needed.coerceAtLeast(1)
    }

    fun isTargetImpossible(present: Int, totalEffective: Int, targetPercentage: Double): Boolean {
        val absent = (totalEffective - present).coerceAtLeast(0)
        return targetPercentage >= 100.0 && absent > 0
    }

    fun isSundayWorkingOverride(
        date: LocalDate,
        overrides: Map<String, WorkingDayOverrideEntity>
    ): Boolean {
        return overrides[date.toString()]?.isWorkingDay == true
    }

    fun getVacationForDate(
        date: LocalDate,
        vacations: List<VacationEntity>
    ): VacationEntity? {
        return vacations.firstOrNull { vacation ->
            val start = parseDateOrNull(vacation.startDate) ?: return@firstOrNull false
            val end = parseDateOrNull(vacation.endDate) ?: return@firstOrNull false
            !end.isBefore(start) && !date.isBefore(start) && !date.isAfter(end)
        }
    }

    fun getConfirmedHolidaysForDate(
        date: LocalDate,
        holidays: List<HolidayEntity>
    ): List<HolidayEntity> {
        val dateStr = date.toString()
        return holidays.filter {
            it.date == dateStr && it.status == HolidayStatus.CONFIRMED.name
        }
    }

    /**
     * Merges overlapping/adjacent vacation ranges and returns the deduplicated count of
     * distinct calendar days covered across [fromDate, toDate].
     */
    fun countDistinctVacationDaysInRange(
        fromDate: LocalDate,
        toDate: LocalDate,
        vacations: List<VacationEntity>
    ): Int {
        if (toDate.isBefore(fromDate) || vacations.isEmpty()) return 0
        val clipped = vacations.mapNotNull { v ->
            val start = parseDateOrNull(v.startDate) ?: return@mapNotNull null
            val end = parseDateOrNull(v.endDate) ?: return@mapNotNull null
            if (end.isBefore(start)) return@mapNotNull null
            val effStart = if (start.isBefore(fromDate)) fromDate else start
            val effEnd = if (end.isAfter(toDate)) toDate else end
            if (effEnd.isBefore(effStart)) null else effStart to effEnd
        }.sortedBy { it.first }

        if (clipped.isEmpty()) return 0

        val merged = mutableListOf<Pair<LocalDate, LocalDate>>()
        for (range in clipped) {
            if (merged.isEmpty()) {
                merged.add(range)
            } else {
                val last = merged.last()
                if (!range.first.isAfter(last.second.plusDays(1))) {
                    val newEnd = if (range.second.isAfter(last.second)) range.second else last.second
                    merged[merged.lastIndex] = last.first to newEnd
                } else {
                    merged.add(range)
                }
            }
        }

        var count = 0
        for ((start, end) in merged) {
            var cur = start
            while (!cur.isAfter(end)) {
                count++
                cur = cur.plusDays(1)
            }
        }
        return count
    }

    /**
     * Determines why [date] is excluded from expected classes, or null if it is a regular
     * working day (or an overridden working Sunday not covered by a vacation or confirmed holiday).
     *
     * Priority: Vacation > Confirmed Holiday > Default Sunday (unless overridden).
     * Note: If a vacation or confirmed holiday falls on a Sunday, it is still excluded once.
     */
    fun getDayExclusionReason(
        date: LocalDate,
        vacations: List<VacationEntity>,
        holidays: List<HolidayEntity>,
        overrides: Map<String, WorkingDayOverrideEntity>
    ): DayExclusionReason? {
        val vacation = getVacationForDate(date, vacations)
        if (vacation != null) {
            return DayExclusionReason.Vacation(vacation.name, vacation.id)
        }

        val confirmedHolidays = getConfirmedHolidaysForDate(date, holidays)
        if (confirmedHolidays.isNotEmpty()) {
            val distinctNames = confirmedHolidays.map { it.name }.distinct()
            return DayExclusionReason.ConfirmedHoliday(distinctNames)
        }

        if (date.dayOfWeek == DayOfWeek.SUNDAY && !isSundayWorkingOverride(date, overrides)) {
            return DayExclusionReason.DefaultSunday
        }

        return null
    }

    /**
     * Checks whether [subject] is active (expecting regular scheduled classes) on [date],
     * respecting effective start date, syllabus completion dates, and reactivation dates.
     */
    fun isSubjectActiveOnDate(
        subject: SubjectEntity,
        date: LocalDate,
        statusHistory: List<SubjectStatusHistoryEntity>
    ): Boolean {
        val startDate = parseDateOrNull(subject.effectiveStartDate)
        if (startDate != null && date.isBefore(startDate)) {
            return false
        }

        val relevantHistory = statusHistory
            .filter { it.subjectId == subject.id }
            .mapNotNull { event ->
                val effDate = parseDateOrNull(event.effectiveDate) ?: return@mapNotNull null
                event to effDate
            }
            .sortedWith(compareBy({ it.second }, { it.first.createdAt }, { it.first.id }))

        if (relevantHistory.isNotEmpty()) {
            var active = true
            for ((event, effDate) in relevantHistory) {
                when (event.eventType) {
                    SubjectLifecycleEvent.COMPLETED.name -> {
                        // Classes strictly after completion date are no longer expected
                        if (date.isAfter(effDate)) {
                            active = false
                        }
                    }
                    SubjectLifecycleEvent.REACTIVATED.name -> {
                        // Reactivation resumes expectations on and after effective date
                        if (!date.isBefore(effDate)) {
                            active = true
                        }
                    }
                }
            }
            return active
        }

        // Fallback to columns directly on SubjectEntity
        val completedDate = parseDateOrNull(subject.syllabusCompletedDate)
        val reactivatedDate = parseDateOrNull(subject.reactivatedDate)

        if (completedDate != null && date.isAfter(completedDate)) {
            if (reactivatedDate != null && !reactivatedDate.isBefore(completedDate) && !date.isBefore(reactivatedDate)) {
                return true
            }
            return false
        }
        if (subject.isCompleted && completedDate == null) {
            return false
        }
        return true
    }

    /**
     * Unified rule: [date] counts as an expected class date for [subject] ONLY when:
     * 1. A scheduled timetable slot exists for that subject on that weekday
     * 2. Date is not a Sunday (unless overridden as a working day for that specific date)
     * 3. Date is not inside any vacation or confirmed holiday
     * 4. Subject is active on that date (not completed strictly before date, or reactivated)
     */
    fun isExpectedClassDate(
        subject: SubjectEntity,
        date: LocalDate,
        slots: List<TimetableSlotEntity>,
        vacations: List<VacationEntity>,
        holidays: List<HolidayEntity>,
        overrides: Map<String, WorkingDayOverrideEntity>,
        statusHistory: List<SubjectStatusHistoryEntity>
    ): Boolean {
        val dayOfWeek = date.dayOfWeek.value
        val hasScheduledSlot = slots.any { it.subjectId == subject.id && it.dayOfWeek == dayOfWeek }
        if (!hasScheduledSlot) return false

        if (getDayExclusionReason(date, vacations, holidays, overrides) != null) return false

        return isSubjectActiveOnDate(subject, date, statusHistory)
    }

    fun getExpectedClassDates(
        subject: SubjectEntity,
        fromDate: LocalDate,
        toDate: LocalDate,
        slots: List<TimetableSlotEntity>,
        vacations: List<VacationEntity>,
        holidays: List<HolidayEntity>,
        overrides: Map<String, WorkingDayOverrideEntity>,
        statusHistory: List<SubjectStatusHistoryEntity>
    ): List<LocalDate> {
        if (toDate.isBefore(fromDate)) return emptyList()
        val result = mutableListOf<LocalDate>()
        var current = fromDate
        while (!current.isAfter(toDate)) {
            if (isExpectedClassDate(subject, current, slots, vacations, holidays, overrides, statusHistory)) {
                result.add(current)
            }
            current = current.plusDays(1)
        }
        return result
    }

    fun computeSubjectStats(
        subject: SubjectEntity,
        records: List<AttendanceRecordEntity>,
        slots: List<TimetableSlotEntity>,
        vacations: List<VacationEntity>,
        holidays: List<HolidayEntity>,
        overrides: List<WorkingDayOverrideEntity>,
        statusHistory: List<SubjectStatusHistoryEntity>,
        asOfDate: LocalDate = LocalDate.now()
    ): SubjectWithStats {
        val overrideMap = overrides.associateBy { it.date }
        val subjectRecords = records.filter { it.subjectId == subject.id }

        var presentCount = 0
        var absentCount = 0
        var holidayCount = 0
        var excludedRecordCount = 0

        for (rec in subjectRecords) {
            val recDate = parseDateOrNull(rec.date)
            val exclusion = recDate?.let { getDayExclusionReason(it, vacations, holidays, overrideMap) }

            when (rec.status) {
                AttendanceStatus.PRESENT.name -> {
                    if (exclusion != null) {
                        // Preserve record in DB without corrupting vacation/holiday stats
                        excludedRecordCount++
                    } else {
                        presentCount++
                    }
                }
                AttendanceStatus.ABSENT.name -> {
                    if (exclusion != null) {
                        // Vacations, confirmed holidays, and non-overridden Sundays never penalize
                        excludedRecordCount++
                    } else {
                        absentCount++
                    }
                }
                AttendanceStatus.HOLIDAY.name -> {
                    holidayCount++
                }
            }
        }

        // Compute expected classes only from earliest relevant date up to asOfDate
        val earliestRecordDate = subjectRecords.mapNotNull { parseDateOrNull(it.date) }.minOrNull()
        val startDate = listOfNotNull(
            parseDateOrNull(subject.effectiveStartDate),
            earliestRecordDate
        ).minOrNull()

        val expectedDatesCount = if (startDate != null && !asOfDate.isBefore(startDate)) {
            getExpectedClassDates(
                subject = subject,
                fromDate = startDate,
                toDate = asOfDate,
                slots = slots,
                vacations = vacations,
                holidays = holidays,
                overrides = overrideMap,
                statusHistory = statusHistory
            ).size
        } else {
            0
        }

        return SubjectWithStats(
            subject = subject,
            presentCount = presentCount,
            absentCount = absentCount,
            holidayCount = holidayCount,
            expectedClassCount = expectedDatesCount,
            excludedRecordCount = excludedRecordCount
        )
    }

    fun computeAllSubjectsStats(
        subjects: List<SubjectEntity>,
        records: List<AttendanceRecordEntity>,
        slots: List<TimetableSlotEntity>,
        vacations: List<VacationEntity>,
        holidays: List<HolidayEntity>,
        overrides: List<WorkingDayOverrideEntity>,
        statusHistory: List<SubjectStatusHistoryEntity>,
        asOfDate: LocalDate = LocalDate.now()
    ): List<SubjectWithStats> {
        val recordsBySubject = records.groupBy { it.subjectId }
        val slotsBySubject = slots.groupBy { it.subjectId }
        val historyBySubject = statusHistory.groupBy { it.subjectId }

        return subjects.map { subject ->
            computeSubjectStats(
                subject = subject,
                records = recordsBySubject[subject.id] ?: emptyList(),
                slots = slotsBySubject[subject.id] ?: emptyList(),
                vacations = vacations,
                holidays = holidays,
                overrides = overrides,
                statusHistory = historyBySubject[subject.id] ?: emptyList(),
                asOfDate = asOfDate
            )
        }
    }

    /**
     * Always aggregates raw counts rather than averaging subject percentages.
     */
    fun computeOverallStats(
        subjectStats: List<SubjectWithStats>,
        globalTarget: Double
    ): OverallStats {
        var totalPresent = 0
        var totalAbsent = 0
        var totalHoliday = 0
        var onTrack = 0
        var atRisk = 0
        var completedCount = 0

        for (item in subjectStats) {
            totalPresent += item.presentCount
            totalAbsent += item.absentCount
            totalHoliday += item.holidayCount
            if (item.subject.isCompleted) {
                completedCount++
            }
            if (item.totalEffectiveClasses > 0) {
                if (item.isAboveTarget) onTrack++ else atRisk++
            }
        }

        return OverallStats(
            subjectsCount = subjectStats.size,
            totalPresent = totalPresent,
            totalAbsent = totalAbsent,
            totalHoliday = totalHoliday,
            globalTarget = globalTarget,
            subjectsOnTrack = onTrack,
            subjectsAtRisk = atRisk,
            completedSubjectsCount = completedCount
        )
    }

    fun simulateFuture(
        basePresent: Int,
        baseTotal: Int,
        targetPercentage: Double,
        attendMore: Int,
        bunkMore: Int
    ): SimulationResult {
        val safeAttend = attendMore.coerceAtLeast(0)
        val safeBunk = bunkMore.coerceAtLeast(0)
        val newPresent = basePresent + safeAttend
        val newTotal = baseTotal + safeAttend + safeBunk
        val basePct = calculatePercentage(basePresent, baseTotal)
        val newPct = calculatePercentage(newPresent, newTotal)
        val impossible = isTargetImpossible(newPresent, newTotal, targetPercentage)

        return SimulationResult(
            basePresent = basePresent,
            baseTotal = baseTotal,
            basePercentage = basePct,
            newPresent = newPresent,
            newTotal = newTotal,
            newPercentage = newPct,
            deltaPercentage = newPct - basePct,
            targetPercentage = targetPercentage,
            safeBunksAfter = calculateSafeBunks(newPresent, newTotal, targetPercentage),
            classesNeededAfter = if (impossible) Int.MAX_VALUE else calculateClassesNeeded(newPresent, newTotal, targetPercentage),
            isTargetImpossible = impossible
        )
    }

    fun computeMonthlySummary(
        yearMonth: YearMonth,
        subjects: List<SubjectEntity>,
        records: List<AttendanceRecordEntity>,
        slots: List<TimetableSlotEntity>,
        vacations: List<VacationEntity>,
        holidays: List<HolidayEntity>,
        overrides: List<WorkingDayOverrideEntity>,
        statusHistory: List<SubjectStatusHistoryEntity>,
        exams: List<ExamEntity>
    ): MonthlyAttendanceSummary {
        val overrideMap = overrides.associateBy { it.date }
        val start = yearMonth.atDay(1)
        val end = yearMonth.atEndOfMonth()

        var present = 0
        var absent = 0
        var holidayRec = 0

        for (rec in records) {
            val d = parseDateOrNull(rec.date) ?: continue
            if (d.year == yearMonth.year && d.month == yearMonth.month) {
                val excluded = getDayExclusionReason(d, vacations, holidays, overrideMap) != null
                when (rec.status) {
                    AttendanceStatus.PRESENT.name -> if (!excluded) present++
                    AttendanceStatus.ABSENT.name -> if (!excluded) absent++
                    AttendanceStatus.HOLIDAY.name -> holidayRec++
                }
            }
        }

        var sundays = 0
        var workingSundays = 0
        var confirmedHolidayDays = 0
        var expectedDays = 0

        var cur = start
        while (!cur.isAfter(end)) {
            if (cur.dayOfWeek == DayOfWeek.SUNDAY) {
                sundays++
                if (isSundayWorkingOverride(cur, overrideMap)) {
                    workingSundays++
                }
            }
            if (getConfirmedHolidaysForDate(cur, holidays).isNotEmpty()) {
                confirmedHolidayDays++
            }
            if (subjects.any { isExpectedClassDate(it, cur, slots, vacations, holidays, overrideMap, statusHistory) }) {
                expectedDays++
            }
            cur = cur.plusDays(1)
        }

        val vacationDays = countDistinctVacationDaysInRange(start, end, vacations)
        val examCount = exams.count {
            val d = parseDateOrNull(it.date)
            d != null && d.year == yearMonth.year && d.month == yearMonth.month
        }

        return MonthlyAttendanceSummary(
            yearMonth = yearMonth,
            presentCount = present,
            absentCount = absent,
            holidayRecordCount = holidayRec,
            expectedClassDays = expectedDays,
            sundayCount = sundays,
            workingSundayOverrides = workingSundays,
            vacationDays = vacationDays,
            confirmedHolidayDays = confirmedHolidayDays,
            examCount = examCount
        )
    }

    /**
     * Builds a deterministic deduplication key for calendar event import.
     */
    fun buildCalendarEventKey(externalId: String?, date: String, title: String): String {
        return if (!externalId.isNullOrBlank()) {
            "ext:$externalId:$date"
        } else {
            "title:${title.trim().lowercase()}:$date"
        }
    }
}
