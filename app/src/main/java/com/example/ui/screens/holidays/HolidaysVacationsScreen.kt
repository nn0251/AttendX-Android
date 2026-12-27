package com.example.ui.screens.holidays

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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.local.entity.HolidayEntity
import com.example.data.local.entity.VacationEntity
import com.example.domain.AttendanceEngine
import com.example.model.IndianStates
import com.example.ui.AttendanceViewModel
import com.example.ui.components.DatePickerField
import com.example.ui.theme.AbsentRed
import com.example.ui.theme.PresentGreen
import java.time.LocalDate

private enum class HolidaysSection(val label: String) {
    VACATIONS("Vacations"),
    HOLIDAYS("Holidays"),
    CALENDAR_SYNC("Calendar")
}

@Composable
fun HolidaysVacationsScreen(
    viewModel: AttendanceViewModel,
    modifier: Modifier = Modifier
) {
    val vacations by viewModel.allVacations.collectAsStateWithLifecycle()
    val confirmedHolidays by viewModel.confirmedHolidays.collectAsStateWithLifecycle()
    val suggestedHolidays by viewModel.suggestedHolidays.collectAsStateWithLifecycle()
    val selectedState by viewModel.selectedState.collectAsStateWithLifecycle()
    val deviceCalendars by viewModel.deviceCalendars.collectAsStateWithLifecycle()
    val selectedCalendarName by viewModel.selectedCalendarName.collectAsStateWithLifecycle()
    val calendarPermissionGranted by viewModel.calendarPermissionGranted.collectAsStateWithLifecycle()
    val calendarError by viewModel.calendarError.collectAsStateWithLifecycle()

    var activeSection by remember { mutableStateOf(HolidaysSection.VACATIONS) }
    var showVacationDialog by remember { mutableStateOf(false) }
    var editingVacation by remember { mutableStateOf<VacationEntity?>(null) }
    var deletingVacation by remember { mutableStateOf<VacationEntity?>(null) }
    var showManualHolidayDialog by remember { mutableStateOf(false) }
    var stateExpanded by remember { mutableStateOf(false) }

    val calendarReadLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { _ ->
        viewModel.refreshDeviceCalendars()
    }

    LazyColumn(
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        modifier = modifier.fillMaxSize()
    ) {
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                HolidaysSection.entries.forEach { sec ->
                    FilterChip(
                        selected = activeSection == sec,
                        onClick = { activeSection = sec },
                        label = { Text(sec.label) },
                        modifier = Modifier.testTag("holidays_tab_${sec.name.lowercase()}")
                    )
                }
            }
        }

        when (activeSection) {
            HolidaysSection.VACATIONS -> {
                item {
                    Button(
                        onClick = { showVacationDialog = true },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("add_vacation_btn")
                    ) {
                        Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Add Vacation Range")
                    }
                }
                if (vacations.isEmpty()) {
                    item {
                        EmptyHintCard("No vacations added yet. Add ranges like Summer Vacation, Diwali Break, or Winter Vacation to exclude them from expected classes.")
                    }
                } else {
                    items(vacations, key = { it.id }) { vac ->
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
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(vac.name, fontWeight = FontWeight.Bold)
                                    Text(
                                        text = "${vac.startDate} to ${vac.endDate}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.secondary
                                    )
                                    if (vac.notes.isNotBlank()) {
                                        Text(
                                            text = vac.notes,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                                Row {
                                    IconButton(onClick = { editingVacation = vac }) {
                                        Icon(Icons.Outlined.Edit, contentDescription = "Edit vacation")
                                    }
                                    IconButton(onClick = { deletingVacation = vac }) {
                                        Icon(Icons.Outlined.Delete, contentDescription = "Delete vacation", tint = AbsentRed)
                                    }
                                }
                            }
                        }
                    }
                }
            }

            HolidaysSection.HOLIDAYS -> {
                item {
                    Button(
                        onClick = { showManualHolidayDialog = true },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("add_manual_holiday_btn")
                    ) {
                        Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Add Confirmed Holiday")
                    }
                }

                if (suggestedHolidays.isNotEmpty()) {
                    item {
                        Text(
                            text = "Pending Suggestions (${suggestedHolidays.size})",
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                    items(suggestedHolidays, key = { "sug_${it.id}" }) { holiday ->
                        SuggestedHolidayCard(
                            holiday = holiday,
                            onConfirm = { viewModel.confirmHoliday(holiday) },
                            onReject = { viewModel.rejectHoliday(holiday) }
                        )
                    }
                }

                item {
                    Text(
                        text = "Confirmed Holidays (${confirmedHolidays.size})",
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold)
                    )
                }

                if (confirmedHolidays.isEmpty()) {
                    item {
                        EmptyHintCard("No confirmed holidays yet. Only confirmed holidays affect expected attendance calculations. Sundays are already holidays by default.")
                    }
                } else {
                    items(confirmedHolidays, key = { "hol_${it.id}" }) { holiday ->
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
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(holiday.name, fontWeight = FontWeight.SemiBold)
                                    Text(
                                        text = "${holiday.date} • ${holiday.source.lowercase().replace("_", " ").replaceFirstChar { it.uppercase() }}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                IconButton(onClick = { viewModel.deleteHoliday(holiday) }) {
                                    Icon(Icons.Outlined.Delete, contentDescription = "Remove holiday", tint = AbsentRed)
                                }
                            }
                        }
                    }
                }
            }

            HolidaysSection.CALENDAR_SYNC -> {
                item {
                    Card(
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Text(
                                text = "Google Calendar Provider",
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                            )
                            Text(
                                text = "Connect synced device calendars (including subscribed Indian public/festival holiday calendars). Imported events are only suggested — personal birthdays, meetings, and reminders never reduce expected attendance.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )

                            // State selector for regional holiday tagging
                            Box(modifier = Modifier.fillMaxWidth()) {
                                OutlinedTextField(
                                    value = selectedState,
                                    onValueChange = {},
                                    readOnly = true,
                                    label = { Text("Indian State / Region") },
                                    trailingIcon = {
                                        IconButton(onClick = { stateExpanded = true }) {
                                            Icon(Icons.Default.ArrowDropDown, contentDescription = "Select region")
                                        }
                                    },
                                    modifier = Modifier.fillMaxWidth()
                                )
                                Box(modifier = Modifier.matchParentSize().clickable { stateExpanded = true })
                                DropdownMenu(
                                    expanded = stateExpanded,
                                    onDismissRequest = { stateExpanded = false }
                                ) {
                                    IndianStates.ALL.forEach { state ->
                                        DropdownMenuItem(
                                            text = { Text(state) },
                                            onClick = {
                                                viewModel.setSelectedState(state)
                                                stateExpanded = false
                                            }
                                        )
                                    }
                                }
                            }

                            Button(
                                onClick = {
                                    calendarReadLauncher.launch(Manifest.permission.READ_CALENDAR)
                                },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("connect_calendar_btn")
                            ) {
                                Icon(Icons.Outlined.CalendarMonth, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(if (calendarPermissionGranted) "Refresh Device Calendars" else "Connect Google Calendar")
                            }

                            if (selectedCalendarName.isNotBlank()) {
                                Text(
                                    text = "Last selected: $selectedCalendarName",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = PresentGreen
                                )
                            }

                            calendarError?.let { err ->
                                Text(
                                    text = err,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = AbsentRed
                                )
                            }
                        }
                    }
                }

                items(deviceCalendars, key = { "cal_${it.id}" }) { cal ->
                    Card(
                        shape = RoundedCornerShape(12.dp),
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
                            Column(modifier = Modifier.weight(1f)) {
                                Text(cal.displayName, fontWeight = FontWeight.SemiBold)
                                Text(
                                    text = buildString {
                                        if (cal.accountName.isNotBlank()) append(cal.accountName)
                                        if (cal.isHolidayCalendar) {
                                            if (isNotEmpty()) append(" • ")
                                            append("Holiday calendar")
                                        }
                                    },
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            OutlinedButton(onClick = { viewModel.syncCalendarEvents(cal) }) {
                                Text("Scan")
                            }
                        }
                    }
                }
            }
        }
    }

    if (showVacationDialog) {
        VacationDialog(
            onDismiss = { showVacationDialog = false },
            onSave = { vac ->
                viewModel.saveVacation(vac)
                showVacationDialog = false
            }
        )
    }

    editingVacation?.let { vac ->
        VacationDialog(
            initial = vac,
            onDismiss = { editingVacation = null },
            onSave = { updated ->
                viewModel.saveVacation(updated)
                editingVacation = null
            }
        )
    }

    deletingVacation?.let { vac ->
        AlertDialog(
            onDismissRequest = { deletingVacation = null },
            title = { Text("Delete Vacation?") },
            text = { Text("Remove '${vac.name}' (${vac.startDate} to ${vac.endDate})? Historical attendance records will remain intact.") },
            confirmButton = {
                Button(
                    onClick = {
                        viewModel.deleteVacation(vac)
                        deletingVacation = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = AbsentRed)
                ) {
                    Text("Delete")
                }
            },
            dismissButton = {
                TextButton(onClick = { deletingVacation = null }) { Text("Cancel") }
            }
        )
    }

    if (showManualHolidayDialog) {
        ManualHolidayDialog(
            onDismiss = { showManualHolidayDialog = false },
            onSave = { date, name, notes ->
                viewModel.saveManualHoliday(date, name, notes)
                showManualHolidayDialog = false
            }
        )
    }
}

@Composable
private fun SuggestedHolidayCard(
    holiday: HolidayEntity,
    onConfirm: () -> Unit,
    onReject: () -> Unit
) {
    Card(
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.25f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Text(holiday.name, fontWeight = FontWeight.SemiBold)
            Text(
                text = "${holiday.date} • Suggested from calendar",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(modifier = Modifier.height(8.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(onClick = onConfirm, modifier = Modifier.weight(1f)) {
                    Icon(Icons.Outlined.Check, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Confirm Holiday")
                }
                OutlinedButton(onClick = onReject, modifier = Modifier.weight(1f)) {
                    Icon(Icons.Outlined.Close, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Ignore")
                }
            }
        }
    }
}

@Composable
private fun VacationDialog(
    initial: VacationEntity? = null,
    onDismiss: () -> Unit,
    onSave: (VacationEntity) -> Unit
) {
    var name by remember { mutableStateOf(initial?.name.orEmpty()) }
    var startDate by remember {
        mutableStateOf(initial?.let { AttendanceEngine.parseDateOrNull(it.startDate) } ?: LocalDate.now())
    }
    var endDate by remember {
        mutableStateOf(initial?.let { AttendanceEngine.parseDateOrNull(it.endDate) } ?: LocalDate.now().plusDays(7))
    }
    var notes by remember { mutableStateOf(initial?.notes.orEmpty()) }

    val validation = AttendanceEngine.validateDateRange(startDate, endDate)

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (initial == null) "Add Vacation" else "Edit Vacation", fontWeight = FontWeight.Bold) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Vacation Name") },
                    placeholder = { Text("e.g. Diwali Vacation") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                DatePickerField(
                    label = "Start Date",
                    selectedDate = startDate,
                    onDateSelected = { startDate = it }
                )
                DatePickerField(
                    label = "End Date",
                    selectedDate = endDate,
                    onDateSelected = { endDate = it }
                )
                if (!validation.isValid) {
                    Text(
                        text = validation.errorMessage ?: "Invalid range",
                        style = MaterialTheme.typography.bodySmall,
                        color = AbsentRed
                    )
                }
                OutlinedTextField(
                    value = notes,
                    onValueChange = { notes = it },
                    label = { Text("Notes (Optional)") },
                    maxLines = 2,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    onSave(
                        VacationEntity(
                            id = initial?.id ?: 0L,
                            name = name.trim(),
                            startDate = startDate.toString(),
                            endDate = endDate.toString(),
                            notes = notes.trim()
                        )
                    )
                },
                enabled = name.isNotBlank() && validation.isValid,
                modifier = Modifier.testTag("save_vacation_btn")
            ) {
                Text("Save")
            }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}

@Composable
private fun ManualHolidayDialog(
    onDismiss: () -> Unit,
    onSave: (LocalDate, String, String) -> Unit
) {
    var name by remember { mutableStateOf("") }
    var date by remember { mutableStateOf(LocalDate.now()) }
    var notes by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Add Holiday", fontWeight = FontWeight.Bold) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Holiday Name") },
                    placeholder = { Text("e.g. Independence Day") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                DatePickerField(
                    label = "Date",
                    selectedDate = date,
                    onDateSelected = { date = it }
                )
                OutlinedTextField(
                    value = notes,
                    onValueChange = { notes = it },
                    label = { Text("Notes (Optional)") },
                    maxLines = 2,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                onClick = { onSave(date, name.trim(), notes.trim()) },
                enabled = name.isNotBlank()
            ) {
                Text("Save")
            }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}

@Composable
private fun EmptyHintCard(text: String) {
    Card(
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(16.dp)
        )
    }
}
