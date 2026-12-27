package com.example.ui.screens.timetable

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.local.entity.SubjectEntity
import com.example.data.local.entity.TimetableSlotEntity
import com.example.ui.theme.AbsentRed

@Composable
fun AddTimetableSlotDialog(
    subjects: List<SubjectEntity>,
    initialSlot: TimetableSlotEntity? = null,
    defaultDay: Int = 1,
    onDismiss: () -> Unit,
    onSave: (TimetableSlotEntity) -> Unit,
    onDelete: ((TimetableSlotEntity) -> Unit)? = null
) {
    if (subjects.isEmpty()) {
        AlertDialog(
            onDismissRequest = onDismiss,
            title = { Text("No Subjects Found") },
            text = { Text("Please add at least one subject before scheduling classes in the timetable.") },
            confirmButton = {
                Button(onClick = onDismiss) { Text("OK") }
            }
        )
        return
    }

    var selectedSubjectId by remember {
        mutableLongStateOf(initialSlot?.subjectId ?: subjects.first().id)
    }
    var dayOfWeek by remember {
        mutableIntStateOf(initialSlot?.dayOfWeek ?: defaultDay)
    }
    var startTime by remember {
        mutableStateOf(initialSlot?.startTime ?: "09:00")
    }
    var endTime by remember {
        mutableStateOf(initialSlot?.endTime ?: "10:00")
    }
    var room by remember {
        mutableStateOf(initialSlot?.room ?: "")
    }

    var subjectDropdownExpanded by remember { mutableStateOf(false) }
    var dayDropdownExpanded by remember { mutableStateOf(false) }

    val daysMap = listOf(
        1 to "Monday",
        2 to "Tuesday",
        3 to "Wednesday",
        4 to "Thursday",
        5 to "Friday",
        6 to "Saturday",
        7 to "Sunday"
    )

    val currentSubject = subjects.firstOrNull { it.id == selectedSubjectId } ?: subjects.first()

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = if (initialSlot == null) "Add Class to Timetable" else "Edit Timetable Slot",
                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold)
            )
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
            ) {
                // Subject Dropdown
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

                Spacer(modifier = Modifier.height(12.dp))

                // Day of Week Dropdown
                Text("Day of Week", style = MaterialTheme.typography.labelMedium)
                Spacer(modifier = Modifier.height(4.dp))
                Box(modifier = Modifier.fillMaxWidth()) {
                    val currentDayLabel = daysMap.firstOrNull { it.first == dayOfWeek }?.second ?: "Monday"
                    OutlinedTextField(
                        value = currentDayLabel,
                        onValueChange = {},
                        readOnly = true,
                        trailingIcon = {
                            IconButton(onClick = { dayDropdownExpanded = true }) {
                                Icon(Icons.Default.ArrowDropDown, contentDescription = "Select Day")
                            }
                        },
                        modifier = Modifier.fillMaxWidth()
                    )
                    // Touch overlay
                    Box(
                        modifier = Modifier
                            .matchParentSize()
                            .clickable { dayDropdownExpanded = true }
                    )
                    DropdownMenu(
                        expanded = dayDropdownExpanded,
                        onDismissRequest = { dayDropdownExpanded = false },
                        modifier = Modifier.fillMaxWidth(0.85f)
                    ) {
                        daysMap.forEach { (day, label) ->
                            DropdownMenuItem(
                                text = { Text(label) },
                                onClick = {
                                    dayOfWeek = day
                                    dayDropdownExpanded = false
                                }
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))

                // Time Pickers / Inputs
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedTextField(
                        value = startTime,
                        onValueChange = { startTime = it },
                        label = { Text("Start Time") },
                        placeholder = { Text("09:00") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )

                    OutlinedTextField(
                        value = endTime,
                        onValueChange = { endTime = it },
                        label = { Text("End Time") },
                        placeholder = { Text("10:00") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                }

                Spacer(modifier = Modifier.height(12.dp))

                OutlinedTextField(
                    value = room,
                    onValueChange = { room = it },
                    label = { Text("Room / Hall (Optional)") },
                    placeholder = { Text("e.g. Lab 201") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val slot = initialSlot?.copy(
                        subjectId = selectedSubjectId,
                        dayOfWeek = dayOfWeek,
                        startTime = startTime.trim().ifEmpty { "09:00" },
                        endTime = endTime.trim().ifEmpty { "10:00" },
                        room = room.trim()
                    ) ?: TimetableSlotEntity(
                        subjectId = selectedSubjectId,
                        dayOfWeek = dayOfWeek,
                        startTime = startTime.trim().ifEmpty { "09:00" },
                        endTime = endTime.trim().ifEmpty { "10:00" },
                        room = room.trim()
                    )
                    onSave(slot)
                },
                modifier = Modifier.testTag("save_timetable_slot_btn")
            ) {
                Text("Save")
            }
        },
        dismissButton = {
            Row {
                if (initialSlot != null && onDelete != null) {
                    TextButton(
                        onClick = { onDelete(initialSlot) },
                        colors = ButtonDefaults.textButtonColors(contentColor = AbsentRed)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Delete,
                            contentDescription = "Delete",
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Delete")
                    }
                }
                TextButton(onClick = onDismiss) {
                    Text("Cancel")
                }
            }
        }
    )
}
