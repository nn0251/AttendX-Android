package com.example.ui.screens.exams

import android.Manifest
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.EventNote
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.local.entity.ExamEntity
import com.example.data.local.entity.ExamType
import com.example.data.local.entity.SubjectEntity
import com.example.domain.AttendanceEngine
import com.example.ui.AttendanceViewModel
import com.example.ui.components.DatePickerField
import com.example.ui.theme.AbsentRed
import java.time.LocalDate

@Composable
fun ExamsScreen(
    viewModel: AttendanceViewModel,
    modifier: Modifier = Modifier
) {
    val allExams by viewModel.allExams.collectAsStateWithLifecycle()
    val allSubjects by viewModel.allSubjects.collectAsStateWithLifecycle()

    var showCompleted by remember { mutableStateOf(false) }
    var showAddDialog by remember { mutableStateOf(false) }
    var editingExam by remember { mutableStateOf<ExamEntity?>(null) }
    var deletingExam by remember { mutableStateOf<ExamEntity?>(null) }
    var pendingExportExam by remember { mutableStateOf<Pair<ExamEntity, String>?>(null) }

    val calendarWriteLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { grants ->
        val granted = grants[Manifest.permission.READ_CALENDAR] == true &&
            grants[Manifest.permission.WRITE_CALENDAR] == true
        val pending = pendingExportExam
        pendingExportExam = null
        if (granted && pending != null) {
            viewModel.exportExamToCalendar(pending.first, pending.second)
        }
    }

    val subjectMap = remember(allSubjects) { allSubjects.associateBy { it.id } }
    val today = LocalDate.now()
    val displayedExams = remember(allExams, showCompleted, today) {
        allExams.filter { exam ->
            val d = AttendanceEngine.parseDateOrNull(exam.date) ?: return@filter false
            if (showCompleted) d.isBefore(today) else !d.isBefore(today)
        }.sortedBy { it.date }
    }

    Box(modifier = modifier.fillMaxSize()) {
        LazyColumn(
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 96.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier.fillMaxSize()
        ) {
            item {
                Column {
                    Text(
                        text = "Examinations are tracked separately and never affect attendance percentages or safe absence calculations.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        FilterChip(
                            selected = !showCompleted,
                            onClick = { showCompleted = false },
                            label = { Text("Upcoming") },
                            modifier = Modifier.testTag("exams_upcoming_chip")
                        )
                        FilterChip(
                            selected = showCompleted,
                            onClick = { showCompleted = true },
                            label = { Text("Completed") },
                            modifier = Modifier.testTag("exams_completed_chip")
                        )
                    }
                }
            }

            if (displayedExams.isEmpty()) {
                item {
                    Card(
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(28.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.EventNote,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(44.dp)
                            )
                            Spacer(modifier = Modifier.height(10.dp))
                            Text(
                                text = if (showCompleted) "No completed exams" else "No upcoming examinations",
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = if (allSubjects.isEmpty()) {
                                    "Add a subject first to schedule an examination."
                                } else {
                                    "Tap + to add internal, practical, midterm, or final exams."
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            } else {
                items(displayedExams, key = { it.id }) { exam ->
                    val subjectName = subjectMap[exam.subjectId]?.name ?: "Subject"
                    Card(
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(16.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = exam.name,
                                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                                    )
                                    Text(
                                        text = "$subjectName • ${ExamType.fromString(exam.type).displayName}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.tertiary
                                    )
                                }
                                Row {
                                    IconButton(onClick = { editingExam = exam }) {
                                        Icon(Icons.Outlined.Edit, contentDescription = "Edit exam")
                                    }
                                    IconButton(onClick = { deletingExam = exam }) {
                                        Icon(Icons.Outlined.Delete, contentDescription = "Delete exam", tint = AbsentRed)
                                    }
                                }
                            }
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = buildString {
                                    append(exam.date)
                                    if (exam.startTime.isNotBlank()) {
                                        append(" • ${exam.startTime}")
                                        if (exam.endTime.isNotBlank()) append(" - ${exam.endTime}")
                                    }
                                },
                                style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Medium)
                            )
                            if (exam.notes.isNotBlank()) {
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    text = exam.notes,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Spacer(modifier = Modifier.height(10.dp))
                            OutlinedButton(
                                onClick = {
                                    pendingExportExam = exam to subjectName
                                    calendarWriteLauncher.launch(
                                        arrayOf(
                                            Manifest.permission.READ_CALENDAR,
                                            Manifest.permission.WRITE_CALENDAR
                                        )
                                    )
                                },
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Icon(Icons.Outlined.CalendarMonth, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    if (exam.googleCalendarEventId != null) "Synced to Calendar" else "Export to Google Calendar"
                                )
                            }
                        }
                    }
                }
            }
        }

        FloatingActionButton(
            onClick = { showAddDialog = true },
            containerColor = MaterialTheme.colorScheme.primary,
            contentColor = MaterialTheme.colorScheme.onPrimary,
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(20.dp)
                .testTag("add_exam_fab")
        ) {
            Icon(Icons.Default.Add, contentDescription = "Add Examination")
        }
    }

    if (showAddDialog) {
        AddEditExamDialog(
            subjects = allSubjects,
            onDismiss = { showAddDialog = false },
            onSave = { exam ->
                viewModel.saveExam(exam)
                showAddDialog = false
            }
        )
    }

    editingExam?.let { exam ->
        AddEditExamDialog(
            subjects = allSubjects,
            initialExam = exam,
            onDismiss = { editingExam = null },
            onSave = { updated ->
                viewModel.saveExam(updated)
                editingExam = null
            }
        )
    }

    deletingExam?.let { exam ->
        AlertDialog(
            onDismissRequest = { deletingExam = null },
            title = { Text("Delete Examination?") },
            text = { Text("Remove '${exam.name}' from your schedule?") },
            confirmButton = {
                Button(
                    onClick = {
                        viewModel.deleteExam(exam)
                        deletingExam = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = AbsentRed)
                ) {
                    Text("Delete")
                }
            },
            dismissButton = {
                TextButton(onClick = { deletingExam = null }) { Text("Cancel") }
            }
        )
    }
}

@Composable
private fun AddEditExamDialog(
    subjects: List<SubjectEntity>,
    initialExam: ExamEntity? = null,
    onDismiss: () -> Unit,
    onSave: (ExamEntity) -> Unit
) {
    if (subjects.isEmpty()) {
        AlertDialog(
            onDismissRequest = onDismiss,
            title = { Text("No Subjects") },
            text = { Text("Please add a subject before scheduling an examination.") },
            confirmButton = { Button(onClick = onDismiss) { Text("OK") } }
        )
        return
    }

    var selectedSubjectId by remember { mutableLongStateOf(initialExam?.subjectId ?: subjects.first().id) }
    var name by remember { mutableStateOf(initialExam?.name.orEmpty()) }
    var selectedType by remember { mutableStateOf(initialExam?.let { ExamType.fromString(it.type) } ?: ExamType.INTERNAL) }
    var selectedDate by remember {
        mutableStateOf(initialExam?.let { AttendanceEngine.parseDateOrNull(it.date) } ?: LocalDate.now().plusDays(7))
    }
    var startTime by remember { mutableStateOf(initialExam?.startTime.orEmpty()) }
    var endTime by remember { mutableStateOf(initialExam?.endTime.orEmpty()) }
    var notes by remember { mutableStateOf(initialExam?.notes.orEmpty()) }
    var reminderEnabled by remember { mutableStateOf(initialExam?.reminderEnabled ?: false) }

    var subjectExpanded by remember { mutableStateOf(false) }
    var typeExpanded by remember { mutableStateOf(false) }

    val selectedSubject = subjects.firstOrNull { it.id == selectedSubjectId } ?: subjects.first()

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = if (initialExam == null) "Add Examination" else "Edit Examination",
                fontWeight = FontWeight.Bold
            )
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Box(modifier = Modifier.fillMaxWidth()) {
                    OutlinedTextField(
                        value = selectedSubject.name,
                        onValueChange = {},
                        readOnly = true,
                        label = { Text("Subject") },
                        trailingIcon = {
                            IconButton(onClick = { subjectExpanded = true }) {
                                Icon(Icons.Default.ArrowDropDown, contentDescription = "Select subject")
                            }
                        },
                        modifier = Modifier.fillMaxWidth()
                    )
                    Box(modifier = Modifier.matchParentSize().clickable { subjectExpanded = true })
                    DropdownMenu(
                        expanded = subjectExpanded,
                        onDismissRequest = { subjectExpanded = false }
                    ) {
                        subjects.forEach { sub ->
                            DropdownMenuItem(
                                text = { Text(sub.name) },
                                onClick = {
                                    selectedSubjectId = sub.id
                                    subjectExpanded = false
                                }
                            )
                        }
                    }
                }

                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Exam Name") },
                    placeholder = { Text("e.g. Unit Test 1") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                Box(modifier = Modifier.fillMaxWidth()) {
                    OutlinedTextField(
                        value = selectedType.displayName,
                        onValueChange = {},
                        readOnly = true,
                        label = { Text("Exam Type") },
                        trailingIcon = {
                            IconButton(onClick = { typeExpanded = true }) {
                                Icon(Icons.Default.ArrowDropDown, contentDescription = "Select exam type")
                            }
                        },
                        modifier = Modifier.fillMaxWidth()
                    )
                    Box(modifier = Modifier.matchParentSize().clickable { typeExpanded = true })
                    DropdownMenu(
                        expanded = typeExpanded,
                        onDismissRequest = { typeExpanded = false }
                    ) {
                        ExamType.entries.forEach { type ->
                            DropdownMenuItem(
                                text = { Text(type.displayName) },
                                onClick = {
                                    selectedType = type
                                    typeExpanded = false
                                }
                            )
                        }
                    }
                }

                DatePickerField(
                    label = "Exam Date",
                    selectedDate = selectedDate,
                    onDateSelected = { selectedDate = it }
                )

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = startTime,
                        onValueChange = { startTime = it },
                        label = { Text("Start (HH:mm)") },
                        placeholder = { Text("09:30") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = endTime,
                        onValueChange = { endTime = it },
                        label = { Text("End (HH:mm)") },
                        placeholder = { Text("11:30") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                }

                OutlinedTextField(
                    value = notes,
                    onValueChange = { notes = it },
                    label = { Text("Notes (Optional)") },
                    maxLines = 2,
                    modifier = Modifier.fillMaxWidth()
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Mark reminder preference", style = MaterialTheme.typography.bodySmall)
                    Switch(checked = reminderEnabled, onCheckedChange = { reminderEnabled = it })
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    onSave(
                        ExamEntity(
                            id = initialExam?.id ?: 0L,
                            subjectId = selectedSubjectId,
                            name = name.trim(),
                            type = selectedType.name,
                            date = selectedDate.toString(),
                            startTime = startTime.trim(),
                            endTime = endTime.trim(),
                            notes = notes.trim(),
                            reminderEnabled = reminderEnabled,
                            googleCalendarEventId = initialExam?.googleCalendarEventId
                        )
                    )
                },
                enabled = name.isNotBlank(),
                modifier = Modifier.testTag("save_exam_btn")
            ) {
                Text("Save")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}
