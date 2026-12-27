package com.example.ui.screens.bunk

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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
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
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.domain.AttendanceEngine
import com.example.ui.AttendanceViewModel
import com.example.ui.theme.AbsentRed
import com.example.ui.theme.PresentGreen
import java.util.Locale

@Composable
fun BunkCalculatorScreen(
    viewModel: AttendanceViewModel,
    modifier: Modifier = Modifier
) {
    val overallStats by viewModel.overallStats.collectAsStateWithLifecycle()
    val subjectsWithStats by viewModel.subjectsWithStats.collectAsStateWithLifecycle()
    val selectedSubjectId by viewModel.simulatorSubjectId.collectAsStateWithLifecycle()
    val attendMore by viewModel.simulatorAttendMore.collectAsStateWithLifecycle()
    val bunkMore by viewModel.simulatorBunkMore.collectAsStateWithLifecycle()

    var dropdownExpanded by remember { mutableStateOf(false) }

    val currentSubjectItem = subjectsWithStats.firstOrNull { it.subject.id == selectedSubjectId }

    // Baseline values
    val (basePresent, baseTotal, targetPercent, titleLabel) = if (currentSubjectItem != null) {
        Tuple4(
            currentSubjectItem.presentCount,
            currentSubjectItem.totalEffectiveClasses,
            currentSubjectItem.targetPercentage,
            currentSubjectItem.subject.name
        )
    } else {
        Tuple4(
            overallStats.totalPresent,
            overallStats.totalEffectiveClasses,
            overallStats.globalTarget,
            "All Subjects (Overall)"
        )
    }

    val simResult = remember(basePresent, baseTotal, targetPercent, attendMore, bunkMore) {
        AttendanceEngine.simulateFuture(
            basePresent = basePresent,
            baseTotal = baseTotal,
            targetPercentage = targetPercent,
            attendMore = attendMore,
            bunkMore = bunkMore
        )
    }
    val currentPercent = simResult.basePercentage
    val simTotal = simResult.newTotal
    val simPercent = simResult.newPercentage
    val deltaPercent = simResult.deltaPercentage

    val sortedList = remember(subjectsWithStats) {
        subjectsWithStats.sortedByDescending { it.percentage }
    }

    LazyColumn(
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 32.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
        modifier = modifier.fillMaxSize()
    ) {
        item {
            Text(
                text = "Simulate future classes and check safe absences using your unified attendance goal.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        // Subject Selector for Simulator
        item {
            Box(modifier = Modifier.fillMaxWidth()) {
                OutlinedTextField(
                    value = titleLabel,
                    onValueChange = {},
                    readOnly = true,
                    label = { Text("Selected Course") },
                    trailingIcon = {
                        IconButton(onClick = { dropdownExpanded = true }) {
                            Icon(Icons.Default.ArrowDropDown, contentDescription = "Course")
                        }
                    },
                    modifier = Modifier.fillMaxWidth()
                )

                // Invisible overlay box to capture all touch clicks reliably
                Box(
                    modifier = Modifier
                        .matchParentSize()
                        .clickable { dropdownExpanded = true }
                        .testTag("simulator_course_dropdown")
                )

                DropdownMenu(
                    expanded = dropdownExpanded,
                    onDismissRequest = { dropdownExpanded = false },
                    modifier = Modifier.fillMaxWidth(0.9f)
                ) {
                    DropdownMenuItem(
                        text = { Text("All Subjects (Overall)") },
                        onClick = {
                            viewModel.setSimulatorSubject(null)
                            dropdownExpanded = false
                        }
                    )
                    subjectsWithStats.forEach { item ->
                        DropdownMenuItem(
                            text = { Text(item.subject.name) },
                            onClick = {
                                viewModel.setSimulatorSubject(item.subject.id)
                                dropdownExpanded = false
                            }
                        )
                    }
                }
            }
        }

        // Bunk Recommendation Hero Card
        item {
            Card(
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(18.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text(
                                text = "Current Status",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                text = String.format(Locale.US, "%.1f%%", currentPercent),
                                style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.Bold),
                                color = when {
                                    baseTotal == 0 -> MaterialTheme.colorScheme.onSurfaceVariant
                                    currentPercent >= targetPercent -> PresentGreen
                                    else -> AbsentRed
                                }
                            )
                        }

                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(8.dp))
                                .background(MaterialTheme.colorScheme.surfaceVariant)
                                .padding(horizontal = 10.dp, vertical = 6.dp)
                        ) {
                            Text(
                                text = "Goal: ${targetPercent.toInt()}%",
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(14.dp))

                    val (safeBunks, classesNeeded) = if (currentSubjectItem != null) {
                        currentSubjectItem.safeBunks to currentSubjectItem.classesNeeded
                    } else {
                        overallStats.overallSafeBunks to overallStats.overallClassesNeeded
                    }

                    if (baseTotal == 0) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .background(MaterialTheme.colorScheme.surfaceVariant)
                                .padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(Icons.Default.Info, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                            Spacer(modifier = Modifier.width(10.dp))
                            Column {
                                Text(
                                    text = "No Classes Recorded Yet",
                                    style = MaterialTheme.typography.titleMedium.copy(
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                )
                                Text(
                                    text = "Log classes or use the simulator below to forecast your attendance.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    } else if (currentPercent >= targetPercent) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .background(PresentGreen.copy(alpha = 0.15f))
                                .padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(Icons.Default.CheckCircle, contentDescription = null, tint = PresentGreen)
                            Spacer(modifier = Modifier.width(10.dp))
                            Column {
                                Text(
                                    text = if (safeBunks > 0) "Safe to Bunk $safeBunks Class${if (safeBunks > 1) "es" else ""}!" else "On the Edge!",
                                    style = MaterialTheme.typography.titleMedium.copy(
                                        fontWeight = FontWeight.Bold,
                                        color = PresentGreen
                                    )
                                )
                                Text(
                                    text = if (safeBunks > 0) {
                                        "You can skip up to $safeBunks class${if (safeBunks > 1) "es" else ""} and your attendance will stay above ${targetPercent.toInt()}%."
                                    } else {
                                        "Your attendance is exactly at the boundary. Don't miss any upcoming class!"
                                    },
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            }
                        }
                    } else {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .background(AbsentRed.copy(alpha = 0.15f))
                                .padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(Icons.Default.Warning, contentDescription = null, tint = AbsentRed)
                            Spacer(modifier = Modifier.width(10.dp))
                            Column {
                                Text(
                                    text = "Attend Next $classesNeeded Classes",
                                    style = MaterialTheme.typography.titleMedium.copy(
                                        fontWeight = FontWeight.Bold,
                                        color = AbsentRed
                                    )
                                )
                                Text(
                                    text = "You need to attend $classesNeeded consecutive classes to bring your attendance back to ${targetPercent.toInt()}%.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            }
                        }
                    }
                }
            }
        }

        // Interactive "What-If" Simulator Card
        item {
            Card(
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(18.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "What-If Simulator",
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                        )

                        if (attendMore > 0 || bunkMore > 0) {
                            IconButton(onClick = { viewModel.resetSimulator() }) {
                                Icon(Icons.Default.Refresh, contentDescription = "Reset", tint = MaterialTheme.colorScheme.primary)
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(14.dp))

                    // Attend More Stepper
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text(
                                text = "Attend upcoming classes",
                                style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium)
                            )
                            Text(
                                text = "+$attendMore classes attended",
                                style = MaterialTheme.typography.bodySmall,
                                color = PresentGreen
                            )
                        }

                        Row(verticalAlignment = Alignment.CenterVertically) {
                            FilledIconButton(
                                onClick = { viewModel.adjustSimulatorAttend(-1) },
                                enabled = attendMore > 0,
                                colors = IconButtonDefaults.filledIconButtonColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
                            ) {
                                Icon(Icons.Default.Remove, contentDescription = "Decrease attend count", modifier = Modifier.size(18.dp))
                            }
                            Text(
                                text = attendMore.toString(),
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                modifier = Modifier.padding(horizontal = 10.dp)
                            )
                            FilledIconButton(
                                onClick = { viewModel.adjustSimulatorAttend(1) },
                                colors = IconButtonDefaults.filledIconButtonColors(containerColor = PresentGreen.copy(alpha = 0.2f))
                            ) {
                                Icon(Icons.Default.Add, contentDescription = "Increase attend count", tint = PresentGreen, modifier = Modifier.size(18.dp))
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(14.dp))

                    // Bunk More Stepper
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text(
                                text = "Miss upcoming classes",
                                style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium)
                            )
                            Text(
                                text = "+$bunkMore classes missed",
                                style = MaterialTheme.typography.bodySmall,
                                color = AbsentRed
                            )
                        }

                        Row(verticalAlignment = Alignment.CenterVertically) {
                            FilledIconButton(
                                onClick = { viewModel.adjustSimulatorBunk(-1) },
                                enabled = bunkMore > 0,
                                colors = IconButtonDefaults.filledIconButtonColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
                            ) {
                                Icon(Icons.Default.Remove, contentDescription = "Decrease miss count", modifier = Modifier.size(18.dp))
                            }
                            Text(
                                text = bunkMore.toString(),
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                modifier = Modifier.padding(horizontal = 10.dp)
                            )
                            FilledIconButton(
                                onClick = { viewModel.adjustSimulatorBunk(1) },
                                colors = IconButtonDefaults.filledIconButtonColors(containerColor = AbsentRed.copy(alpha = 0.2f))
                            ) {
                                Icon(Icons.Default.Add, contentDescription = "Increase miss count", tint = AbsentRed, modifier = Modifier.size(18.dp))
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(16.dp))

                    // Simulated Result Box
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(MaterialTheme.colorScheme.surfaceVariant)
                            .padding(14.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column {
                                Text(
                                    text = "Simulated Attendance",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Text(
                                    text = String.format(Locale.US, "%.1f%%", simPercent),
                                    style = MaterialTheme.typography.headlineMedium.copy(
                                        fontWeight = FontWeight.Bold,
                                        color = when {
                                            simTotal == 0 -> MaterialTheme.colorScheme.onSurfaceVariant
                                            simPercent >= targetPercent -> PresentGreen
                                            else -> AbsentRed
                                        }
                                    )
                                )
                            }

                            Column(horizontalAlignment = Alignment.End) {
                                val deltaStr = if (deltaPercent >= 0) "+${String.format(Locale.US, "%.1f", deltaPercent)}%" else "${String.format(Locale.US, "%.1f", deltaPercent)}%"
                                Text(
                                    text = deltaStr,
                                    style = MaterialTheme.typography.titleMedium.copy(
                                        fontWeight = FontWeight.Bold,
                                        color = when {
                                            simTotal == 0 -> MaterialTheme.colorScheme.onSurfaceVariant
                                            deltaPercent >= 0 -> PresentGreen
                                            else -> AbsentRed
                                        }
                                    )
                                )
                                Text(
                                    text = when {
                                        simTotal == 0 -> "Baseline"
                                        simPercent >= targetPercent -> "Above Target"
                                        else -> "Below Target"
                                    },
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            }
        }

        // Attendance Insights & Breakdown Section
        item {
            Text(
                text = "Course Attendance Rankings",
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                color = MaterialTheme.colorScheme.onBackground
            )
        }

        items(sortedList, key = { "rank_${it.subject.id}" }) { item ->
            val color = try {
                Color(android.graphics.Color.parseColor(item.subject.colorHex))
            } catch (_: Exception) {
                PresentGreen
            }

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
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.weight(1f)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(10.dp)
                                .clip(CircleShape)
                                .background(color)
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Column {
                            Text(
                                text = item.subject.name,
                                style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = "${item.presentCount}/${item.totalEffectiveClasses} attended (${item.absentCount} missed)",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    Column(horizontalAlignment = Alignment.End) {
                        Text(
                            text = String.format(Locale.US, "%.1f%%", item.percentage),
                            style = MaterialTheme.typography.titleMedium.copy(
                                fontWeight = FontWeight.Bold,
                                color = if (item.isAboveTarget) PresentGreen else AbsentRed
                            )
                        )
                        Text(
                            text = if (item.isAboveTarget) "Bunk: ${item.safeBunks}" else "Need: +${item.classesNeeded}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }
    }
}

private data class Tuple4<A, B, C, D>(
    val first: A,
    val second: B,
    val third: C,
    val fourth: D
)
