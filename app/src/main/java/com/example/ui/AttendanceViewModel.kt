package com.example.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.data.calendar.CalendarProviderHelper
import com.example.data.calendar.CalendarSyncResult
import com.example.data.calendar.DeviceCalendarInfo
import com.example.data.calendar.ImportedCalendarEvent
import com.example.data.local.entity.AttendanceRecordEntity
import com.example.data.local.entity.ExamEntity
import com.example.data.local.entity.HolidayEntity
import com.example.data.local.entity.HolidaySource
import com.example.data.local.entity.HolidayStatus
import com.example.data.local.entity.SubjectEntity
import com.example.data.local.entity.SubjectStatusHistoryEntity
import com.example.data.local.entity.TimetableSlotEntity
import com.example.data.local.entity.VacationEntity
import com.example.data.local.entity.WorkingDayOverrideEntity
import com.example.data.repository.AttendanceRepository
import com.example.domain.AttendanceEngine
import com.example.domain.DayExclusionReason
import com.example.domain.MonthlyAttendanceSummary
import com.example.model.AttendanceStatus
import com.example.model.OverallStats
import com.example.model.ScheduledClassItem
import com.example.model.SubjectWithStats
import com.example.model.ThemeMode
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.time.LocalDate
import java.time.YearMonth

@OptIn(ExperimentalCoroutinesApi::class)
class AttendanceViewModel(
    private val repository: AttendanceRepository,
    private val calendarHelper: CalendarProviderHelper? = null
) : ViewModel() {

    val themeMode: StateFlow<ThemeMode> = repository.userThemeMode
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), ThemeMode.SYSTEM)

    val globalTarget: StateFlow<Double> = repository.globalTarget
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 75.0)

    val selectedState: StateFlow<String> = repository.selectedState
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), "All India")

    val selectedCalendarId: StateFlow<Long?> = repository.selectedCalendarId
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

    val selectedCalendarName: StateFlow<String> = repository.selectedCalendarName
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), "")

    val examRemindersEnabled: StateFlow<Boolean> = repository.examRemindersEnabled
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), false)

    val subjectsWithStats: StateFlow<List<SubjectWithStats>> = repository.subjectsWithStats
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val overallStats: StateFlow<OverallStats> = repository.overallStats
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), OverallStats(0, 0, 0, 0))

    val allSubjects: StateFlow<List<SubjectEntity>> = repository.allSubjects
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val allTimetableSlots: StateFlow<List<TimetableSlotEntity>> = repository.allTimetableSlots
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val allAttendanceRecords: StateFlow<List<AttendanceRecordEntity>> = repository.allRecords
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val allVacations: StateFlow<List<VacationEntity>> = repository.allVacations
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val allHolidays: StateFlow<List<HolidayEntity>> = repository.allHolidays
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val confirmedHolidays: StateFlow<List<HolidayEntity>> = repository.confirmedHolidays
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val suggestedHolidays: StateFlow<List<HolidayEntity>> = repository.suggestedHolidays
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val allWorkingDayOverrides: StateFlow<List<WorkingDayOverrideEntity>> = repository.allWorkingDayOverrides
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val allExams: StateFlow<List<ExamEntity>> = repository.allExams
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val upcomingExams: StateFlow<List<ExamEntity>> = allExams
        .map { exams ->
            val today = LocalDate.now()
            exams.filter {
                val d = AttendanceEngine.parseDateOrNull(it.date)
                d != null && !d.isBefore(today)
            }.sortedBy { it.date }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val allStatusHistory: StateFlow<List<SubjectStatusHistoryEntity>> = repository.allStatusHistory
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    // Calendar & Daily State
    private val _selectedDate = MutableStateFlow(LocalDate.now())
    val selectedDate: StateFlow<LocalDate> = _selectedDate.asStateFlow()

    private val _selectedMonth = MutableStateFlow(YearMonth.now())
    val selectedMonth: StateFlow<YearMonth> = _selectedMonth.asStateFlow()

    val selectedDateClasses: StateFlow<List<ScheduledClassItem>> = _selectedDate
        .flatMapLatest { date -> repository.getScheduledClassesForDate(date) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val selectedDateExclusion: StateFlow<DayExclusionReason?> = _selectedDate
        .flatMapLatest { date -> repository.getDayExclusionReason(date) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

    val todayClasses: StateFlow<List<ScheduledClassItem>> = repository.getScheduledClassesForDate(LocalDate.now())
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val todayExclusion: StateFlow<DayExclusionReason?> = repository.getDayExclusionReason(LocalDate.now())
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

    val selectedMonthSummary: StateFlow<MonthlyAttendanceSummary> = _selectedMonth
        .flatMapLatest { ym -> repository.getMonthlySummary(ym) }
        .stateIn(
            viewModelScope,
            SharingStarted.WhileSubscribed(5000),
            MonthlyAttendanceSummary(YearMonth.now(), 0, 0, 0, 0, 0, 0, 0, 0, 0)
        )

    // Timetable tab selected day (1=Mon ... 7=Sun)
    private val _selectedTimetableDay = MutableStateFlow(
        LocalDate.now().dayOfWeek.value.coerceIn(1, 6)
    )
    val selectedTimetableDay: StateFlow<Int> = _selectedTimetableDay.asStateFlow()

    // Attendance Planner (formerly Bunk Calculator) State
    private val _simulatorSubjectId = MutableStateFlow<Long?>(null)
    val simulatorSubjectId: StateFlow<Long?> = _simulatorSubjectId.asStateFlow()

    private val _simulatorAttendMore = MutableStateFlow(0)
    val simulatorAttendMore: StateFlow<Int> = _simulatorAttendMore.asStateFlow()

    private val _simulatorBunkMore = MutableStateFlow(0)
    val simulatorBunkMore: StateFlow<Int> = _simulatorBunkMore.asStateFlow()

    // Optional Device Calendar Provider State
    private val _deviceCalendars = MutableStateFlow<List<DeviceCalendarInfo>>(emptyList())
    val deviceCalendars: StateFlow<List<DeviceCalendarInfo>> = _deviceCalendars.asStateFlow()

    private val _importedCalendarEvents = MutableStateFlow<List<ImportedCalendarEvent>>(emptyList())
    val importedCalendarEvents: StateFlow<List<ImportedCalendarEvent>> = _importedCalendarEvents.asStateFlow()

    private val _calendarPermissionGranted = MutableStateFlow(calendarHelper?.hasReadPermission() == true)
    val calendarPermissionGranted: StateFlow<Boolean> = _calendarPermissionGranted.asStateFlow()

    private val _calendarError = MutableStateFlow<String?>(null)
    val calendarError: StateFlow<String?> = _calendarError.asStateFlow()

    // UI events (snackbars)
    private val _uiMessage = MutableSharedFlow<String>()
    val uiMessage = _uiMessage.asSharedFlow()

    fun setSelectedDate(date: LocalDate) {
        _selectedDate.value = date
        _selectedMonth.value = YearMonth.from(date)
    }

    fun setSelectedMonth(yearMonth: YearMonth) {
        _selectedMonth.value = yearMonth
    }

    fun setSelectedTimetableDay(day: Int) {
        _selectedTimetableDay.value = day
    }

    fun setSimulatorSubject(subjectId: Long?) {
        _simulatorSubjectId.value = subjectId
        _simulatorAttendMore.value = 0
        _simulatorBunkMore.value = 0
    }

    fun adjustSimulatorAttend(delta: Int) {
        _simulatorAttendMore.value = (_simulatorAttendMore.value + delta).coerceAtLeast(0)
    }

    fun adjustSimulatorBunk(delta: Int) {
        _simulatorBunkMore.value = (_simulatorBunkMore.value + delta).coerceAtLeast(0)
    }

    fun resetSimulator() {
        _simulatorAttendMore.value = 0
        _simulatorBunkMore.value = 0
    }

    fun markAttendance(
        subjectId: Long,
        date: LocalDate,
        status: AttendanceStatus,
        timeSlot: String = "",
        note: String = ""
    ) {
        viewModelScope.launch {
            repository.markAttendance(subjectId, date.toString(), status, timeSlot, note)
            _uiMessage.emit("Marked as ${status.displayName}")
        }
    }

    fun toggleOrRemoveAttendance(
        subjectId: Long,
        date: LocalDate,
        targetStatus: AttendanceStatus,
        currentStatus: AttendanceStatus?
    ) {
        viewModelScope.launch {
            if (currentStatus == targetStatus) {
                repository.removeAttendanceRecord(subjectId, date.toString())
                _uiMessage.emit("Cleared attendance")
            } else {
                repository.markAttendance(subjectId, date.toString(), targetStatus)
                _uiMessage.emit("Marked as ${targetStatus.displayName}")
            }
        }
    }

    fun removeAttendance(subjectId: Long, date: LocalDate) {
        viewModelScope.launch {
            repository.removeAttendanceRecord(subjectId, date.toString())
            _uiMessage.emit("Attendance record removed")
        }
    }

    fun saveSubject(subject: SubjectEntity) {
        viewModelScope.launch {
            if (subject.id == 0L) {
                repository.insertSubject(subject)
                _uiMessage.emit("Subject '${subject.name}' added")
            } else {
                repository.updateSubject(subject)
                _uiMessage.emit("Subject '${subject.name}' updated")
            }
        }
    }

    fun deleteSubject(subject: SubjectEntity) {
        viewModelScope.launch {
            repository.deleteSubject(subject)
            _uiMessage.emit("Deleted '${subject.name}'")
        }
    }

    fun markSyllabusCompleted(subject: SubjectEntity, completionDate: LocalDate, note: String = "") {
        viewModelScope.launch {
            repository.markSyllabusCompleted(subject, completionDate, note)
            _uiMessage.emit("${subject.name} marked completed as of $completionDate")
        }
    }

    fun reactivateSubject(subject: SubjectEntity, effectiveDate: LocalDate, note: String = "") {
        viewModelScope.launch {
            repository.reactivateSubject(subject, effectiveDate, note)
            _uiMessage.emit("${subject.name} reactivated from $effectiveDate")
        }
    }

    fun saveTimetableSlot(slot: TimetableSlotEntity) {
        viewModelScope.launch {
            if (slot.id == 0L) {
                repository.insertTimetableSlot(slot)
                _uiMessage.emit("Added class to timetable")
            } else {
                repository.updateTimetableSlot(slot)
                _uiMessage.emit("Updated timetable slot")
            }
        }
    }

    fun deleteTimetableSlot(slot: TimetableSlotEntity) {
        viewModelScope.launch {
            repository.deleteTimetableSlot(slot)
            _uiMessage.emit("Removed from timetable")
        }
    }

    fun saveVacation(vacation: VacationEntity) {
        val start = AttendanceEngine.parseDateOrNull(vacation.startDate)
        val end = AttendanceEngine.parseDateOrNull(vacation.endDate)
        val validation = AttendanceEngine.validateDateRange(start, end)
        viewModelScope.launch {
            if (!validation.isValid) {
                _uiMessage.emit(validation.errorMessage ?: "Invalid vacation date range")
                return@launch
            }
            if (vacation.name.isBlank()) {
                _uiMessage.emit("Please enter a vacation name")
                return@launch
            }
            repository.saveVacation(vacation.copy(name = vacation.name.trim()))
            _uiMessage.emit("Vacation '${vacation.name.trim()}' saved")
        }
    }

    fun deleteVacation(vacation: VacationEntity) {
        viewModelScope.launch {
            repository.deleteVacation(vacation)
            _uiMessage.emit("Vacation removed")
        }
    }

    fun saveManualHoliday(date: LocalDate, name: String, notes: String = "") {
        viewModelScope.launch {
            if (name.isBlank()) {
                _uiMessage.emit("Please enter a holiday name")
                return@launch
            }
            repository.saveHoliday(
                HolidayEntity(
                    date = date.toString(),
                    name = name.trim(),
                    source = HolidaySource.MANUAL.name,
                    stateRegion = selectedState.value,
                    status = HolidayStatus.CONFIRMED.name,
                    notes = notes.trim()
                )
            )
            _uiMessage.emit("Holiday '${name.trim()}' added")
        }
    }

    fun confirmHoliday(holiday: HolidayEntity) {
        viewModelScope.launch {
            repository.updateHolidayStatus(holiday, HolidayStatus.CONFIRMED)
            _uiMessage.emit("'${holiday.name}' confirmed as holiday")
        }
    }

    fun rejectHoliday(holiday: HolidayEntity) {
        viewModelScope.launch {
            repository.updateHolidayStatus(holiday, HolidayStatus.REJECTED)
            _uiMessage.emit("'${holiday.name}' dismissed")
        }
    }

    fun deleteHoliday(holiday: HolidayEntity) {
        viewModelScope.launch {
            repository.deleteHoliday(holiday)
            _uiMessage.emit("Holiday removed")
        }
    }

    fun setWorkingSundayOverride(date: LocalDate, isWorkingDay: Boolean, note: String = "") {
        viewModelScope.launch {
            repository.setWorkingSundayOverride(date, isWorkingDay, note)
            _uiMessage.emit(
                if (isWorkingDay) "$date marked as a working Sunday"
                else "$date restored as a Sunday holiday"
            )
        }
    }

    fun saveExam(exam: ExamEntity) {
        viewModelScope.launch {
            if (exam.name.isBlank()) {
                _uiMessage.emit("Please enter an exam name")
                return@launch
            }
            repository.saveExam(exam.copy(name = exam.name.trim()))
            _uiMessage.emit("Exam '${exam.name.trim()}' saved")
        }
    }

    fun deleteExam(exam: ExamEntity) {
        viewModelScope.launch {
            repository.deleteExam(exam)
            _uiMessage.emit("Exam removed")
        }
    }

    fun refreshDeviceCalendars() {
        val helper = calendarHelper ?: return
        _calendarPermissionGranted.value = helper.hasReadPermission()
        if (!helper.hasReadPermission()) {
            _deviceCalendars.value = emptyList()
            _calendarError.value = "Calendar permission is required to view synced Google Calendars."
            return
        }
        viewModelScope.launch {
            val result = withContext(Dispatchers.IO) { helper.getAvailableCalendars() }
            when (result) {
                is CalendarSyncResult.Success -> {
                    _deviceCalendars.value = result.data
                    _calendarError.value = null
                    if (result.data.isEmpty()) {
                        _calendarError.value = "No synced calendars found on this device."
                    }
                }
                is CalendarSyncResult.PermissionDenied -> {
                    _calendarPermissionGranted.value = false
                    _calendarError.value = "Calendar permission denied."
                }
                is CalendarSyncResult.Error -> {
                    _calendarError.value = result.message
                }
            }
        }
    }

    fun syncCalendarEvents(calendar: DeviceCalendarInfo) {
        val helper = calendarHelper ?: return
        viewModelScope.launch {
            repository.setSelectedCalendar(calendar.id, calendar.displayName)
            val from = LocalDate.now().minusMonths(2)
            val to = LocalDate.now().plusMonths(12)
            val result = withContext(Dispatchers.IO) {
                helper.fetchEventsInRange(
                    calendarId = calendar.id,
                    calendarName = calendar.displayName,
                    fromDate = from,
                    toDate = to,
                    isHolidayCalendar = calendar.isHolidayCalendar
                )
            }
            when (result) {
                is CalendarSyncResult.Success -> {
                    _importedCalendarEvents.value = result.data
                    _calendarError.value = null
                    var suggestionsAdded = 0
                    for (event in result.data) {
                        if (event.isLikelyPublicHoliday) {
                            val inserted = repository.addSuggestedHolidayIfAbsent(
                                HolidayEntity(
                                    date = event.date.toString(),
                                    name = event.title,
                                    source = HolidaySource.GOOGLE_CALENDAR.name,
                                    stateRegion = selectedState.value,
                                    status = HolidayStatus.SUGGESTED.name,
                                    externalEventId = AttendanceEngine.buildCalendarEventKey(
                                        externalId = event.externalId,
                                        date = event.date.toString(),
                                        title = event.title
                                    ),
                                    notes = event.description.take(200)
                                )
                            )
                            if (inserted) suggestionsAdded++
                        }
                    }
                    _uiMessage.emit(
                        if (suggestionsAdded > 0) "Found $suggestionsAdded new holiday suggestion(s) to review"
                        else "Synced ${result.data.size} calendar event(s)"
                    )
                }
                is CalendarSyncResult.PermissionDenied -> {
                    _calendarPermissionGranted.value = false
                    _uiMessage.emit("Calendar permission required to sync")
                }
                is CalendarSyncResult.Error -> {
                    _calendarError.value = result.message
                    _uiMessage.emit(result.message)
                }
            }
        }
    }

    fun exportExamToCalendar(exam: ExamEntity, subjectName: String) {
        val helper = calendarHelper ?: return
        viewModelScope.launch {
            val calendarsRes = withContext(Dispatchers.IO) { helper.getAvailableCalendars() }
            if (calendarsRes is CalendarSyncResult.PermissionDenied) {
                _uiMessage.emit("Grant calendar read & write permission to export exams")
                return@launch
            }
            if (calendarsRes !is CalendarSyncResult.Success) {
                _uiMessage.emit("Unable to access device calendars")
                return@launch
            }
            val selectedId = selectedCalendarId.value
            val targetCal = calendarsRes.data.firstOrNull { it.id == selectedId && it.isWritable }
                ?: calendarsRes.data.firstOrNull { it.isWritable }
            if (targetCal == null) {
                _uiMessage.emit("No writable Google/local calendar available on this device")
                return@launch
            }
            val exportRes = withContext(Dispatchers.IO) {
                helper.exportExamToCalendar(targetCal.id, exam, subjectName)
            }
            when (exportRes) {
                is CalendarSyncResult.Success -> {
                    repository.saveExam(exam.copy(googleCalendarEventId = exportRes.data))
                    _uiMessage.emit("Exam exported to ${targetCal.displayName}")
                }
                is CalendarSyncResult.PermissionDenied -> {
                    _uiMessage.emit("Calendar write permission required")
                }
                is CalendarSyncResult.Error -> {
                    _uiMessage.emit(exportRes.message)
                }
            }
        }
    }

    fun setThemeMode(mode: ThemeMode) {
        viewModelScope.launch { repository.setThemeMode(mode) }
    }

    fun setGlobalTarget(target: Double) {
        viewModelScope.launch {
            repository.setGlobalTarget(target)
            _uiMessage.emit("Global target updated to ${target.toInt()}%")
        }
    }

    fun setSelectedState(state: String) {
        viewModelScope.launch {
            repository.setSelectedState(state)
            _uiMessage.emit("Region set to $state")
        }
    }

    fun setExamRemindersEnabled(enabled: Boolean) {
        viewModelScope.launch { repository.setExamRemindersEnabled(enabled) }
    }

    fun resetAllData() {
        viewModelScope.launch {
            repository.resetAllData()
            _uiMessage.emit("All data cleared")
        }
    }
}

class AttendanceViewModelFactory(
    private val repository: AttendanceRepository,
    private val calendarHelper: CalendarProviderHelper? = null
) : ViewModelProvider.Factory {
    @Suppress("UNCHECKED_CAST")
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        if (modelClass.isAssignableFrom(AttendanceViewModel::class.java)) {
            return AttendanceViewModel(repository, calendarHelper) as T
        }
        throw IllegalArgumentException("Unknown ViewModel class")
    }
}
