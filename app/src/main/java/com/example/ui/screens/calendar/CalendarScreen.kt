package com.example.ui.screens.calendar

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.outlined.BeachAccess
import androidx.compose.material.icons.outlined.EventNote
import androidx.compose.material.icons.outlined.WorkOutline
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.local.entity.AttendanceRecordEntity
import com.example.data.local.entity.ExamEntity
import com.example.data.local.entity.ExamType
import com.example.data.local.entity.HolidayEntity
import com.example.data.local.entity.VacationEntity
import com.example.data.local.entity.WorkingDayOverrideEntity
import com.example.domain.AttendanceEngine
import com.example.domain.DayExclusionReason
import com.example.model.AttendanceStatus
import com.example.ui.AttendanceViewModel
import com.example.ui.components.QuickMarkCustomDialog
import com.example.ui.components.TodayClassCard
import com.example.ui.theme.AbsentRed
import com.example.ui.theme.HolidayAmber
import com.example.ui.theme.PresentGreen
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.YearMonth
import java.time.format.DateTimeFormatter
import java.util.Locale

private val MonthYearFormatter = DateTimeFormatter.ofPattern("MMMM yyyy")
private val FullDateFormatter = DateTimeFormatter.ofPattern("EEE, dd MMM yyyy")

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun CalendarScreen(
    viewModel: AttendanceViewModel,
    onNavigateToHolidays: () -> Unit,
    onNavigateToExams: () -> Unit,
    modifier: Modifier = Modifier
) {
    val selectedDate by viewModel.selectedDate.collectAsStateWithLifecycle()
    val scheduledClasses by viewModel.selectedDateClasses.collectAsStateWithLifecycle()
    val selectedExclusion by viewModel.selectedDateExclusion.collectAsStateWithLifecycle()
    val allRecords by viewModel.allAttendanceRecords.collectAsStateWithLifecycle()
    val allSubjects by viewModel.allSubjects.collectAsStateWithLifecycle()
    val vacations by viewModel.allVacations.collectAsStateWithLifecycle()
    val holidays by viewModel.allHolidays.collectAsStateWithLifecycle()
    val overrides by viewModel.allWorkingDayOverrides.collectAsStateWithLifecycle()
    val exams by viewModel.allExams.collectAsStateWithLifecycle()
    val monthSummary by viewModel.selectedMonthSummary.collectAsStateWithLifecycle()
    val currentYearMonth by viewModel.selectedMonth.collectAsStateWithLifecycle()

    var showQuickMarkDialog by remember { mutableStateOf(false) }

    val recordsByDate = remember(allRecords) { allRecords.groupBy { it.date } }
    val examsByDate = remember(exams) { exams.groupBy { it.date } }
    val overrideMap = remember(overrides) { overrides.associateBy { it.date } }
    val subjectMap = remember(allSubjects) { allSubjects.associateBy { it.id } }

    val selectedDateExams = examsByDate[selectedDate.toString()] ?: emptyList()
    val isSelectedSunday = selectedDate.dayOfWeek == DayOfWeek.SUNDAY
    val isSelectedWorkingSunday = isSelectedSunday && AttendanceEngine.isSundayWorkingOverride(selectedDate, overrideMap)

    LazyColumn(
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 32.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
        modifier = modifier.fillMaxSize()
    ) {
        // Calendar Month Card
        item {
            Card(
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        IconButton(
                            onClick = { viewModel.setSelectedMonth(currentYearMonth.minusMonths(1)) },
                            modifier = Modifier.testTag("prev_month_btn")
                        ) {
                            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Previous month")
                        }
                        Text(
                            text = currentYearMonth.format(MonthYearFormatter),
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                        )
                        IconButton(
                            onClick = { viewModel.setSelectedMonth(currentYearMonth.plusMonths(1)) },
                            modifier = Modifier.testTag("next_month_btn")
                        ) {
                            Icon(Icons.AutoMirrored.Filled.ArrowForward, contentDescription = "Next month")
                        }
                    }

                    Spacer(modifier = Modifier.height(6.dp))

                    val daysOfWeek = listOf("Mon", "Tue", "Wed", "Thu", "Fri", "Sat", "Sun")
                    Row(modifier = Modifier.fillMaxWidth()) {
                        daysOfWeek.forEachIndexed { idx, dayName ->
                            Text(
                                text = dayName,
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                color = if (idx == 6) HolidayAmber else MaterialTheme.colorScheme.onSurfaceVariant,
                                textAlign = TextAlign.Center,
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(6.dp))

                    MonthGrid(
                        yearMonth = currentYearMonth,
                        selectedDate = selectedDate,
                        recordsByDate = recordsByDate,
                        examsByDate = examsByDate,
                        vacations = vacations,
                        holidays = holidays,
                        overrideMap = overrideMap,
                        onDateSelected = { viewModel.setSelectedDate(it) }
                    )

                    Spacer(modifier = Modifier.height(10.dp))

                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        LegendDot(PresentGreen, "Present")
                        LegendDot(AbsentRed, "Absent")
                        LegendDot(HolidayAmber, "Holiday/Sun")
                        LegendDot(MaterialTheme.colorScheme.secondary, "Vacation")
                        LegendDot(MaterialTheme.colorScheme.tertiary, "Exam")
                    }
                }
            }
        }

        // Monthly Summary Strip
        item {
            Card(
                shape = RoundedCornerShape(14.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.SpaceAround
                ) {
                    CompactMonthStat(String.format(Locale.US, "%.0f%%", monthSummary.percentage), "Attendance")
                    CompactMonthStat(monthSummary.expectedClassDays.toString(), "Class Days")
                    CompactMonthStat((monthSummary.confirmedHolidayDays + monthSummary.vacationDays).toString(), "Off Days")
                    CompactMonthStat(monthSummary.examCount.toString(), "Exams")
                }
            }
        }

        // Selected Date Header + Actions
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = selectedDate.format(FullDateFormatter),
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                    )
                    val dayRecords = recordsByDate[selectedDate.toString()] ?: emptyList()
                    val statusLine = when {
                        isSelectedWorkingSunday -> "Working Sunday override"
                        selectedExclusion is DayExclusionReason.Vacation -> "Vacation: ${(selectedExclusion as DayExclusionReason.Vacation).name}"
                        selectedExclusion is DayExclusionReason.ConfirmedHoliday -> "Holiday: ${(selectedExclusion as DayExclusionReason.ConfirmedHoliday).names.joinToString(", ")}"
                        selectedExclusion is DayExclusionReason.DefaultSunday -> "Sunday (Holiday by default)"
                        dayRecords.isEmpty() -> "Regular day • No attendance logged"
                        else -> {
                            val p = dayRecords.count { it.status == AttendanceStatus.PRESENT.name }
                            val a = dayRecords.count { it.status == AttendanceStatus.ABSENT.name }
                            val h = dayRecords.count { it.status == AttendanceStatus.HOLIDAY.name }
                            "$p Present • $a Absent • $h Holiday"
                        }
                    }
                    Text(
                        text = statusLine,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                OutlinedButton(onClick = { showQuickMarkDialog = true }) {
                    Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Mark")
                }
            }
        }

        // Working Sunday Override Toggle
        if (isSelectedSunday) {
            item {
                Card(
                    shape = RoundedCornerShape(14.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.WorkOutline,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary
                            )
                            Spacer(modifier = Modifier.width(10.dp))
                            Column {
                                Text(
                                    text = "Mark as Working Day",
                                    style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold)
                                )
                                Text(
                                    text = "Applies only to $selectedDate",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                        Switch(
                            checked = isSelectedWorkingSunday,
                            onCheckedChange = { checked ->
                                viewModel.setWorkingSundayOverride(selectedDate, checked)
                            },
                            modifier = Modifier.testTag("working_sunday_override_switch")
                        )
                    }
                }
            }
        }

        // Vacation / Confirmed Holiday Banner
        if (selectedExclusion is DayExclusionReason.Vacation || selectedExclusion is DayExclusionReason.ConfirmedHoliday) {
            item {
                Card(
                    shape = RoundedCornerShape(14.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.35f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(modifier = Modifier.weight(1f), verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Outlined.BeachAccess, contentDescription = null, tint = MaterialTheme.colorScheme.secondary)
                            Spacer(modifier = Modifier.width(10.dp))
                            Text(
                                text = "Excluded from expected classes. Historical records remain preserved.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                        TextButton(onClick = onNavigateToHolidays) { Text("Manage") }
                    }
                }
            }
        }

        // Scheduled Examinations on this date (completely separate from attendance)
        if (selectedDateExams.isNotEmpty()) {
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Examinations (${selectedDateExams.size})",
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.tertiary
                    )
                    TextButton(onClick = onNavigateToExams) { Text("View All") }
                }
            }
            items(selectedDateExams, key = { "exam_${it.id}" }) { exam ->
                ExamCalendarCard(
                    exam = exam,
                    subjectName = subjectMap[exam.subjectId]?.name ?: "Subject"
                )
            }
        }

        // Classes / Attendance Records
        if (scheduledClasses.isEmpty()) {
            item {
                Card(
                    shape = RoundedCornerShape(12.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(18.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(
                            text = if (selectedExclusion != null) {
                                "No classes expected on this excluded day"
                            } else {
                                "No classes or records for this date"
                            },
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Button(onClick = { showQuickMarkDialog = true }) {
                            Text("Log Attendance")
                        }
                    }
                }
            }
        } else {
            items(scheduledClasses, key = { "cal_${it.subject.id}_${it.slot?.id ?: 0}_$selectedDate" }) { classItem ->
                TodayClassCard(
                    item = classItem,
                    onStatusSelected = { status ->
                        viewModel.toggleOrRemoveAttendance(
                            subjectId = classItem.subject.id,
                            date = selectedDate,
                            targetStatus = status,
                            currentStatus = classItem.status
                        )
                    }
                )
            }
        }
    }

    if (showQuickMarkDialog) {
        QuickMarkCustomDialog(
            subjects = allSubjects,
            initialDate = selectedDate,
            onDismiss = { showQuickMarkDialog = false },
            onSave = { subjectId, date, status, note ->
                viewModel.markAttendance(subjectId, date, status, note = note)
                showQuickMarkDialog = false
            }
        )
    }
}

@Composable
private fun MonthGrid(
    yearMonth: YearMonth,
    selectedDate: LocalDate,
    recordsByDate: Map<String, List<AttendanceRecordEntity>>,
    examsByDate: Map<String, List<ExamEntity>>,
    vacations: List<VacationEntity>,
    holidays: List<HolidayEntity>,
    overrideMap: Map<String, WorkingDayOverrideEntity>,
    onDateSelected: (LocalDate) -> Unit
) {
    val firstDayOfMonth = yearMonth.atDay(1)
    val daysInMonth = yearMonth.lengthOfMonth()
    val offset = firstDayOfMonth.dayOfWeek.value - 1
    val totalCells = (offset + daysInMonth + 6) / 7 * 7

    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        for (row in 0 until (totalCells / 7)) {
            Row(modifier = Modifier.fillMaxWidth()) {
                for (col in 0 until 7) {
                    val dayNumber = (row * 7 + col) - offset + 1
                    if (dayNumber in 1..daysInMonth) {
                        val cellDate = yearMonth.atDay(dayNumber)
                        val dateStr = cellDate.toString()
                        val exclusion = AttendanceEngine.getDayExclusionReason(cellDate, vacations, holidays, overrideMap)
                        val isWorkingSunday = cellDate.dayOfWeek == DayOfWeek.SUNDAY &&
                            AttendanceEngine.isSundayWorkingOverride(cellDate, overrideMap)

                        DayCell(
                            dayNumber = dayNumber,
                            isSelected = cellDate == selectedDate,
                            isToday = cellDate == LocalDate.now(),
                            exclusion = exclusion,
                            isWorkingSunday = isWorkingSunday,
                            hasExam = !examsByDate[dateStr].isNullOrEmpty(),
                            records = recordsByDate[dateStr] ?: emptyList(),
                            onClick = { onDateSelected(cellDate) },
                            modifier = Modifier.weight(1f)
                        )
                    } else {
                        Spacer(modifier = Modifier.weight(1f))
                    }
                }
            }
        }
    }
}

@Composable
private fun DayCell(
    dayNumber: Int,
    isSelected: Boolean,
    isToday: Boolean,
    exclusion: DayExclusionReason?,
    isWorkingSunday: Boolean,
    hasExam: Boolean,
    records: List<AttendanceRecordEntity>,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val hasPresent = records.any { it.status == AttendanceStatus.PRESENT.name }
    val hasAbsent = records.any { it.status == AttendanceStatus.ABSENT.name }
    val hasHoliday = records.any { it.status == AttendanceStatus.HOLIDAY.name }

    val bgColor = when {
        isSelected -> MaterialTheme.colorScheme.primaryContainer
        exclusion is DayExclusionReason.Vacation -> MaterialTheme.colorScheme.secondary.copy(alpha = 0.14f)
        exclusion is DayExclusionReason.ConfirmedHoliday -> HolidayAmber.copy(alpha = 0.16f)
        exclusion is DayExclusionReason.DefaultSunday -> MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f)
        isWorkingSunday -> PresentGreen.copy(alpha = 0.14f)
        isToday -> MaterialTheme.colorScheme.surfaceVariant
        else -> Color.Transparent
    }

    val textColor = when {
        isSelected -> MaterialTheme.colorScheme.onPrimaryContainer
        exclusion is DayExclusionReason.DefaultSunday -> HolidayAmber
        exclusion is DayExclusionReason.ConfirmedHoliday -> HolidayAmber
        exclusion is DayExclusionReason.Vacation -> MaterialTheme.colorScheme.secondary
        else -> MaterialTheme.colorScheme.onSurface
    }

    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .aspectRatio(1f)
            .padding(2.dp)
            .clip(RoundedCornerShape(8.dp))
            .background(bgColor)
            .border(
                width = if (isToday && !isSelected) 1.5.dp else if (hasExam && !isSelected) 1.dp else 0.dp,
                color = when {
                    isToday && !isSelected -> MaterialTheme.colorScheme.primary
                    hasExam && !isSelected -> MaterialTheme.colorScheme.tertiary
                    else -> Color.Transparent
                },
                shape = RoundedCornerShape(8.dp)
            )
            .clickable(onClick = onClick)
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Text(
                text = dayNumber.toString(),
                style = MaterialTheme.typography.bodySmall.copy(
                    fontWeight = if (isSelected || isToday || hasExam) FontWeight.Bold else FontWeight.Normal,
                    fontSize = 12.sp
                ),
                color = textColor
            )
            if (records.isNotEmpty() || hasExam) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(2.dp),
                    modifier = Modifier.padding(top = 2.dp)
                ) {
                    if (hasPresent) Dot(PresentGreen)
                    if (hasAbsent) Dot(AbsentRed)
                    if (hasHoliday) Dot(HolidayAmber)
                    if (hasExam) Dot(MaterialTheme.colorScheme.tertiary)
                }
            }
        }
    }
}

@Composable
private fun ExamCalendarCard(exam: ExamEntity, subjectName: String) {
    Card(
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.25f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(Icons.Outlined.EventNote, contentDescription = null, tint = MaterialTheme.colorScheme.tertiary)
            Spacer(modifier = Modifier.width(10.dp))
            Column {
                Text(
                    text = "${exam.name} • $subjectName",
                    style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold)
                )
                Text(
                    text = buildString {
                        append(ExamType.fromString(exam.type).displayName)
                        if (exam.startTime.isNotBlank()) append(" • ${exam.startTime}")
                        if (exam.endTime.isNotBlank()) append("-${exam.endTime}")
                        append(" (Separate from attendance)")
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
private fun Dot(color: Color) {
    Box(
        modifier = Modifier
            .size(4.dp)
            .clip(CircleShape)
            .background(color)
    )
}

@Composable
private fun LegendDot(color: Color, label: String) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(
            modifier = Modifier
                .size(8.dp)
                .clip(CircleShape)
                .background(color)
        )
        Spacer(modifier = Modifier.width(4.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
private fun CompactMonthStat(value: String, label: String) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(value, style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold))
        Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}
