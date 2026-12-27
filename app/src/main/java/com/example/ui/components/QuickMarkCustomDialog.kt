package com.example.ui.components

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.local.entity.SubjectEntity
import com.example.model.AttendanceStatus
import com.example.ui.theme.AbsentRed
import com.example.ui.theme.HolidayAmber
import com.example.ui.theme.PresentGreen
import java.time.LocalDate

@Composable
fun QuickMarkCustomDialog(
    subjects: List<SubjectEntity>,
    initialSubjectId: Long? = null,
    initialDate: LocalDate = LocalDate.now(),
    onDismiss: () -> Unit,
    onSave: (subjectId: Long, date: LocalDate, status: AttendanceStatus, note: String) -> Unit
) {
    if (subjects.isEmpty()) {
        AlertDialog(
            onDismissRequest = onDismiss,
            title = { Text("No Subjects") },
            text = { Text("Please create a subject first.") },
            confirmButton = { Button(onClick = onDismiss) { Text("OK") } }
        )
        return
    }

    var selectedSubjectId by remember {
        mutableLongStateOf(initialSubjectId ?: subjects.first().id)
    }
    var selectedStatus by remember {
        mutableStateOf(AttendanceStatus.PRESENT)
    }
    var note by remember { mutableStateOf("") }
    var subjectDropdownExpanded by remember { mutableStateOf(false) }

    val currentSubject = subjects.firstOrNull { it.id == selectedSubjectId } ?: subjects.first()

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = "Log Attendance Record",
                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold)
            )
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
            ) {
                Text(
                    text = "Date: ${initialDate.dayOfWeek.name.take(3)}, $initialDate",
                    style = MaterialTheme.typography.bodyMedium.copy(
                        color = MaterialTheme.colorScheme.primary,
                        fontWeight = FontWeight.SemiBold
                    )
                )

                Spacer(modifier = Modifier.height(12.dp))

                // Subject Selector
                Text("Subject", style = MaterialTheme.typography.labelMedium)
                Spacer(modifier = Modifier.height(4.dp))
                Box(modifier = Modifier.fillMaxWidth()) {
                    OutlinedTextField(
                        value = currentSubject.name,
                        onValueChange = {},
                        readOnly = true,
                        trailingIcon = {
                            IconButton(onClick = { subjectDropdownExpanded = true }) {
                                Icon(Icons.Default.ArrowDropDown, contentDescription = "Select Subject")
                            }
                        },
                        modifier = Modifier.fillMaxWidth()
                    )
                    // Touch overlay
                    Box(
                        modifier = Modifier
                            .matchParentSize()
                            .clickable { subjectDropdownExpanded = true }
                            .testTag("quick_log_subject_dropdown")
                    )
                    DropdownMenu(
                        expanded = subjectDropdownExpanded,
                        onDismissRequest = { subjectDropdownExpanded = false },
                        modifier = Modifier.fillMaxWidth(0.85f)
                    ) {
                        subjects.forEach { sub ->
                            DropdownMenuItem(
                                text = { Text(sub.name) },
                                onClick = {
                                    selectedSubjectId = sub.id
                                    subjectDropdownExpanded = false
                                }
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))

                // Status Chips
                Text("Status", style = MaterialTheme.typography.labelMedium)
                Spacer(modifier = Modifier.height(6.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    FilterChip(
                        selected = selectedStatus == AttendanceStatus.PRESENT,
                        onClick = { selectedStatus = AttendanceStatus.PRESENT },
                        label = { Text("Present") },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = PresentGreen.copy(alpha = 0.2f),
                            selectedLabelColor = PresentGreen
                        ),
                        modifier = Modifier.weight(1f)
                    )

                    FilterChip(
                        selected = selectedStatus == AttendanceStatus.ABSENT,
                        onClick = { selectedStatus = AttendanceStatus.ABSENT },
                        label = { Text("Absent") },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = AbsentRed.copy(alpha = 0.2f),
                            selectedLabelColor = AbsentRed
                        ),
                        modifier = Modifier.weight(1f)
                    )

                    FilterChip(
                        selected = selectedStatus == AttendanceStatus.HOLIDAY,
                        onClick = { selectedStatus = AttendanceStatus.HOLIDAY },
                        label = { Text("Holiday") },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = HolidayAmber.copy(alpha = 0.2f),
                            selectedLabelColor = HolidayAmber
                        ),
                        modifier = Modifier.weight(1f)
                    )
                }

                Spacer(modifier = Modifier.height(12.dp))

                OutlinedTextField(
                    value = note,
                    onValueChange = { note = it },
                    label = { Text("Reason / Note (Optional)") },
                    placeholder = { Text("e.g. Lab cancelled or Sick leave") },
                    maxLines = 2,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    onSave(selectedSubjectId, initialDate, selectedStatus, note.trim())
                },
                modifier = Modifier.testTag("confirm_log_attendance_btn")
            ) {
                Text("Save")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel")
            }
        }
    )
}
