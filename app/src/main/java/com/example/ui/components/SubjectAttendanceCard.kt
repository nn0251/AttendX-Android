package com.example.ui.components

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.background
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.SubjectWithStats
import com.example.ui.theme.AbsentRed
import com.example.ui.theme.PresentGreen
import java.util.Locale

@Composable
fun SubjectAttendanceCard(
    item: SubjectWithStats,
    onQuickPresent: () -> Unit,
    onQuickAbsent: () -> Unit,
    onClick: () -> Unit,
    onMoreOptions: () -> Unit,
    modifier: Modifier = Modifier
) {
    val subject = item.subject
    val subjectColor = try {
        Color(android.graphics.Color.parseColor(subject.colorHex))
    } catch (_: Exception) {
        PresentGreen
    }

    val percentage = item.percentage
    val isAboveTarget = item.isAboveTarget
    val animatedProgress by animateFloatAsState(
        targetValue = (percentage / 100.0).toFloat().coerceIn(0f, 1f),
        label = "subProgress"
    )

    Card(
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surface
        ),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
        modifier = modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .testTag("subject_card_${subject.id}")
    ) {
        Column(
            modifier = Modifier.padding(16.dp)
        ) {
            // Header Row: Subject Color Dot, Name, Code, and Options Menu
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.weight(1f)
                ) {
                    Box(
                        modifier = Modifier
                            .size(12.dp)
                            .clip(CircleShape)
                            .background(subjectColor)
                    )
                    Spacer(modifier = Modifier.width(10.dp))
                    Column {
                        Text(
                            text = subject.name,
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        if (subject.code.isNotBlank() || subject.room.isNotBlank()) {
                            Text(
                                text = buildString {
                                    if (subject.code.isNotBlank()) append(subject.code)
                                    if (subject.code.isNotBlank() && subject.room.isNotBlank()) append(" • ")
                                    if (subject.room.isNotBlank()) append(subject.room)
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }

                // Percentage Badge
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .background(
                            when {
                                item.totalEffectiveClasses == 0 -> MaterialTheme.colorScheme.surfaceVariant
                                isAboveTarget -> PresentGreen.copy(alpha = 0.15f)
                                else -> AbsentRed.copy(alpha = 0.15f)
                            }
                        )
                        .padding(horizontal = 8.dp, vertical = 4.dp)
                ) {
                    Text(
                        text = String.format(Locale.US, "%.1f%%", percentage),
                        style = MaterialTheme.typography.labelLarge.copy(
                            fontWeight = FontWeight.Bold,
                            color = when {
                                item.totalEffectiveClasses == 0 -> MaterialTheme.colorScheme.onSurfaceVariant
                                isAboveTarget -> PresentGreen
                                else -> AbsentRed
                            }
                        )
                    )
                }

                IconButton(
                    onClick = onMoreOptions
                ) {
                    Icon(
                        imageVector = Icons.Default.MoreVert,
                        contentDescription = "Subject options",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            // Progress Bar
            LinearProgressIndicator(
                progress = { animatedProgress },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(6.dp)
                    .clip(RoundedCornerShape(3.dp)),
                color = if (isAboveTarget) PresentGreen else AbsentRed,
                trackColor = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f)
            )

            Spacer(modifier = Modifier.height(10.dp))

            // Stats Breakdown Row
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "${item.presentCount}/${item.totalEffectiveClasses} Classes (${item.absentCount} missed)",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    text = "Goal: ${item.targetPercentage.toInt()}%",
                    style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Medium),
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            Spacer(modifier = Modifier.height(8.dp))

            // Bunk / Attendance Advice Banner
            val bannerBg = when {
                subject.isCompleted -> MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.45f)
                item.totalEffectiveClasses == 0 -> MaterialTheme.colorScheme.surfaceVariant
                isAboveTarget -> MaterialTheme.colorScheme.surfaceVariant
                else -> AbsentRed.copy(alpha = 0.1f)
            }
            val bannerFg = when {
                subject.isCompleted -> MaterialTheme.colorScheme.onSecondaryContainer
                item.totalEffectiveClasses == 0 -> MaterialTheme.colorScheme.onSurfaceVariant
                isAboveTarget -> MaterialTheme.colorScheme.onSurfaceVariant
                else -> AbsentRed
            }

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(8.dp))
                    .background(bannerBg)
                    .padding(horizontal = 10.dp, vertical = 6.dp)
            ) {
                Text(
                    text = when {
                        subject.isCompleted -> {
                            val dateSuffix = subject.syllabusCompletedDate?.let { " on $it" }.orEmpty()
                            "Syllabus Completed$dateSuffix"
                        }
                        item.totalEffectiveClasses == 0 -> "No classes recorded yet for this subject"
                        item.isTargetImpossible -> "100% target cannot be reached after an absence"
                        isAboveTarget -> {
                            if (item.safeBunks > 0) {
                                "Safe to miss ${item.safeBunks} more class${if (item.safeBunks > 1) "es" else ""}"
                            } else {
                                "On target edge — attend the next class"
                            }
                        }
                        else -> "Attend next ${item.classesNeeded} class${if (item.classesNeeded > 1) "es" else ""} to reach ${item.targetPercentage.toInt()}%"
                    },
                    style = MaterialTheme.typography.labelMedium.copy(
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold
                    ),
                    color = bannerFg
                )
            }

            if (!subject.isCompleted) {
                Spacer(modifier = Modifier.height(12.dp))

                // Quick Mark Buttons
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    FilledTonalButton(
                        onClick = onQuickPresent,
                        shape = RoundedCornerShape(8.dp),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("present_btn_${subject.id}")
                    ) {
                        Icon(
                            imageVector = Icons.Default.Add,
                            contentDescription = "Present",
                            modifier = Modifier.size(16.dp),
                            tint = PresentGreen
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = "Present",
                            color = PresentGreen,
                            fontWeight = FontWeight.SemiBold
                        )
                    }

                    OutlinedButton(
                        onClick = onQuickAbsent,
                        shape = RoundedCornerShape(8.dp),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("absent_btn_${subject.id}")
                    ) {
                        Icon(
                            imageVector = Icons.Default.Close,
                            contentDescription = "Absent",
                            modifier = Modifier.size(16.dp),
                            tint = AbsentRed
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = "Absent",
                            color = AbsentRed,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
            }
        }
    }
}
