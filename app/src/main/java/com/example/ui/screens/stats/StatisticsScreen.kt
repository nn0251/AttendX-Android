package com.example.ui.screens.stats

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.ui.AttendanceViewModel
import com.example.ui.theme.AbsentRed
import com.example.ui.theme.HolidayAmber
import com.example.ui.theme.PresentGreen
import java.time.format.DateTimeFormatter
import java.util.Locale

private val StatsMonthFormatter = DateTimeFormatter.ofPattern("MMMM yyyy")

@Composable
fun StatisticsScreen(
    viewModel: AttendanceViewModel,
    modifier: Modifier = Modifier
) {
    val overallStats by viewModel.overallStats.collectAsStateWithLifecycle()
    val subjectsWithStats by viewModel.subjectsWithStats.collectAsStateWithLifecycle()
    val monthSummary by viewModel.selectedMonthSummary.collectAsStateWithLifecycle()
    val vacations by viewModel.allVacations.collectAsStateWithLifecycle()
    val confirmedHolidays by viewModel.confirmedHolidays.collectAsStateWithLifecycle()
    val overrides by viewModel.allWorkingDayOverrides.collectAsStateWithLifecycle()

    val atRiskSubjects = subjectsWithStats.filter {
        !it.subject.isCompleted && it.totalEffectiveClasses > 0 && !it.isAboveTarget
    }

    LazyColumn(
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
        modifier = modifier.fillMaxSize()
    ) {
        // Overall Summary Metrics
        item {
            Card(
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text(
                        text = "Overall Summary",
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        StatTile("Overall", String.format(Locale.US, "%.1f%%", overallStats.overallPercentage))
                        StatTile("On Track", overallStats.subjectsOnTrack.toString())
                        StatTile("At Risk", overallStats.subjectsAtRisk.toString())
                        StatTile("Completed", overallStats.completedSubjectsCount.toString())
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                    Text(
                        text = "Calculated from raw totals (${overallStats.totalPresent} present / ${overallStats.totalEffectiveClasses} effective classes). Examinations are excluded.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }

        // Monthly Excluded Days Breakdown
        item {
            Card(
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text(
                        text = "${monthSummary.yearMonth.format(StatsMonthFormatter)} Breakdown",
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        StatTile("Class Days", monthSummary.expectedClassDays.toString())
                        StatTile("Sundays", monthSummary.sundayCount.toString())
                        StatTile("Vacation", monthSummary.vacationDays.toString())
                        StatTile("Holidays", monthSummary.confirmedHolidayDays.toString())
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = "Active rules: ${vacations.size} vacation(s), ${confirmedHolidays.size} confirmed holiday(s), ${overrides.size} working Sunday override(s).",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }

        // Subject Comparison Bar Chart
        item {
            Card(
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text(
                        text = "Subject Comparison",
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    if (subjectsWithStats.isEmpty()) {
                        Text(
                            text = "No subjects added yet.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    } else {
                        val trackColor = MaterialTheme.colorScheme.surfaceVariant
                        val targetLineColor = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.55f)
                        subjectsWithStats.forEach { item ->
                            val barColor = when {
                                item.totalEffectiveClasses == 0 -> HolidayAmber
                                item.isAboveTarget -> PresentGreen
                                else -> AbsentRed
                            }
                            Column(modifier = Modifier.padding(vertical = 6.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(
                                        text = item.subject.name,
                                        style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium)
                                    )
                                    Text(
                                        text = "${String.format(Locale.US, "%.1f%%", item.percentage)} (goal ${item.targetPercentage.toInt()}%)",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = barColor
                                    )
                                }
                                Spacer(modifier = Modifier.height(6.dp))
                                Canvas(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(10.dp)
                                ) {
                                    val radius = CornerRadius(size.height / 2f, size.height / 2f)
                                    drawRoundRect(
                                        color = trackColor,
                                        size = size,
                                        cornerRadius = radius
                                    )
                                    val pctWidth = ((item.percentage / 100.0).toFloat().coerceIn(0f, 1f)) * size.width
                                    if (pctWidth > 0f) {
                                        drawRoundRect(
                                            color = barColor,
                                            size = Size(pctWidth, size.height),
                                            cornerRadius = radius
                                        )
                                    }
                                    val targetX = ((item.targetPercentage / 100.0).toFloat().coerceIn(0f, 1f)) * size.width
                                    drawLine(
                                        color = targetLineColor,
                                        start = Offset(targetX, 0f),
                                        end = Offset(targetX, size.height),
                                        strokeWidth = 2.dp.toPx()
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // Needs Attention
        if (atRiskSubjects.isNotEmpty()) {
            item {
                Text(
                    text = "Needs Attention (${atRiskSubjects.size})",
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    color = AbsentRed
                )
            }
            items(atRiskSubjects, key = { "risk_${it.subject.id}" }) { item ->
                Card(
                    shape = RoundedCornerShape(12.dp),
                    colors = CardDefaults.cardColors(containerColor = AbsentRed.copy(alpha = 0.08f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text(item.subject.name, fontWeight = FontWeight.SemiBold)
                            Text(
                                text = if (item.isTargetImpossible) {
                                    "100% target cannot be reached after an absence"
                                } else {
                                    "Attend next ${item.classesNeeded} class${if (item.classesNeeded != 1) "es" else ""}"
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Text(
                            text = String.format(Locale.US, "%.1f%%", item.percentage),
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                            color = AbsentRed
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun StatTile(label: String, value: String) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(value, style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold))
        Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}
