package com.example.ui.screens.more

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.outlined.BarChart
import androidx.compose.material.icons.outlined.BeachAccess
import androidx.compose.material.icons.outlined.Calculate
import androidx.compose.material.icons.outlined.CloudOff
import androidx.compose.material.icons.outlined.EventNote
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.ui.AttendanceViewModel

@Composable
fun MoreScreen(
    viewModel: AttendanceViewModel,
    onOpenStatistics: () -> Unit,
    onOpenPlanner: () -> Unit,
    onOpenExams: () -> Unit,
    onOpenHolidays: () -> Unit,
    onOpenAccount: () -> Unit,
    onOpenSettings: () -> Unit,
    modifier: Modifier = Modifier
) {
    val upcomingExams by viewModel.upcomingExams.collectAsStateWithLifecycle()
    val suggestedHolidays by viewModel.suggestedHolidays.collectAsStateWithLifecycle()

    LazyColumn(
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
        modifier = modifier.fillMaxSize()
    ) {
        item {
            Text(
                text = "Academic Planning",
                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                color = MaterialTheme.colorScheme.primary
            )
            Spacer(modifier = Modifier.height(8.dp))
            Card(
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column {
                    MoreMenuRow(
                        icon = Icons.Outlined.BarChart,
                        title = "Statistics",
                        subtitle = "Insights, subject comparisons, and monthly summary",
                        onClick = onOpenStatistics,
                        testTag = "more_statistics_item"
                    )
                    HorizontalDivider(modifier = Modifier.padding(horizontal = 16.dp))
                    MoreMenuRow(
                        icon = Icons.Outlined.Calculate,
                        title = "Attendance Planner",
                        subtitle = "Safe absences and what-if class simulator",
                        onClick = onOpenPlanner,
                        testTag = "more_planner_item"
                    )
                    HorizontalDivider(modifier = Modifier.padding(horizontal = 16.dp))
                    MoreMenuRow(
                        icon = Icons.Outlined.EventNote,
                        title = "Examinations",
                        subtitle = if (upcomingExams.isEmpty()) {
                            "Schedule internal, practical, midterm, and final exams"
                        } else {
                            "${upcomingExams.size} upcoming exam${if (upcomingExams.size != 1) "s" else ""}"
                        },
                        onClick = onOpenExams,
                        testTag = "more_exams_item"
                    )
                    HorizontalDivider(modifier = Modifier.padding(horizontal = 16.dp))
                    MoreMenuRow(
                        icon = Icons.Outlined.BeachAccess,
                        title = "Holidays & Vacations",
                        subtitle = if (suggestedHolidays.isEmpty()) {
                            "Long vacations, Sunday rules, and calendar import"
                        } else {
                            "${suggestedHolidays.size} holiday suggestion${if (suggestedHolidays.size != 1) "s" else ""} to review"
                        },
                        onClick = onOpenHolidays,
                        testTag = "more_holidays_item"
                    )
                }
            }
        }

        item {
            Text(
                text = "App & Data",
                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                color = MaterialTheme.colorScheme.primary
            )
            Spacer(modifier = Modifier.height(8.dp))
            Card(
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column {
                    MoreMenuRow(
                        icon = Icons.Outlined.CloudOff,
                        title = "Account & Backup",
                        subtitle = "Guest Mode active • Optional cloud backup status",
                        onClick = onOpenAccount,
                        testTag = "more_account_item"
                    )
                    HorizontalDivider(modifier = Modifier.padding(horizontal = 16.dp))
                    MoreMenuRow(
                        icon = Icons.Outlined.Settings,
                        title = "Settings",
                        subtitle = "Theme mode and default attendance goal",
                        onClick = onOpenSettings,
                        testTag = "more_settings_item"
                    )
                }
            }
        }
    }
}

@Composable
private fun MoreMenuRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    onClick: () -> Unit,
    testTag: String
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 14.dp)
            .testTag(testTag),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = icon,
            contentDescription = title,
            tint = MaterialTheme.colorScheme.primary,
            modifier = Modifier.size(24.dp)
        )
        Spacer(modifier = Modifier.width(14.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.SemiBold),
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        Icon(
            imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}
