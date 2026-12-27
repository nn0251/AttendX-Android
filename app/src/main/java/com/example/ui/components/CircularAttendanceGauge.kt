package com.example.ui.components

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.AbsentRed
import com.example.ui.theme.PresentGreen
import java.util.Locale
import kotlin.math.cos
import kotlin.math.sin

@Composable
fun CircularAttendanceGauge(
    percentage: Double,
    targetPercentage: Double,
    totalClasses: Int = 0,
    modifier: Modifier = Modifier,
    size: Dp = 180.dp,
    strokeWidth: Dp = 14.dp,
    subtitle: String = "Overall"
) {
    val clampedPercentage = percentage.coerceIn(0.0, 100.0)

    val animatedPercentage by animateFloatAsState(
        targetValue = clampedPercentage.toFloat(),
        animationSpec = tween(durationMillis = 900, easing = FastOutSlowInEasing),
        label = "gaugeProgress"
    )

    val hasClasses = totalClasses > 0
    val isAboveTarget = hasClasses && clampedPercentage >= targetPercentage
    val progressColor = if (isAboveTarget) PresentGreen else AbsentRed
    val trackColor = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)
    val targetMarkerColor = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.85f)

    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier.size(size)
    ) {
        Canvas(modifier = Modifier.size(size)) {
            val strokePx = strokeWidth.toPx()
            val arcSize = Size(this.size.width - strokePx, this.size.height - strokePx)
            val topLeft = Offset(strokePx / 2f, strokePx / 2f)

            // 270 degree arc starting from 135 deg to 405 deg
            val startAngle = 135f
            val sweepAngle = 270f

            // Background Track
            drawArc(
                color = trackColor,
                startAngle = startAngle,
                sweepAngle = sweepAngle,
                useCenter = false,
                topLeft = topLeft,
                size = arcSize,
                style = Stroke(width = strokePx, cap = StrokeCap.Round)
            )

            // Active Progress: Only draw if there are recorded classes and percentage > 0
            val currentSweep = if (hasClasses) {
                (animatedPercentage / 100f) * sweepAngle
            } else {
                0f
            }

            if (currentSweep > 0) {
                drawArc(
                    color = progressColor,
                    startAngle = startAngle,
                    sweepAngle = currentSweep,
                    useCenter = false,
                    topLeft = topLeft,
                    size = arcSize,
                    style = Stroke(width = strokePx, cap = StrokeCap.Round)
                )
            }

            // Target marker line
            val targetAngle = startAngle + (targetPercentage.toFloat().coerceIn(0f, 100f) / 100f) * sweepAngle
            val rad = Math.toRadians(targetAngle.toDouble())
            val radius = (this.size.width - strokePx) / 2f
            val center = Offset(this.size.width / 2f, this.size.height / 2f)

            val innerR = radius - strokePx * 0.7f
            val outerR = radius + strokePx * 0.7f

            val startP = Offset(
                x = center.x + innerR * cos(rad).toFloat(),
                y = center.y + innerR * sin(rad).toFloat()
            )
            val endP = Offset(
                x = center.x + outerR * cos(rad).toFloat(),
                y = center.y + outerR * sin(rad).toFloat()
            )

            drawLine(
                color = targetMarkerColor,
                start = startP,
                end = endP,
                strokeWidth = 3.dp.toPx(),
                cap = StrokeCap.Round
            )
        }

        // Center Content
        Column(
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = String.format(Locale.US, "%.1f%%", clampedPercentage),
                style = MaterialTheme.typography.headlineMedium.copy(
                    fontWeight = FontWeight.Bold,
                    fontSize = 32.sp
                ),
                color = MaterialTheme.colorScheme.onBackground
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = subtitle,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Text(
                text = when {
                    !hasClasses -> "No classes recorded yet"
                    isAboveTarget -> "Target ${targetPercentage.toInt()}% reached"
                    else -> "Below ${targetPercentage.toInt()}% target"
                },
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                color = when {
                    !hasClasses -> MaterialTheme.colorScheme.onSurfaceVariant
                    isAboveTarget -> PresentGreen
                    else -> AbsentRed
                }
            )
        }
    }
}
