package com.example.ui.screens.dashboard

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material.icons.outlined.BeachAccess
import androidx.compose.material.icons.outlined.EventNote
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.local.entity.ExamEntity
import com.example.data.local.entity.ExamType
import com.example.data.local.entity.SubjectEntity
import com.example.domain.DayExclusionReason
import com.example.model.AttendanceStatus
import com.example.model.OverallStats
import com.example.ui.AttendanceViewModel
import com.example.ui.components.CircularAttendanceGauge
import com.example.ui.components.QuickMarkCustomDialog
import com.example.ui.components.SubjectAttendanceCard
import com.example.ui.components.TodayClassCard
import com.example.ui.screens.subjects.AddEditSubjectDialog
import com.example.ui.theme.AbsentRed
import com.example.ui.theme.HolidayAmber
import com.example.ui.theme.PresentGreen
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.time.temporal.ChronoUnit

private val ExamDateFormatter = DateTimeFormatter.ofPattern("dd MMM")

@Composable
fun DashboardScreen(
    viewModel: AttendanceViewModel,
    onNavigateToTimetable: () -> Unit,
    onNavigateToSubjects: () -> Unit,
    onNavigateToExams: () -> Unit,
    onOpenSubjectDetail: (Long) -> Unit,
    modifier: Modifier = Modifier
) {
    val overallStats by viewModel.overallStats.collectAsStateWithLifecycle()
    val subjectsWithStats by viewModel.subjectsWithStats.collectAsStateWithLifecycle()
    val todayClasses by viewModel.todayClasses.collectAsStateWithLifecycle()
    val todayExclusion by viewModel.todayExclusion.collectAsStateWithLifecycle()
    val allSubjects by viewModel.allSubjects.collectAsStateWithLifecycle()
    val upcomingExams by viewModel.upcomingExams.collectAsStateWithLifecycle()

    var showQuickMarkDialog by remember { mutableStateOf(false) }
    var showAddSubjectDialog by remember { mutableStateOf(false) }
    var selectedSubjectForEdit by remember { mutableStateOf<SubjectEntity?>(null) }

    val subjectMap = remember(allSubjects) { allSubjects.associateBy { it.id } }
    val nextExam = upcomingExams.firstOrNull()

    LazyColumn(
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 32.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
        modifier = modifier.fillMaxSize()
    ) {
        // 1. Overall Attendance Hero + Prominent Quick Mark Action
        item {
            OverallHeroCard(
                stats = overallStats,
                hasSubjects = allSubjects.isNotEmpty(),
                onQuickMark = {
                    if (allSubjects.isEmpty()) showAddSubjectDialog = true
                    else showQuickMarkDialog = true
                }
            )
        }

        // 2. Upcoming Examination Reminder (only when relevant)
        if (nextExam != null) {
            item {
                UpcomingExamBanner(
                    exam = nextExam,
                    subjectName = subjectMap[nextExam.subjectId]?.name ?: "Subject",
                    onClick = onNavigateToExams
                )
            }
        }

        // 3. Today's Classes Section
        item {
            val today = LocalDate.now()
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = "Today's Classes",
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    Text(
                        text = "${today.dayOfWeek.name.lowercase().replaceFirstChar { it.uppercase() }}, ${today.format(ExamDateFormatter)}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                TextButton(onClick = onNavigateToTimetable) {
                    Text("Timetable")
                }
            }
        }

        if (todayExclusion != null && todayClasses.isEmpty()) {
            item {
                DayExclusionCard(reason = todayExclusion!!)
            }
        } else if (todayClasses.isEmpty()) {
            item {
                Card(
                    shape = RoundedCornerShape(14.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(
                            text = if (allSubjects.isEmpty()) "No timetable entries yet" else "No classes scheduled for today",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        if (allSubjects.isNotEmpty()) {
                            Spacer(modifier = Modifier.height(8.dp))
                            OutlinedButton(onClick = { showQuickMarkDialog = true }) {
                                Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Log Extra Class")
                            }
                        }
                    }
                }
            }
        } else {
            items(todayClasses, key = { "today_${it.subject.id}_${it.slot?.id ?: 0}" }) { classItem ->
                TodayClassCard(
                    item = classItem,
                    onStatusSelected = { status ->
                        viewModel.toggleOrRemoveAttendance(
                            subjectId = classItem.subject.id,
                            date = LocalDate.now(),
                            targetStatus = status,
                            currentStatus = classItem.status
                        )
                    }
                )
            }
        }

        // 4. Subject Attendance Overview
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Subject Overview",
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.onBackground
                )

                TextButton(
                    onClick = if (subjectsWithStats.isEmpty()) {
                        { showAddSubjectDialog = true }
                    } else {
                        onNavigateToSubjects
                    }
                ) {
                    Text(if (subjectsWithStats.isEmpty()) "Add Subject" else "View All (${subjectsWithStats.size})")
                }
            }
        }

        if (subjectsWithStats.isEmpty()) {
            item {
                Card(
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(
                            text = "No subjects added yet",
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold)
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = "Add your courses to start tracking attendance and safe absences.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(modifier = Modifier.height(14.dp))
                        Button(
                            onClick = { showAddSubjectDialog = true },
                            modifier = Modifier.testTag("dashboard_add_first_subject_btn")
                        ) {
                            Text("Add First Subject")
                        }
                    }
                }
            }
        } else {
            items(subjectsWithStats.take(4), key = { "sub_${it.subject.id}" }) { item ->
                SubjectAttendanceCard(
                    item = item,
                    onQuickPresent = {
                        viewModel.markAttendance(item.subject.id, LocalDate.now(), AttendanceStatus.PRESENT)
                    },
                    onQuickAbsent = {
                        viewModel.markAttendance(item.subject.id, LocalDate.now(), AttendanceStatus.ABSENT)
                    },
                    onClick = { onOpenSubjectDetail(item.subject.id) },
                    onMoreOptions = { selectedSubjectForEdit = item.subject }
                )
            }
        }
    }

    if (showQuickMarkDialog) {
        QuickMarkCustomDialog(
            subjects = allSubjects,
            initialDate = LocalDate.now(),
            onDismiss = { showQuickMarkDialog = false },
            onSave = { subjectId, date, status, note ->
                viewModel.markAttendance(subjectId, date, status, note = note)
                showQuickMarkDialog = false
            }
        )
    }

    if (showAddSubjectDialog) {
        AddEditSubjectDialog(
            onDismiss = { showAddSubjectDialog = false },
            onSave = { subject ->
                viewModel.saveSubject(subject)
                showAddSubjectDialog = false
            }
        )
    }

    selectedSubjectForEdit?.let { subject ->
        AddEditSubjectDialog(
            initialSubject = subject,
            onDismiss = { selectedSubjectForEdit = null },
            onSave = { updated ->
                viewModel.saveSubject(updated)
                selectedSubjectForEdit = null
            },
            onDelete = { toDelete ->
                viewModel.deleteSubject(toDelete)
                selectedSubjectForEdit = null
            }
        )
    }
}

@Composable
private fun OverallHeroCard(
    stats: OverallStats,
    hasSubjects: Boolean,
    onQuickMark: () -> Unit
) {
    Card(
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(20.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            CircularAttendanceGauge(
                percentage = stats.overallPercentage,
                targetPercentage = stats.globalTarget,
                totalClasses = stats.totalEffectiveClasses,
                subtitle = "Overall Attendance"
            )

            Spacer(modifier = Modifier.height(16.dp))

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f))
                    .padding(vertical = 12.dp, horizontal = 16.dp),
                horizontalArrangement = Arrangement.SpaceAround
            ) {
                StatCounterItem(count = stats.totalPresent, label = "Present", color = PresentGreen)
                StatCounterItem(count = stats.totalAbsent, label = "Absent", color = AbsentRed)
                StatCounterItem(count = stats.totalHoliday, label = "Holiday", color = HolidayAmber)
            }

            Spacer(modifier = Modifier.height(12.dp))

            val bannerColor = when {
                stats.totalEffectiveClasses == 0 -> MaterialTheme.colorScheme.primary
                stats.isAboveTarget -> PresentGreen
                else -> AbsentRed
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(10.dp))
                    .background(bannerColor.copy(alpha = 0.12f))
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = if (stats.totalEffectiveClasses == 0 || stats.isAboveTarget) {
                        Icons.Default.CheckCircle
                    } else {
                        Icons.Default.Warning
                    },
                    contentDescription = null,
                    tint = bannerColor,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = when {
                        stats.totalEffectiveClasses == 0 -> "No attendance recorded yet."
                        stats.isTargetImpossible -> "100% goal requires zero absences."
                        stats.isAboveTarget -> "Safe to miss ${stats.overallSafeBunks} class${if (stats.overallSafeBunks != 1) "es" else ""} overall."
                        else -> "Attend ${stats.overallClassesNeeded} next class${if (stats.overallClassesNeeded != 1) "es" else ""} to reach ${stats.globalTarget.toInt()}%."
                    },
                    style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Medium),
                    color = bannerColor
                )
            }

            Spacer(modifier = Modifier.height(14.dp))

            Button(
                onClick = onQuickMark,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .testTag("dashboard_quick_mark_btn")
            ) {
                Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = if (hasSubjects) "Mark Attendance" else "Add First Subject",
                    fontWeight = FontWeight.SemiBold
                )
            }
        }
    }
}

@Composable
private fun UpcomingExamBanner(
    exam: ExamEntity,
    subjectName: String,
    onClick: () -> Unit
) {
    val examDate = try { LocalDate.parse(exam.date) } catch (_: Exception) { null }
    val daysAway = examDate?.let { ChronoUnit.DAYS.between(LocalDate.now(), it) }
    val countdownLabel = when (daysAway) {
        null -> exam.date
        0L -> "Today"
        1L -> "Tomorrow"
        else -> "In $daysAway days"
    }

    Card(
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.35f)),
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .testTag("upcoming_exam_banner")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.weight(1f)
            ) {
                Icon(
                    imageVector = Icons.Outlined.EventNote,
                    contentDescription = "Upcoming exam",
                    tint = MaterialTheme.colorScheme.tertiary,
                    modifier = Modifier.size(22.dp)
                )
                Spacer(modifier = Modifier.width(12.dp))
                Column {
                    Text(
                        text = "${exam.name} • $subjectName",
                        style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = "${ExamType.fromString(exam.type).displayName}${if (exam.startTime.isNotBlank()) " • ${exam.startTime}" else ""}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            Text(
                text = countdownLabel,
                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                color = MaterialTheme.colorScheme.tertiary
            )
        }
    }
}

@Composable
private fun DayExclusionCard(reason: DayExclusionReason) {
    val (title, subtitle) = when (reason) {
        is DayExclusionReason.DefaultSunday ->
            "Sunday Holiday" to "Excluded from expected classes by default. You can override individual Sundays in Calendar."
        is DayExclusionReason.Vacation ->
            "Vacation: ${reason.name}" to "Excluded from expected working days."
        is DayExclusionReason.ConfirmedHoliday ->
            "Holiday: ${reason.names.joinToString(", ")}" to "Confirmed holiday excluded from attendance calculations."
    }

    Card(
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(containerColor = HolidayAmber.copy(alpha = 0.12f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = Icons.Outlined.BeachAccess,
                contentDescription = null,
                tint = HolidayAmber,
                modifier = Modifier.size(22.dp)
            )
            Spacer(modifier = Modifier.width(12.dp))
            Column {
                Text(
                    text = title,
                    style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
private fun StatCounterItem(
    count: Int,
    label: String,
    color: androidx.compose.ui.graphics.Color
) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(
            text = count.toString(),
            style = MaterialTheme.typography.titleLarge.copy(
                fontWeight = FontWeight.Bold,
                fontSize = 20.sp
            ),
            color = color
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}
