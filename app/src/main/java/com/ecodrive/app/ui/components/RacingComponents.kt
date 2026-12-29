package com.ecodrive.app.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.ecodrive.app.ui.theme.EcoColors
import com.ecodrive.app.ui.theme.EcoFonts
import com.ecodrive.app.ui.theme.EcoType
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/**
 * Clean Polestar / Porsche Track Precision calibrated Eco-Boost ring dial.
 * Thin 6dp sweep arc, subtle radial tick marks, tabular JetBrains Mono numerals.
 */
@Composable
fun PrecisionEcoDial(
    speedKmh: Float,
    ecoBoostPct: Float,
    comboMultiplier: Float,
    accentColor: Color,
    isActive: Boolean,
    size: Dp = 236.dp,
    modifier: Modifier = Modifier
) {
    val animatedBoost by animateFloatAsState(
        targetValue = (ecoBoostPct / 100f).coerceIn(0f, 1f),
        animationSpec = spring(stiffness = Spring.StiffnessLow, dampingRatio = 0.85f),
        label = "dial_boost"
    )
    val animatedSpeed by animateFloatAsState(
        targetValue = speedKmh.coerceAtLeast(0f),
        animationSpec = tween(320, easing = FastOutSlowInEasing),
        label = "dial_speed"
    )
    val animatedAccent by animateColorAsState(
        targetValue = accentColor,
        animationSpec = tween(300),
        label = "dial_accent"
    )

    Box(modifier = modifier.size(size), contentAlignment = Alignment.Center) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val strokeW = 6.dp.toPx()
            val tickInset = 12.dp.toPx()
            val arcInset = strokeW / 2f + 1.dp.toPx()
            val arcSize = Size(this.size.width - arcInset * 2, this.size.height - arcInset * 2)
            val topLeft = Offset(arcInset, arcInset)
            val cx = this.size.width / 2f
            val cy = this.size.height / 2f
            val startDeg = 140f
            val totalSweep = 260f

            // Subtle inner ambient disc glow when active
            if (isActive) {
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(animatedAccent.copy(alpha = 0.08f), Color.Transparent),
                        center = Offset(cx, cy),
                        radius = this.size.minDimension * 0.45f
                    ),
                    radius = this.size.minDimension * 0.45f,
                    center = Offset(cx, cy)
                )
            }

            // Hairline track ring
            drawArc(
                color = EcoColors.HairlineStrong.copy(alpha = 0.65f),
                startAngle = startDeg,
                sweepAngle = totalSweep,
                useCenter = false,
                topLeft = topLeft,
                size = arcSize,
                style = Stroke(width = strokeW, cap = StrokeCap.Round)
            )

            // Calibrated inner radial ticks (40 ticks)
            val outerTickR = this.size.minDimension / 2f - tickInset
            val ticks = 40
            for (i in 0..ticks) {
                val frac = i.toFloat() / ticks
                val rad = ((startDeg + frac * totalSweep) * PI / 180.0).toFloat()
                val major = i % 10 == 0
                val innerR = outerTickR - if (major) 8.dp.toPx() else 4.dp.toPx()
                val lit = frac <= animatedBoost
                drawLine(
                    color = when {
                        lit && major -> animatedAccent
                        lit -> animatedAccent.copy(alpha = 0.65f)
                        major -> EcoColors.TextMuted.copy(alpha = 0.55f)
                        else -> EcoColors.HairlineStrong.copy(alpha = 0.45f)
                    },
                    start = Offset(cx + cos(rad) * innerR, cy + sin(rad) * innerR),
                    end = Offset(cx + cos(rad) * outerTickR, cy + sin(rad) * outerTickR),
                    strokeWidth = if (major) 1.8.dp.toPx() else 1.dp.toPx(),
                    cap = StrokeCap.Round
                )
            }

            // Active sweep arc
            val sweep = totalSweep * animatedBoost
            if (sweep > 0.5f) {
                drawArc(
                    color = animatedAccent,
                    startAngle = startDeg,
                    sweepAngle = sweep,
                    useCenter = false,
                    topLeft = topLeft,
                    size = arcSize,
                    style = Stroke(width = strokeW, cap = StrokeCap.Round)
                )

                // Crisp precision tip indicator dot
                val tipRad = ((startDeg + sweep) * PI / 180.0).toFloat()
                val arcR = arcSize.width / 2f
                val tip = Offset(cx + cos(tipRad) * arcR, cy + sin(tipRad) * arcR)
                drawCircle(color = animatedAccent.copy(alpha = 0.3f), radius = 8.dp.toPx(), center = tip)
                drawCircle(color = EcoColors.TextPrimary, radius = 3.5.dp.toPx(), center = tip)
            }
        }

        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                text = "KM/H",
                style = EcoType.Label,
                color = EcoColors.TextMuted,
                fontSize = 10.sp
            )
            Text(
                text = "${animatedSpeed.toInt()}",
                style = EcoType.TelemetryValue,
                color = EcoColors.TextPrimary,
                fontSize = 68.sp
            )
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                StatusTag(
                    text = String.format("x%.1f", comboMultiplier),
                    color = animatedAccent
                )
                Text(
                    text = "BOOST ${ecoBoostPct.toInt()}%",
                    fontFamily = EcoFonts.Mono,
                    fontWeight = FontWeight.Medium,
                    fontSize = 11.sp,
                    color = EcoColors.TextSecondary
                )
            }
        }
    }
}

/**
 * Real-time rolling cubic Bezier telemetry sparkline (Whoop / Porsche Track Precision style).
 */
@Composable
fun LiveTelemetrySparkline(
    samples: List<Float>,
    harshIndices: List<Int>,
    accentColor: Color,
    modifier: Modifier = Modifier
) {
    val displayData = if (samples.size >= 2) samples else List(16) { 0.72f }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(EcoColors.Surface)
            .border(1.dp, EcoColors.Hairline, RoundedCornerShape(16.dp))
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text("SMOOTHNESS CURVE", style = EcoType.Label, color = EcoColors.TextMuted, fontSize = 10.sp)
            val latestPct = ((displayData.lastOrNull() ?: 0f) * 100).toInt()
            Text(
                text = if (samples.size >= 2) "$latestPct%" else "READY",
                fontFamily = EcoFonts.Mono,
                fontWeight = FontWeight.SemiBold,
                fontSize = 12.sp,
                color = if (samples.size >= 2) accentColor else EcoColors.TextMuted
            )
        }

        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(64.dp)
        ) {
            val w = size.width
            val h = size.height
            val padY = 6.dp.toPx()
            val usableH = h - padY * 2

            // Dashed 80% target reference line
            val refY = padY + usableH * 0.2f
            drawLine(
                color = EcoColors.HairlineStrong.copy(alpha = 0.7f),
                start = Offset(0f, refY),
                end = Offset(w, refY),
                strokeWidth = 1.dp.toPx(),
                pathEffect = PathEffect.dashPathEffect(floatArrayOf(8f, 8f))
            )

            val stepX = w / (displayData.size - 1).coerceAtLeast(1)
            val points = displayData.mapIndexed { idx, value ->
                val x = idx * stepX
                val y = padY + usableH * (1f - value.coerceIn(0f, 1f))
                Offset(x, y)
            }

            val linePath = Path().apply {
                moveTo(points.first().x, points.first().y)
                for (i in 1 until points.size) {
                    val prev = points[i - 1]
                    val curr = points[i]
                    val midX = (prev.x + curr.x) / 2f
                    cubicTo(midX, prev.y, midX, curr.y, curr.x, curr.y)
                }
            }

            val fillPath = Path().apply {
                addPath(linePath)
                lineTo(points.last().x, h)
                lineTo(points.first().x, h)
                close()
            }

            val lineColor = if (samples.size >= 2) accentColor else EcoColors.HairlineStrong
            drawPath(
                path = fillPath,
                brush = Brush.verticalGradient(
                    0f to lineColor.copy(alpha = if (samples.size >= 2) 0.22f else 0.08f),
                    1f to Color.Transparent
                )
            )
            drawPath(
                path = linePath,
                color = lineColor,
                style = Stroke(width = 2.dp.toPx(), cap = StrokeCap.Round)
            )

            // Harsh brake / launch event markers
            if (samples.size >= 2) {
                harshIndices.forEach { idx ->
                    val pt = points.getOrNull(idx) ?: return@forEach
                    drawCircle(color = EcoColors.Coral.copy(alpha = 0.28f), radius = 6.dp.toPx(), center = pt)
                    drawCircle(color = EcoColors.Coral, radius = 3.dp.toPx(), center = pt)
                }
                // Live head dot
                val head = points.last()
                drawCircle(color = EcoColors.VoidBlack, radius = 5.dp.toPx(), center = head)
                drawCircle(color = lineColor, radius = 3.5.dp.toPx(), center = head)
            }
        }
    }
}

/**
 * Clean F1 / Strava-style hairline live segment chase bar.
 */
@Composable
fun GhostChaseStrip(
    playerScore: Int,
    targetCallsign: String,
    targetScore: Int,
    accentColor: Color,
    modifier: Modifier = Modifier
) {
    val maxScore = maxOf(targetScore, playerScore, 1000)
    val playerFrac by animateFloatAsState(
        targetValue = (playerScore.toFloat() / maxScore).coerceIn(0.02f, 0.98f),
        animationSpec = spring(stiffness = Spring.StiffnessLow),
        label = "chase_pos"
    )
    val rivalFrac = (targetScore.toFloat() / maxScore).coerceIn(0.08f, 0.98f)
    val gap = targetScore - playerScore

    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(EcoColors.Surface)
            .border(1.dp, EcoColors.Hairline, RoundedCornerShape(16.dp))
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "TARGET • $targetCallsign",
                style = EcoType.Label,
                color = EcoColors.TextMuted,
                fontSize = 10.sp
            )
            Text(
                text = if (gap > 0) "-%,d PTS".format(gap) else "LEADING",
                fontFamily = EcoFonts.Mono,
                fontWeight = FontWeight.Bold,
                fontSize = 11.sp,
                color = if (gap > 0) EcoColors.Amber else EcoColors.Mint
            )
        }

        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(14.dp)
        ) {
            val midY = size.height / 2f
            val h = 4.dp.toPx()

            drawRoundRect(
                color = EcoColors.HairlineStrong,
                topLeft = Offset(0f, midY - h / 2f),
                size = Size(size.width, h),
                cornerRadius = CornerRadius(h / 2f)
            )
            drawRoundRect(
                color = accentColor,
                topLeft = Offset(0f, midY - h / 2f),
                size = Size(size.width * playerFrac, h),
                cornerRadius = CornerRadius(h / 2f)
            )
            // Rival tick
            val rx = size.width * rivalFrac
            drawLine(
                color = EcoColors.Amber,
                start = Offset(rx, 0f),
                end = Offset(rx, size.height),
                strokeWidth = 2.dp.toPx(),
                cap = StrokeCap.Round
            )
            // Player marker
            drawCircle(color = EcoColors.TextPrimary, radius = 4.5.dp.toPx(), center = Offset(size.width * playerFrac, midY))
        }
    }
}

@Composable
fun StatusTag(
    text: String,
    color: Color,
    filled: Boolean = false,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(6.dp))
            .background(if (filled) color else color.copy(alpha = 0.14f))
            .padding(horizontal = 8.dp, vertical = 3.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = text,
            fontFamily = EcoFonts.Mono,
            color = if (filled) EcoColors.VoidBlack else color,
            fontSize = 10.sp,
            fontWeight = FontWeight.Bold,
            letterSpacing = 0.6.sp
        )
    }
}

@Composable
fun AvatarMonogram(
    name: String,
    tint: Color,
    size: Dp = 38.dp,
    modifier: Modifier = Modifier
) {
    val initials = name.trim().take(2).uppercase().ifBlank { "DR" }
    Box(
        modifier = modifier
            .size(size)
            .clip(CircleShape)
            .background(tint.copy(alpha = 0.14f))
            .border(1.dp, tint.copy(alpha = 0.4f), CircleShape),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = initials,
            fontFamily = EcoFonts.Display,
            fontWeight = FontWeight.Bold,
            fontSize = (size.value * 0.34f).sp,
            color = tint
        )
    }
}

@Composable
fun MinimalInputRow(
    label: String,
    value: String,
    onValueChange: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Text(label, style = EcoType.Label, color = EcoColors.TextMuted, fontSize = 10.sp)
        BasicTextField(
            value = value,
            onValueChange = onValueChange,
            singleLine = true,
            textStyle = EcoType.Body.copy(
                color = EcoColors.TextPrimary,
                fontWeight = FontWeight.Medium,
                fontSize = 15.sp
            ),
            cursorBrush = SolidColor(EcoColors.Mint),
            modifier = Modifier.fillMaxWidth()
        )
    }
}

data class DockItem(val label: String, val icon: ImageVector)

@Composable
fun MinimalCapsuleDock(
    items: List<DockItem>,
    selectedIndex: Int,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 24.dp, vertical = 14.dp)
            .clip(RoundedCornerShape(32.dp))
            .background(EcoColors.SurfaceGlass)
            .border(1.dp, EcoColors.HairlineStrong, RoundedCornerShape(32.dp))
            .padding(horizontal = 8.dp, vertical = 8.dp),
        horizontalArrangement = Arrangement.SpaceEvenly,
        verticalAlignment = Alignment.CenterVertically
    ) {
        items.forEachIndexed { idx, item ->
            val selected = idx == selectedIndex
            Column(
                modifier = Modifier
                    .weight(1f)
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null
                    ) { onSelect(idx) }
                    .padding(vertical = 6.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Icon(
                    imageVector = item.icon,
                    contentDescription = item.label,
                    tint = if (selected) EcoColors.TextPrimary else EcoColors.TextMuted,
                    modifier = Modifier.size(20.dp)
                )
                Box(
                    modifier = Modifier
                        .size(width = if (selected) 16.dp else 4.dp, height = 3.dp)
                        .clip(CircleShape)
                        .background(if (selected) EcoColors.Mint else Color.Transparent)
                )
            }
        }
    }
}

@Composable
fun LiveIndicatorDot(color: Color, active: Boolean) {
    val infinite = rememberInfiniteTransition(label = "live_dot")
    val alpha by infinite.animateFloat(
        initialValue = if (active) 0.35f else 0.7f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(800), RepeatMode.Reverse),
        label = "live_dot_alpha"
    )
    Box(
        modifier = Modifier
            .size(7.dp)
            .clip(CircleShape)
            .background(color.copy(alpha = alpha))
    )
}
