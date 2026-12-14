package com.example.ui.components

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.animateIntAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.ui.theme.ActionOrange
import com.example.ui.theme.ActionOrangeLight
import com.example.ui.theme.EmeraldGlow
import com.example.ui.theme.EmeraldMain
import com.example.ui.theme.InfoBlue
import com.example.ui.theme.InfoBlueSoft
import com.example.ui.theme.LocalYjColors
import com.example.ui.theme.MonoMetricLarge
import com.example.ui.theme.MonoMetricSmall
import com.example.ui.theme.PureWhite
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin

data class ChartPoint(
    val label: String,
    val value: Float,
    val detail: String = ""
)

/**
 * Lightweight 3D-styled animated step ring & counter dial.
 * Uses layered Canvas strokes + soft shadow inner dial without heavy 3D engines.
 */
@Composable
fun AnimatedStepRing(
    steps: Long,
    goal: Int,
    modifier: Modifier = Modifier,
    ringSize: Dp = 212.dp
) {
    val yjColors = LocalYjColors.current
    val targetFraction = if (goal > 0) (steps.toFloat() / goal.toFloat()).coerceIn(0f, 1f) else 0f
    val animatedFraction by animateFloatAsState(
        targetValue = targetFraction,
        animationSpec = spring(stiffness = Spring.StiffnessLow, dampingRatio = Spring.DampingRatioNoBouncy),
        label = "step_ring_progress"
    )
    val animatedSteps by animateIntAsState(
        targetValue = steps.coerceAtMost(Int.MAX_VALUE.toLong()).toInt(),
        animationSpec = spring(stiffness = Spring.StiffnessLow, dampingRatio = Spring.DampingRatioNoBouncy),
        label = "step_counter_anim"
    )

    val trackOuter = Color(0xFFE2E8F0)
    val trackInner = Color(0xFFF1F5F9)
    val startSweep = -225f
    val totalSweep = 270f

    Box(
        modifier = modifier.size(ringSize),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val strokePx = 18.dp.toPx()
            val inset = strokePx / 2f + 8.dp.toPx()
            val arcSize = Size(size.width - inset * 2f, size.height - inset * 2f)
            val topLeft = Offset(inset, inset)

            // Soft 3D track shadow underneath
            drawArc(
                color = Color(0xFFCBD5E1).copy(alpha = 0.65f),
                startAngle = startSweep,
                sweepAngle = totalSweep,
                useCenter = false,
                topLeft = Offset(topLeft.x, topLeft.y + 3.dp.toPx()),
                size = arcSize,
                style = Stroke(width = strokePx, cap = StrokeCap.Round)
            )

            // Recessed track groove
            drawArc(
                brush = Brush.verticalGradient(listOf(trackOuter, trackInner)),
                startAngle = startSweep,
                sweepAngle = totalSweep,
                useCenter = false,
                topLeft = topLeft,
                size = arcSize,
                style = Stroke(width = strokePx, cap = StrokeCap.Round)
            )

            if (animatedFraction > 0f) {
                val activeSweep = totalSweep * animatedFraction
                // 3D arc drop shadow
                drawArc(
                    color = EmeraldMain.copy(alpha = 0.25f),
                    startAngle = startSweep,
                    sweepAngle = activeSweep,
                    useCenter = false,
                    topLeft = Offset(topLeft.x, topLeft.y + 3.dp.toPx()),
                    size = arcSize,
                    style = Stroke(width = strokePx, cap = StrokeCap.Round)
                )

                // Main vibrant Green -> Light Green -> Orange 3D gradient arc
                drawArc(
                    brush = Brush.sweepGradient(
                        colors = listOf(EmeraldMain, EmeraldGlow, ActionOrangeLight, ActionOrange)
                    ),
                    startAngle = startSweep,
                    sweepAngle = activeSweep,
                    useCenter = false,
                    topLeft = topLeft,
                    size = arcSize,
                    style = Stroke(width = strokePx, cap = StrokeCap.Round)
                )

                // Specular highlight ribbon inside the stroke
                drawArc(
                    color = PureWhite.copy(alpha = 0.28f),
                    startAngle = startSweep,
                    sweepAngle = activeSweep,
                    useCenter = false,
                    topLeft = Offset(topLeft.x + 2.dp.toPx(), topLeft.y + 2.dp.toPx()),
                    size = Size(arcSize.width - 4.dp.toPx(), arcSize.height - 4.dp.toPx()),
                    style = Stroke(width = 3.dp.toPx(), cap = StrokeCap.Round)
                )

                // Glowing end-cap indicator
                val endAngleRad = ((startSweep + activeSweep) * PI / 180.0)
                val radius = arcSize.width / 2f
                val cx = topLeft.x + radius + (radius * cos(endAngleRad)).toFloat()
                val cy = topLeft.y + radius + (radius * sin(endAngleRad)).toFloat()
                drawCircle(
                    color = PureWhite,
                    radius = 5.5.dp.toPx(),
                    center = Offset(cx, cy)
                )
                drawCircle(
                    color = ActionOrange,
                    radius = 3.dp.toPx(),
                    center = Offset(cx, cy)
                )
            }
        }

        // Elevated 3D white center dial
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
            modifier = Modifier
                .size(ringSize * 0.65f)
                .shadow(8.dp, CircleShape, ambientColor = InfoBlue.copy(alpha = 0.16f))
                .clip(CircleShape)
                .background(Brush.verticalGradient(listOf(PureWhite, Color(0xFFF8FAFC))))
                .border(1.5.dp, Color(0xFFE2E8F0), CircleShape)
                .padding(horizontal = 12.dp, vertical = 10.dp)
        ) {
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(6.dp))
                    .background(yjColors.emeraldSoftTint)
                    .padding(horizontal = 8.dp, vertical = 2.dp)
            ) {
                Text(
                    text = "STEPS TODAY",
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Bold,
                    color = EmeraldMain
                )
            }
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = "%,d".format(animatedSteps),
                style = MonoMetricLarge,
                color = yjColors.primaryBlueText,
                maxLines = 1
            )
            Spacer(modifier = Modifier.height(2.dp))
            val pct = (targetFraction * 100f).roundToInt()
            Text(
                text = "$pct% OF ${"%,d".format(goal)}",
                style = MonoMetricSmall,
                color = yjColors.secondaryBlueText,
                maxLines = 1
            )
        }
    }
}

@Composable
fun MonochromeBarChart(
    points: List<ChartPoint>,
    goalValue: Float?,
    modifier: Modifier = Modifier,
    emptyText: String = "No data recorded yet",
    accentBarColor: Color = ActionOrange,
    secondaryBarColor: Color = InfoBlueSoft
) {
    val yjColors = LocalYjColors.current
    if (points.isEmpty() || points.all { it.value <= 0f }) {
        Box(
            modifier = modifier
                .fillMaxWidth()
                .height(160.dp),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = emptyText,
                style = MaterialTheme.typography.bodyMedium,
                color = yjColors.secondaryBlueText
            )
        }
        return
    }

    var selectedIndex by remember(points.size) { mutableIntStateOf(points.lastIndex) }
    val clampedSelected = selectedIndex.coerceIn(0, points.lastIndex)
    val selectedPoint = points[clampedSelected]

    val maxVal = maxOf(
        points.maxOfOrNull { it.value } ?: 1f,
        goalValue ?: 1f,
        1f
    )
    val guideColor = EmeraldMain.copy(alpha = 0.55f)

    Column(modifier = modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(8.dp))
                    .background(yjColors.lightBluePlate)
                    .padding(horizontal = 9.dp, vertical = 4.dp)
            ) {
                Text(
                    text = "${selectedPoint.label}: ${selectedPoint.detail.ifBlank { selectedPoint.value.roundToInt().toString() }}",
                    style = MonoMetricSmall,
                    color = yjColors.primaryBlueText,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            if (goalValue != null && goalValue > 0f) {
                Text(
                    text = "GOAL ${"%,d".format(goalValue.roundToInt())}",
                    style = MaterialTheme.typography.labelSmall,
                    color = EmeraldMain
                )
            }
        }
        Spacer(modifier = Modifier.height(12.dp))

        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(148.dp)
                .pointerInput(points) {
                    detectTapGestures { offset ->
                        if (points.isNotEmpty() && size.width > 0) {
                            val idx = ((offset.x / size.width) * points.size).toInt()
                                .coerceIn(0, points.lastIndex)
                            selectedIndex = idx
                        }
                    }
                }
        ) {
            val count = points.size
            val slotWidth = size.width / count.toFloat()
            val barWidth = (slotWidth * 0.56f).coerceIn(5.dp.toPx(), 28.dp.toPx())
            val chartHeight = size.height - 8.dp.toPx()

            if (goalValue != null && goalValue > 0f) {
                val goalY = chartHeight - ((goalValue / maxVal).coerceIn(0f, 1f) * chartHeight) + 4.dp.toPx()
                drawLine(
                    color = guideColor,
                    start = Offset(0f, goalY),
                    end = Offset(size.width, goalY),
                    strokeWidth = 1.5.dp.toPx(),
                    pathEffect = PathEffect.dashPathEffect(floatArrayOf(10f, 8f), 0f)
                )
            }

            points.forEachIndexed { index, point ->
                val ratio = (point.value / maxVal).coerceIn(0f, 1f)
                val barHeight = (chartHeight * ratio).coerceAtLeast(if (point.value > 0f) 6.dp.toPx() else 3.dp.toPx())
                val left = index * slotWidth + (slotWidth - barWidth) / 2f
                val top = chartHeight - barHeight + 4.dp.toPx()
                val isSelected = index == clampedSelected
                val topBar = if (isSelected) accentBarColor else secondaryBarColor.copy(alpha = 0.72f)
                val bottomBar = if (isSelected) accentBarColor.copy(alpha = 0.78f) else secondaryBarColor.copy(alpha = 0.45f)

                // Soft 3D bar shadow
                drawRoundRect(
                    color = Color(0xFFCBD5E1).copy(alpha = 0.55f),
                    topLeft = Offset(left + 1.5.dp.toPx(), top + 2.dp.toPx()),
                    size = Size(barWidth, barHeight),
                    cornerRadius = CornerRadius(6.dp.toPx(), 6.dp.toPx())
                )

                drawRoundRect(
                    brush = Brush.verticalGradient(listOf(topBar, bottomBar)),
                    topLeft = Offset(left, top),
                    size = Size(barWidth, barHeight),
                    cornerRadius = CornerRadius(6.dp.toPx(), 6.dp.toPx())
                )
            }
        }

        Spacer(modifier = Modifier.height(6.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            val step = if (points.size > 10) (points.size / 5).coerceAtLeast(1) else 1
            points.forEachIndexed { index, point ->
                if (index % step == 0 || index == points.lastIndex) {
                    Text(
                        text = point.label,
                        style = MaterialTheme.typography.labelSmall,
                        color = if (index == clampedSelected) {
                            yjColors.buttonOrange
                        } else {
                            yjColors.secondaryBlueText
                        }
                    )
                }
            }
        }
    }
}

@Composable
fun MonochromeTrendChart(
    points: List<ChartPoint>,
    minY: Float,
    maxY: Float,
    unitLabel: String,
    modifier: Modifier = Modifier,
    emptyText: String = "No measurements recorded yet"
) {
    val yjColors = LocalYjColors.current
    if (points.isEmpty()) {
        Box(
            modifier = modifier
                .fillMaxWidth()
                .height(140.dp),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = emptyText,
                style = MaterialTheme.typography.bodyMedium,
                color = yjColors.secondaryBlueText
            )
        }
        return
    }

    val lineColor = yjColors.buttonOrange
    val dotColor = yjColors.primaryBlueText
    val gridColor = yjColors.cardBorder
    val fillTop = lineColor.copy(alpha = 0.25f)
    val fillBottom = Color.Transparent
    val span = (maxY - minY).coerceAtLeast(1f)

    Column(modifier = modifier.fillMaxWidth()) {
        val latest = points.last()
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(8.dp))
                    .background(yjColors.lightBluePlate)
                    .padding(horizontal = 8.dp, vertical = 3.dp)
            ) {
                Text(
                    text = "LATEST: ${latest.value.roundToInt()} $unitLabel",
                    style = MonoMetricSmall,
                    color = yjColors.primaryBlueText
                )
            }
            Text(
                text = "${points.size} SAMPLES",
                style = MaterialTheme.typography.labelSmall,
                color = yjColors.secondaryBlueText
            )
        }
        Spacer(modifier = Modifier.height(10.dp))

        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(128.dp)
                .padding(vertical = 4.dp)
        ) {
            listOf(0.2f, 0.5f, 0.8f).forEach { frac ->
                val y = size.height * frac
                drawLine(
                    color = gridColor,
                    start = Offset(0f, y),
                    end = Offset(size.width, y),
                    strokeWidth = 1.dp.toPx()
                )
            }

            val coords = points.mapIndexed { idx, pt ->
                val x = if (points.size == 1) size.width / 2f else (idx.toFloat() / (points.size - 1)) * size.width
                val normY = ((pt.value - minY) / span).coerceIn(0f, 1f)
                val y = size.height - (normY * (size.height - 12.dp.toPx())) - 6.dp.toPx()
                Offset(x, y)
            }

            if (coords.size >= 2) {
                val strokePath = Path().apply {
                    moveTo(coords.first().x, coords.first().y)
                    for (i in 1 until coords.size) {
                        val prev = coords[i - 1]
                        val curr = coords[i]
                        val midX = (prev.x + curr.x) / 2f
                        cubicTo(midX, prev.y, midX, curr.y, curr.x, curr.y)
                    }
                }
                val fillPath = Path().apply {
                    addPath(strokePath)
                    lineTo(coords.last().x, size.height)
                    lineTo(coords.first().x, size.height)
                    close()
                }
                drawPath(
                    path = fillPath,
                    brush = Brush.verticalGradient(listOf(fillTop, fillBottom))
                )
                drawPath(
                    path = strokePath,
                    color = lineColor,
                    style = Stroke(width = 3.dp.toPx(), cap = StrokeCap.Round)
                )
            }

            coords.forEachIndexed { idx, pt ->
                val radius = if (idx == coords.lastIndex) 5.5.dp.toPx() else 3.5.dp.toPx()
                drawCircle(color = PureWhite, radius = radius + 1.5.dp.toPx(), center = pt)
                drawCircle(color = if (idx == coords.lastIndex) lineColor else dotColor, radius = radius, center = pt)
            }
        }

        Spacer(modifier = Modifier.height(4.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = points.first().label,
                style = MaterialTheme.typography.labelSmall,
                color = yjColors.secondaryBlueText
            )
            Text(
                text = points.last().label,
                style = MaterialTheme.typography.labelSmall,
                color = yjColors.secondaryBlueText
            )
        }
    }
}
