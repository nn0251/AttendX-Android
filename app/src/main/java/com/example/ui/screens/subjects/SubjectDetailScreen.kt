package com.example.ui.screens.subjects

import androidx.compose.foundation.background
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.Replay
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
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
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.local.entity.SubjectLifecycleEvent
import com.example.model.AttendanceStatus
import com.example.ui.AttendanceViewModel
import com.example.ui.components.DatePickerField
import com.example.ui.theme.AbsentRed
import com.example.ui.theme.HolidayAmber
import com.example.ui.theme.PresentGreen
import java.time.LocalDate
import java.util.Locale

@Composable
fun SubjectDetailScreen(
    subjectId: Long,
    viewModel: AttendanceViewModel,
    onDeleted: () -> Unit,
    modifier: Modifier = Modifier
) {
    val subjectsWithStats by viewModel.subjectsWithStats.collectAsStateWithLifecycle()
    val allRecords by viewModel.allAttendanceRecords.collectAsStateWithLifecycle()
    val allHistory by viewModel.allStatusHistory.collectAsStateWithLifecycle()

    val item = subjectsWithStats.firstOrNull { it.subject.id == subjectId }
    if (item == null) {
        Box(modifier = modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            Text("Subject not found", color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        return
    }

    val subject = item.subject
    val subjectRecords = remember(allRecords, subjectId) {
        allRecords.filter { it.subjectId == subjectId }.sortedByDescending { it.date }
    }
    val subjectHistory = remember(allHistory, subjectId) {
        allHistory.filter { it.subjectId == subjectId }.sortedByDescending { it.effectiveDate }
    }

    var showEditDialog by remember { mutableStateOf(false) }
    var showDeleteConfirm by remember { mutableStateOf(false) }
    var showCompleteDialog by remember { mutableStateOf(false) }
    var showReactivateDialog by remember { mutableStateOf(false) }

    val subjectColor = try {
        Color(android.graphics.Color.parseColor(subject.colorHex))
    } catch (_: Exception) {
        PresentGreen
    }

    LazyColumn(
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
        modifier = modifier.fillMaxSize()
    ) {
        // Summary Card
        item {
            Card(
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            modifier = Modifier
                                .size(14.dp)
                                .clip(CircleShape)
                                .background(subjectColor)
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = subject.name,
                                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold)
                            )
                            Text(
                                text = if (subject.isCompleted) {
                                    "Syllabus Completed${subject.syllabusCompletedDate?.let { " on $it" }.orEmpty()}"
                                } else {
                                    "Ongoing • Goal ${subject.targetPercentage.toInt()}%"
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = if (subject.isCompleted) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Text(
                            text = String.format(Locale.US, "%.1f%%", item.percentage),
                            style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
                            color = when {
                                item.totalEffectiveClasses == 0 -> MaterialTheme.colorScheme.onSurfaceVariant
                                item.isAboveTarget -> PresentGreen
                                else -> AbsentRed
                            }
                        )
                    }

                    Spacer(modifier = Modifier.height(14.dp))

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f))
                            .padding(12.dp),
                        horizontalArrangement = Arrangement.SpaceAround
                    ) {
                        MiniStat("Present", item.presentCount.toString(), PresentGreen)
                        MiniStat("Absent", item.absentCount.toString(), AbsentRed)
                        MiniStat("Holiday", item.holidayCount.toString(), HolidayAmber)
                        MiniStat("Expected", item.expectedClassCount.toString(), MaterialTheme.colorScheme.onSurface)
                    }

                    Spacer(modifier = Modifier.height(14.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedButton(
                            onClick = { showEditDialog = true },
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.Outlined.Edit, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Edit")
                        }
                        OutlinedButton(
                            onClick = { showDeleteConfirm = true },
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = AbsentRed),
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.Outlined.Delete, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Delete")
                        }
                    }
                }
            }
        }

        // Syllabus Completion Management
        item {
            Card(
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text(
                        text = "Syllabus Status",
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = if (subject.isCompleted) {
                            "Regular classes after ${subject.syllabusCompletedDate ?: "completion"} are excluded from expected attendance. Past records remain preserved."
                        } else {
                            "Mark the syllabus completed when regular lectures end for this subject. Attendance history will stay intact and other subjects are unaffected."
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    if (subject.isCompleted) {
                        Button(
                            onClick = { showReactivateDialog = true },
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("reactivate_subject_btn")
                        ) {
                            Icon(Icons.Outlined.Replay, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Reactivate Subject")
                        }
                    } else {
                        Button(
                            onClick = { showCompleteDialog = true },
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("mark_syllabus_completed_btn")
                        ) {
                            Icon(Icons.Outlined.CheckCircle, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Mark Syllabus Completed")
                        }
                    }

                    if (subjectHistory.isNotEmpty()) {
                        Spacer(modifier = Modifier.height(12.dp))
                        Text(
                            text = "Status History",
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold)
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        subjectHistory.forEach { entry ->
                            val label = if (entry.eventType == SubjectLifecycleEvent.COMPLETED.name) {
                                "Syllabus Completed"
                            } else {
                                "Reactivated"
                            }
                            Text(
                                text = "• $label — ${entry.effectiveDate}${if (entry.note.isNotBlank()) " (${entry.note})" else ""}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(vertical = 2.dp)
                            )
                        }
                    }
                }
            }
        }

        // Attendance Records History
        item {
            Text(
                text = "Attendance History (${subjectRecords.size})",
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
            )
        }

        if (subjectRecords.isEmpty()) {
            item {
                Card(
                    shape = RoundedCornerShape(14.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = "No attendance recorded yet for this subject.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(16.dp)
                    )
                }
            }
        } else {
            items(subjectRecords, key = { it.id }) { rec ->
                val statusColor = when (rec.status) {
                    AttendanceStatus.PRESENT.name -> PresentGreen
                    AttendanceStatus.ABSENT.name -> AbsentRed
                    else -> HolidayAmber
                }
                Card(
                    shape = RoundedCornerShape(12.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text(
                                text = rec.date,
                                style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold)
                            )
                            if (rec.note.isNotBlank()) {
                                Text(
                                    text = rec.note,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(8.dp))
                                .background(statusColor.copy(alpha = 0.15f))
                                .padding(horizontal = 10.dp, vertical = 4.dp)
                        ) {
                            Text(
                                text = rec.status.lowercase().replaceFirstChar { it.uppercase() },
                                style = MaterialTheme.typography.labelMedium.copy(
                                    fontWeight = FontWeight.Bold,
                                    color = statusColor
                                )
                            )
                        }
                    }
                }
            }
        }
    }

    if (showCompleteDialog) {
        LifecycleDateDialog(
            title = "Mark Syllabus Completed",
            description = "Classes scheduled after this date will no longer count as expected for ${subject.name}.",
            confirmLabel = "Mark Completed",
            onDismiss = { showCompleteDialog = false },
            onConfirm = { date, note ->
                viewModel.markSyllabusCompleted(subject, date, note)
                showCompleteDialog = false
            }
        )
    }

    if (showReactivateDialog) {
        LifecycleDateDialog(
            title = "Reactivate Subject",
            description = "Regular scheduled classes will resume counting on and after this effective date.",
            confirmLabel = "Reactivate",
            onDismiss = { showReactivateDialog = false },
            onConfirm = { date, note ->
                viewModel.reactivateSubject(subject, date, note)
                showReactivateDialog = false
            }
        )
    }

    if (showEditDialog) {
        AddEditSubjectDialog(
            initialSubject = subject,
            onDismiss = { showEditDialog = false },
            onSave = { updated ->
                viewModel.saveSubject(updated)
                showEditDialog = false
            },
            onDelete = {
                showEditDialog = false
                showDeleteConfirm = true
            }
        )
    }

    if (showDeleteConfirm) {
        AlertDialog(
            onDismissRequest = { showDeleteConfirm = false },
            title = { Text("Delete Subject?") },
            text = {
                Text("Deleting '${subject.name}' removes all linked records, timetable slots, and exams.")
            },
            confirmButton = {
                Button(
                    onClick = {
                        viewModel.deleteSubject(subject)
                        showDeleteConfirm = false
                        onDeleted()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = AbsentRed)
                ) {
                    Text("Delete")
                }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteConfirm = false }) { Text("Cancel") }
            }
        )
    }
}

@Composable
private fun LifecycleDateDialog(
    title: String,
    description: String,
    confirmLabel: String,
    onDismiss: () -> Unit,
    onConfirm: (LocalDate, String) -> Unit
) {
    var selectedDate by remember { mutableStateOf(LocalDate.now()) }
    var note by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title, fontWeight = FontWeight.Bold) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(description, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                DatePickerField(
                    label = "Effective Date",
                    selectedDate = selectedDate,
                    onDateSelected = { selectedDate = it }
                )
                OutlinedTextField(
                    value = note,
                    onValueChange = { note = it },
                    label = { Text("Note (Optional)") },
                    maxLines = 2,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(onClick = { onConfirm(selectedDate, note.trim()) }) {
                Text(confirmLabel)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}

@Composable
private fun MiniStat(label: String, value: String, color: Color) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(value, style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold), color = color)
        Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}
