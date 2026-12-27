package com.example.data.repository

import com.example.data.local.AppDatabase
import com.example.data.local.UserPreferences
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
import com.example.domain.MonthlyAttendanceSummary
import com.example.model.AttendanceStatus
import com.example.model.OverallStats
import com.example.model.ScheduledClassItem
import com.example.model.SubjectWithStats
import com.example.model.ThemeMode
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import java.time.LocalDate
import java.time.YearMonth

class AttendanceRepository(
    private val database: AppDatabase,
    private val userPreferences: UserPreferences
) {
    private val subjectDao = database.subjectDao()
    private val attendanceDao = database.attendanceDao()
    private val timetableDao = database.timetableDao()
    private val vacationDao = database.vacationDao()
    private val holidayDao = database.holidayDao()
    private val workingDayOverrideDao = database.workingDayOverrideDao()
    private val examDao = database.examDao()
    private val statusHistoryDao = database.subjectStatusHistoryDao()

    val allSubjects: Flow<List<SubjectEntity>> = subjectDao.getAllSubjects()
    val allRecords: Flow<List<AttendanceRecordEntity>> = attendanceDao.getAllRecords()
    val allTimetableSlots: Flow<List<TimetableSlotEntity>> = timetableDao.getAllSlots()
    val allVacations: Flow<List<VacationEntity>> = vacationDao.getAllVacations()
    val allHolidays: Flow<List<HolidayEntity>> = holidayDao.getAllHolidays()
    val confirmedHolidays: Flow<List<HolidayEntity>> = holidayDao.getConfirmedHolidays()
    val suggestedHolidays: Flow<List<HolidayEntity>> = holidayDao.getSuggestedHolidays()
    val allWorkingDayOverrides: Flow<List<WorkingDayOverrideEntity>> = workingDayOverrideDao.getAllOverrides()
    val allExams: Flow<List<ExamEntity>> = examDao.getAllExams()
    val allStatusHistory: Flow<List<SubjectStatusHistoryEntity>> = statusHistoryDao.getAllHistory()

    val userThemeMode = userPreferences.themeModeFlow
    val globalTarget = userPreferences.globalTargetFlow
    val selectedState = userPreferences.selectedStateFlow
    val selectedCalendarId = userPreferences.selectedCalendarIdFlow
    val selectedCalendarName = userPreferences.selectedCalendarNameFlow
    val examRemindersEnabled = userPreferences.examRemindersEnabledFlow
    val lastSyncTimestamp = userPreferences.lastSyncTimestampFlow

    private val calculationInputsFlow = combine(
        allVacations,
        allHolidays,
        allWorkingDayOverrides,
        allStatusHistory
    ) { vacations, holidays, overrides, history ->
        CalculationInputs(vacations, holidays, overrides, history)
    }

    val subjectsWithStats: Flow<List<SubjectWithStats>> = combine(
        allSubjects,
        allRecords,
        allTimetableSlots,
        calculationInputsFlow
    ) { subjects, records, slots, inputs ->
        AttendanceEngine.computeAllSubjectsStats(
            subjects = subjects,
            records = records,
            slots = slots,
            vacations = inputs.vacations,
            holidays = inputs.holidays,
            overrides = inputs.overrides,
            statusHistory = inputs.statusHistory,
            asOfDate = LocalDate.now()
        )
    }

    val overallStats: Flow<OverallStats> = combine(
        subjectsWithStats,
        globalTarget
    ) { statsList, target ->
        AttendanceEngine.computeOverallStats(statsList, target)
    }

    fun getRecordsForDate(dateStr: String): Flow<List<AttendanceRecordEntity>> {
        return attendanceDao.getRecordsForDate(dateStr)
    }

    fun getRecordsForSubject(subjectId: Long): Flow<List<AttendanceRecordEntity>> {
        return attendanceDao.getRecordsForSubject(subjectId)
    }

    fun getHistoryForSubject(subjectId: Long): Flow<List<SubjectStatusHistoryEntity>> {
        return statusHistoryDao.getHistoryForSubject(subjectId)
    }

    fun getDayExclusionReason(date: LocalDate): Flow<DayExclusionReason?> {
        return combine(
            allVacations,
            allHolidays,
            allWorkingDayOverrides
        ) { vacations, holidays, overrides ->
            AttendanceEngine.getDayExclusionReason(
                date = date,
                vacations = vacations,
                holidays = holidays,
                overrides = overrides.associateBy { it.date }
            )
        }
    }

    fun getMonthlySummary(yearMonth: YearMonth): Flow<MonthlyAttendanceSummary> {
        return combine(
            allSubjects,
            allRecords,
            allTimetableSlots,
            calculationInputsFlow,
            allExams
        ) { subjects, records, slots, inputs, exams ->
            AttendanceEngine.computeMonthlySummary(
                yearMonth = yearMonth,
                subjects = subjects,
                records = records,
                slots = slots,
                vacations = inputs.vacations,
                holidays = inputs.holidays,
                overrides = inputs.overrides,
                statusHistory = inputs.statusHistory,
                exams = exams
            )
        }
    }

    fun getScheduledClassesForDate(date: LocalDate): Flow<List<ScheduledClassItem>> {
        val dayOfWeek = date.dayOfWeek.value
        val dateStr = date.toString()

        return combine(
            timetableDao.getSlotsForDay(dayOfWeek),
            subjectDao.getAllSubjects(),
            attendanceDao.getRecordsForDate(dateStr),
            calculationInputsFlow
        ) { slots, subjects, records, inputs ->
            val subMap = subjects.associateBy { it.id }
            val recMap = records.associateBy { it.subjectId }
            val overrideMap = inputs.overrides.associateBy { it.date }
            val exclusion = AttendanceEngine.getDayExclusionReason(
                date = date,
                vacations = inputs.vacations,
                holidays = inputs.holidays,
                overrides = overrideMap
            )

            // Only show scheduled slots when the date is not excluded and subject is active
            val scheduledItems = if (exclusion == null) {
                slots.mapNotNull { slot ->
                    val sub = subMap[slot.subjectId] ?: return@mapNotNull null
                    if (!AttendanceEngine.isSubjectActiveOnDate(sub, date, inputs.statusHistory)) {
                        return@mapNotNull null
                    }
                    val rec = recMap[sub.id]
                    ScheduledClassItem(
                        slot = slot,
                        subject = sub,
                        existingRecord = rec
                    )
                }
            } else {
                emptyList()
            }

            // Always show historical records already logged for this date so nothing disappears
            val scheduledSubIds = scheduledItems.map { it.subject.id }.toSet()
            val extraItems = records.filter { it.subjectId !in scheduledSubIds }.mapNotNull { rec ->
                val sub = subMap[rec.subjectId] ?: return@mapNotNull null
                ScheduledClassItem(
                    slot = null,
                    subject = sub,
                    existingRecord = rec
                )
            }

            scheduledItems + extraItems
        }
    }

    suspend fun markAttendance(
        subjectId: Long,
        date: String,
        status: AttendanceStatus,
        timeSlot: String = "",
        note: String = ""
    ) {
        val existing = attendanceDao.getRecordForSubjectAndDate(subjectId, date)
        if (existing != null) {
            attendanceDao.updateRecord(
                existing.copy(
                    status = status.name,
                    timeSlot = if (timeSlot.isNotBlank()) timeSlot else existing.timeSlot,
                    note = note,
                    timestamp = System.currentTimeMillis()
                )
            )
        } else {
            attendanceDao.insertRecord(
                AttendanceRecordEntity(
                    subjectId = subjectId,
                    date = date,
                    status = status.name,
                    timeSlot = timeSlot,
                    note = note
                )
            )
        }
    }

    suspend fun removeAttendanceRecord(subjectId: Long, date: String) {
        attendanceDao.deleteRecordForSubjectAndDate(subjectId, date)
    }

    suspend fun insertSubject(subject: SubjectEntity): Long =
        subjectDao.insertSubject(subject.copy(updatedAt = System.currentTimeMillis()))

    suspend fun updateSubject(subject: SubjectEntity) =
        subjectDao.updateSubject(subject.copy(updatedAt = System.currentTimeMillis()))

    suspend fun deleteSubject(subject: SubjectEntity) = subjectDao.deleteSubject(subject)

    suspend fun markSyllabusCompleted(subject: SubjectEntity, completionDate: LocalDate, note: String = "") {
        val now = System.currentTimeMillis()
        subjectDao.updateSubject(
            subject.copy(
                isCompleted = true,
                syllabusCompletedDate = completionDate.toString(),
                updatedAt = now
            )
        )
        statusHistoryDao.insertEvent(
            SubjectStatusHistoryEntity(
                subjectId = subject.id,
                eventType = SubjectLifecycleEvent.COMPLETED.name,
                effectiveDate = completionDate.toString(),
                note = note,
                createdAt = now
            )
        )
    }

    suspend fun reactivateSubject(subject: SubjectEntity, effectiveDate: LocalDate, note: String = "") {
        val now = System.currentTimeMillis()
        subjectDao.updateSubject(
            subject.copy(
                isCompleted = false,
                reactivatedDate = effectiveDate.toString(),
                updatedAt = now
            )
        )
        statusHistoryDao.insertEvent(
            SubjectStatusHistoryEntity(
                subjectId = subject.id,
                eventType = SubjectLifecycleEvent.REACTIVATED.name,
                effectiveDate = effectiveDate.toString(),
                note = note,
                createdAt = now
            )
        )
    }

    suspend fun insertTimetableSlot(slot: TimetableSlotEntity): Long = timetableDao.insertSlot(slot)
    suspend fun updateTimetableSlot(slot: TimetableSlotEntity) = timetableDao.updateSlot(slot)
    suspend fun deleteTimetableSlot(slot: TimetableSlotEntity) = timetableDao.deleteSlot(slot)

    suspend fun saveVacation(vacation: VacationEntity): Long {
        val updated = vacation.copy(updatedAt = System.currentTimeMillis())
        return if (updated.id == 0L) {
            vacationDao.insertVacation(updated)
        } else {
            vacationDao.updateVacation(updated)
            updated.id
        }
    }

    suspend fun deleteVacation(vacation: VacationEntity) = vacationDao.deleteVacation(vacation)

    suspend fun saveHoliday(holiday: HolidayEntity): Long {
        val updated = holiday.copy(updatedAt = System.currentTimeMillis())
        return if (updated.id == 0L) {
            holidayDao.insertHoliday(updated)
        } else {
            holidayDao.updateHoliday(updated)
            updated.id
        }
    }

    suspend fun addSuggestedHolidayIfAbsent(holiday: HolidayEntity): Boolean {
        val existingByExt = holiday.externalEventId?.let { holidayDao.findByExternalEventId(it) }
        if (existingByExt != null) return false
        val existingByDateName = holidayDao.findByDateAndName(holiday.date, holiday.name)
        if (existingByDateName != null) return false
        holidayDao.insertHoliday(holiday.copy(updatedAt = System.currentTimeMillis()))
        return true
    }

    suspend fun updateHolidayStatus(holiday: HolidayEntity, status: HolidayStatus) {
        holidayDao.updateHoliday(
            holiday.copy(
                status = status.name,
                updatedAt = System.currentTimeMillis()
            )
        )
    }

    suspend fun deleteHoliday(holiday: HolidayEntity) = holidayDao.deleteHoliday(holiday)

    suspend fun setWorkingSundayOverride(date: LocalDate, isWorkingDay: Boolean, note: String = "") {
        if (isWorkingDay) {
            workingDayOverrideDao.upsertOverride(
                WorkingDayOverrideEntity(
                    date = date.toString(),
                    isWorkingDay = true,
                    note = note,
                    updatedAt = System.currentTimeMillis()
                )
            )
        } else {
            workingDayOverrideDao.deleteOverrideByDate(date.toString())
        }
    }

    suspend fun saveExam(exam: ExamEntity): Long {
        val updated = exam.copy(updatedAt = System.currentTimeMillis())
        return if (updated.id == 0L) {
            examDao.insertExam(updated)
        } else {
            examDao.updateExam(updated)
            updated.id
        }
    }

    suspend fun deleteExam(exam: ExamEntity) = examDao.deleteExam(exam)

    suspend fun setThemeMode(mode: ThemeMode) = userPreferences.setThemeMode(mode)
    suspend fun setGlobalTarget(target: Double) = userPreferences.setGlobalTarget(target)
    suspend fun setSelectedState(state: String) = userPreferences.setSelectedState(state)
    suspend fun setSelectedCalendar(id: Long?, name: String) = userPreferences.setSelectedCalendar(id, name)
    suspend fun setExamRemindersEnabled(enabled: Boolean) = userPreferences.setExamRemindersEnabled(enabled)

    suspend fun resetAllData() {
        examDao.deleteAll()
        statusHistoryDao.deleteAll()
        attendanceDao.deleteAll()
        timetableDao.deleteAll()
        vacationsAndHolidaysDeleteAll()
        subjectDao.deleteAll()
    }

    private suspend fun vacationsAndHolidaysDeleteAll() {
        vacationDao.deleteAll()
        holidayDao.deleteAll()
        workingDayOverrideDao.deleteAll()
    }

    private data class CalculationInputs(
        val vacations: List<VacationEntity>,
        val holidays: List<HolidayEntity>,
        val overrides: List<WorkingDayOverrideEntity>,
        val statusHistory: List<SubjectStatusHistoryEntity>
    )
}
