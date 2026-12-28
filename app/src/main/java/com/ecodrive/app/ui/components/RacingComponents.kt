package com.ecodrive.app.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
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
import androidx.compose.foundation.shape.GenericShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.ecodrive.app.ui.theme.EcoColors
import com.ecodrive.app.ui.theme.EcoType
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

val SlantedPillShape = GenericShape { size, _ ->
    val skew = (size.height * 0.24f).coerceAtMost(size.width * 0.14f)
    moveTo(skew, 0f)
    lineTo(size.width, 0f)
    lineTo(size.width - skew, size.height)
    lineTo(0f, size.height)
    close()
}

/**
 * Animated NFS-inspired perspective horizon grid + reactive radial vignette glow.
 */
@Composable
fun AmbientCockpitBackground(
    accentColor: Color,
    isActive: Boolean,
    modifier: Modifier = Modifier
) {
    val infinite = rememberInfiniteTransition(label = "cockpit_grid")
    val gridPhase by infinite.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = if (isActive) 1500 else 5500, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "grid_phase"
    )
    val animatedAccent by animateColorAsState(
        targetValue = accentColor,
        animationSpec = tween(350),
        label = "bg_accent"
    )

    Canvas(modifier = modifier.fillMaxSize()) {
        val w = size.width
        val h = size.height

        drawRect(
            brush = Brush.verticalGradient(
                0f to EcoColors.VoidBlack,
                0.55f to EcoColors.Obsidian,
                1f to Color(0xFF0A1424)
            )
        )

        // Subtle ambient neon halo behind gauge area
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(animatedAccent.copy(alpha = if (isActive) 0.16f else 0.08f), Color.Transparent),
                center = Offset(w * 0.5f, h * 0.34f),
                radius = w * 0.72f
            ),
            radius = w * 0.72f,
            center = Offset(w * 0.5f, h * 0.34f)
        )

        // Lower horizon perspective lines
        val horizonY = h * 0.68f
        val cx = w * 0.5f
        for (i in -5..5) {
            val topX = cx + i * (w * 0.045f)
            val botX = cx + i * (w * 0.22f)
            drawLine(
                color = animatedAccent.copy(alpha = 0.09f),
                start = Offset(topX, horizonY),
                end = Offset(botX, h),
                strokeWidth = 1.5f
            )
        }
        val rows = 6
        for (r in 0..rows) {
            val t = ((r + gridPhase) / rows).coerceIn(0f, 1f)
            val eased = t * t
            val y = horizonY + eased * (h - horizonY)
            drawLine(
                color = animatedAccent.copy(alpha = 0.04f + eased * 0.11f),
                start = Offset(0f, y),
                end = Offset(w, y),
                strokeWidth = 1.5f
            )
        }
    }
}

/**
 * Calibrated Forza x NFS digital Eco-Boost Tachometer gauge.
 */
@Composable
fun EcoTachometerGauge(
    speedKmh: Float,
    ecoBoostPct: Float,
    comboMultiplier: Float,
    accentColor: Color,
    isActive: Boolean,
    size: Dp = 248.dp,
    modifier: Modifier = Modifier
) {
    val animatedBoost by animateFloatAsState(
        targetValue = (ecoBoostPct / 100f).coerceIn(0f, 1f),
        animationSpec = spring(stiffness = Spring.StiffnessLow, dampingRatio = 0.8f),
        label = "boost_arc"
    )
    val animatedSpeed by animateFloatAsState(
        targetValue = speedKmh.coerceAtLeast(0f),
        animationSpec = tween(durationMillis = 380, easing = FastOutSlowInEasing),
        label = "speed_num"
    )
    val animatedAccent by animateColorAsState(
        targetValue = accentColor,
        animationSpec = tween(280),
        label = "gauge_accent"
    )

    val infinite = rememberInfiniteTransition(label = "pulse_ring")
    val haloAlpha by infinite.animateFloat(
        initialValue = 0.22f,
        targetValue = if (isActive && ecoBoostPct >= 80f) 0.55f else 0.30f,
        animationSpec = infiniteRepeatable(tween(1100), RepeatMode.Reverse),
        label = "halo_alpha"
    )

    Box(modifier = modifier.size(size), contentAlignment = Alignment.Center) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val strokeW = this.size.minDimension * 0.072f
            val inset = strokeW * 1.45f
            val arcSize = Size(this.size.width - inset * 2, this.size.height - inset * 2)
            val topLeft = Offset(inset, inset)
            val cx = this.size.width / 2f
            val cy = this.size.height / 2f
            val outerR = this.size.minDimension / 2f - strokeW * 0.35f
            val innerTickR = outerR - strokeW * 0.6f

            // Inner dark glass bezel
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(Color(0xFF152236), EcoColors.Obsidian),
                    center = Offset(cx, cy),
                    radius = arcSize.minDimension * 0.5f
                ),
                radius = arcSize.minDimension * 0.44f,
                center = Offset(cx, cy)
            )
            drawCircle(
                color = EcoColors.Border.copy(alpha = 0.6f),
                radius = arcSize.minDimension * 0.44f,
                center = Offset(cx, cy),
                style = Stroke(width = 2f)
            )

            // Outer calibrated tachometer ticks (36 ticks across 270 deg)
            val startDeg = 135f
            val totalSweep = 270f
            val tickCount = 36
            for (i in 0..tickCount) {
                val frac = i.toFloat() / tickCount
                val angleRad = ((startDeg + frac * totalSweep) * PI / 180.0).toFloat()
                val isMajor = i % 6 == 0
                val isLit = frac <= animatedBoost
                val tickStartR = if (isMajor) innerTickR - 8f else innerTickR
                val p1 = Offset(cx + cos(angleRad) * tickStartR, cy + sin(angleRad) * tickStartR)
                val p2 = Offset(cx + cos(angleRad) * outerR, cy + sin(angleRad) * outerR)
                drawLine(
                    color = if (isLit) animatedAccent else EcoColors.BorderBright.copy(alpha = 0.55f),
                    start = p1,
                    end = p2,
                    strokeWidth = if (isMajor) 4f else 2f,
                    cap = StrokeCap.Round
                )
            }

            // Track arc
            drawArc(
                color = EcoColors.SurfaceElevated.copy(alpha = 0.9f),
                startAngle = startDeg,
                sweepAngle = totalSweep,
                useCenter = false,
                topLeft = topLeft,
                size = arcSize,
                style = Stroke(width = strokeW, cap = StrokeCap.Round)
            )

            // Soft outer neon halo glow
            val sweep = totalSweep * animatedBoost
            if (sweep > 1f) {
                drawArc(
                    color = animatedAccent.copy(alpha = haloAlpha),
                    startAngle = startDeg,
                    sweepAngle = sweep,
                    useCenter = false,
                    topLeft = topLeft,
                    size = arcSize,
                    style = Stroke(width = strokeW * 1.9f, cap = StrokeCap.Round)
                )
                // Active boost sweep arc with gradient
                drawArc(
                    brush = Brush.sweepGradient(
                        0.0f to EcoColors.Cyan,
                        0.45f to EcoColors.Emerald,
                        0.75f to animatedAccent,
                        1.0f to EcoColors.Cyan,
                        center = Offset(cx, cy)
                    ),
                    startAngle = startDeg,
                    sweepAngle = sweep,
                    useCenter = false,
                    topLeft = topLeft,
                    size = arcSize,
                    style = Stroke(width = strokeW, cap = StrokeCap.Round)
                )

                // Glowing tip node
                val tipRad = ((startDeg + sweep) * PI / 180.0).toFloat()
                val arcR = arcSize.width / 2f
                val tip = Offset(cx + cos(tipRad) * arcR, cy + sin(tipRad) * arcR)
                drawCircle(color = Color.White, radius = strokeW * 0.34f, center = tip)
            }
        }

        // Center Speed + Combo readout
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                text = "ECO BOOST ${(ecoBoostPct).toInt()}%",
                style = EcoType.LabelTrack,
                color = animatedAccent,
                fontSize = 9.sp
            )
            Text(
                text = "${animatedSpeed.toInt()}",
                style = EcoType.DisplayNumeric,
                color = EcoColors.TextPrimary,
                fontSize = 62.sp
            )
            Text(
                text = "KM/H",
                style = EcoType.LabelTrack,
                color = EcoColors.TextMuted,
                fontSize = 11.sp
            )
            Spacer(Modifier.height(8.dp))
            SkewedBadge(
                text = String.format("x%.1f COMBO", comboMultiplier),
                color = animatedAccent
            )
        }
    }
}

/**
 * Skewed parallelogram racing badge (NFS style).
 */
@Composable
fun SkewedBadge(
    text: String,
    color: Color,
    filled: Boolean = false,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .clip(SlantedPillShape)
            .background(if (filled) color else color.copy(alpha = 0.16f))
            .border(1.dp, color.copy(alpha = if (filled) 1f else 0.7f), SlantedPillShape)
            .padding(horizontal = 12.dp, vertical = 4.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = text,
            color = if (filled) EcoColors.VoidBlack else color,
            fontSize = 10.sp,
            fontWeight = FontWeight.Black,
            letterSpacing = 1.sp
        )
    }
}

/**
 * Horizontal Ghost Chase ribbon comparing your live score against the locked target rival.
 */
@Composable
fun GhostChaseRibbon(
    playerScore: Int,
    targetCallsign: String,
    targetScore: Int,
    accentColor: Color,
    modifier: Modifier = Modifier
) {
    val maxScore = maxOf(targetScore, playerScore, 1000)
    val playerFrac by animateFloatAsState(
        targetValue = (playerScore.toFloat() / maxScore).coerceIn(0.03f, 0.97f),
        animationSpec = spring(stiffness = Spring.StiffnessLow),
        label = "player_pos"
    )
    val rivalFrac = (targetScore.toFloat() / maxScore).coerceIn(0.08f, 0.97f)
    val gap = targetScore - playerScore

    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(EcoColors.SurfaceGlass)
            .border(1.dp, EcoColors.Border, RoundedCornerShape(16.dp))
            .padding(horizontal = 14.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text("GHOST CHASE", style = EcoType.LabelTrack, color = EcoColors.TextMuted)
            Text(
                text = if (gap > 0) "-$gap PTS TO $targetCallsign" else "AHEAD OF $targetCallsign!",
                color = if (gap > 0) EcoColors.Amber else EcoColors.Emerald,
                fontSize = 11.sp,
                fontWeight = FontWeight.Black,
                letterSpacing = 0.5.sp
            )
        }

        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(22.dp)
        ) {
            val trackY = size.height / 2f
            val trackH = 8.dp.toPx()

            // Base track ribbon
            drawRoundRect(
                color = EcoColors.SurfaceElevated,
                topLeft = Offset(0f, trackY - trackH / 2f),
                size = Size(size.width, trackH),
                cornerRadius = CornerRadius(trackH / 2f)
            )
            // Player filled trail
            drawRoundRect(
                brush = Brush.horizontalGradient(listOf(EcoColors.Cyan, accentColor)),
                topLeft = Offset(0f, trackY - trackH / 2f),
                size = Size(size.width * playerFrac, trackH),
                cornerRadius = CornerRadius(trackH / 2f)
            )
            // Target ghost marker
            val rivalX = size.width * rivalFrac
            drawCircle(
                color = EcoColors.Amber.copy(alpha = 0.35f),
                radius = 10.dp.toPx(),
                center = Offset(rivalX, trackY)
            )
            drawCircle(
                color = EcoColors.Amber,
                radius = 5.5.dp.toPx(),
                center = Offset(rivalX, trackY)
            )
            // Player live marker
            val playerX = size.width * playerFrac
            drawCircle(
                color = accentColor.copy(alpha = 0.4f),
                radius = 10.dp.toPx(),
                center = Offset(playerX, trackY)
            )
            drawCircle(
                color = Color.White,
                radius = 5.dp.toPx(),
                center = Offset(playerX, trackY)
            )
        }
    }
}

/**
 * 10-segment LED cockpit telemetry bar (GT3 / NFS style).
 */
@Composable
fun SegmentedTelemetryCard(
    label: String,
    pct: Int,
    color: Color,
    modifier: Modifier = Modifier
) {
    val activeSegments = ((pct.coerceIn(0, 100) / 100f) * 10).toInt()
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(14.dp))
            .background(EcoColors.SurfaceGlass)
            .border(1.dp, EcoColors.Border, RoundedCornerShape(14.dp))
            .padding(horizontal = 12.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.Bottom
        ) {
            Text(label, style = EcoType.LabelTrack, color = EcoColors.TextMuted, fontSize = 9.sp)
            Text(
                "$pct%",
                style = EcoType.DisplayNumeric,
                color = color,
                fontSize = 18.sp
            )
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(3.dp)
        ) {
            for (i in 1..10) {
                val lit = i <= activeSegments
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .height(7.dp)
                        .clip(RoundedCornerShape(2.dp))
                        .background(if (lit) color else EcoColors.SurfaceElevated)
                )
            }
        }
    }
}

/**
 * Floating obsidian glass bottom navigation dock.
 */
data class DockItem(val label: String, val icon: ImageVector)

@Composable
fun FloatingGlassDock(
    items: List<DockItem>,
    selectedIndex: Int,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp, vertical = 14.dp)
            .shadow(16.dp, RoundedCornerShape(28.dp))
            .clip(RoundedCornerShape(28.dp))
            .background(Color(0xEB0D1422))
            .border(1.dp, EcoColors.BorderBright.copy(alpha = 0.7f), RoundedCornerShape(28.dp))
            .padding(6.dp),
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        items.forEachIndexed { idx, item ->
            val selected = idx == selectedIndex
            Row(
                modifier = Modifier
                    .weight(1f)
                    .clip(RoundedCornerShape(22.dp))
                    .background(
                        if (selected) Brush.horizontalGradient(listOf(EcoColors.Cyan, EcoColors.Emerald))
                        else Brush.horizontalGradient(listOf(Color.Transparent, Color.Transparent))
                    )
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null
                    ) { onSelect(idx) }
                    .padding(vertical = 11.dp),
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = item.icon,
                    contentDescription = item.label,
                    tint = if (selected) EcoColors.VoidBlack else EcoColors.TextMuted,
                    modifier = Modifier.size(18.dp)
                )
                if (selected) {
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = item.label,
                        color = EcoColors.VoidBlack,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Black,
                        letterSpacing = 0.8.sp
                    )
                }
            }
        }
    }
}

@Composable
fun LivePulseDot(color: Color, active: Boolean) {
    val infinite = rememberInfiniteTransition(label = "dot_pulse")
    val alpha by infinite.animateFloat(
        initialValue = if (active) 0.35f else 0.7f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(750), RepeatMode.Reverse),
        label = "dot_alpha"
    )
    Box(
        modifier = Modifier
            .size(9.dp)
            .clip(CircleShape)
            .background(color.copy(alpha = alpha))
    )
}
