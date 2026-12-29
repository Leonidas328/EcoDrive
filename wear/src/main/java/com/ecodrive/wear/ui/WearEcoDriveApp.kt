package com.ecodrive.wear.ui

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.wear.compose.foundation.pager.HorizontalPager
import androidx.wear.compose.foundation.pager.rememberPagerState
import androidx.wear.compose.material3.AppScaffold
import androidx.wear.compose.material3.Button
import androidx.wear.compose.material3.ButtonDefaults
import androidx.wear.compose.material3.MaterialTheme
import androidx.wear.compose.material3.OutlinedButton
import androidx.wear.compose.material3.Text
import androidx.wear.compose.material3.TimeText
import com.ecodrive.wear.data.WatchHudState
import com.ecodrive.wear.data.WearStateRepository
import com.ecodrive.wear.haptics.EcoHaptics

private object WearPalette {
    val Void = Color(0xFF07080A)
    val Surface = Color(0xFF101217)
    val Hairline = Color(0xFF20252F)
    val Mint = Color(0xFF2EE59D)
    val Amber = Color(0xFFFFB547)
    val Coral = Color(0xFFFF5566)
    val TextPrimary = Color(0xFFF6F7F9)
    val TextMuted = Color(0xFF667085)
}

@Composable
fun WearEcoDriveApp(
    state: WatchHudState,
    haptics: EcoHaptics,
    onCommand: (String) -> Unit
) {
    LaunchedEffect(state.feedback) {
        if (state.feedback != "NONE") haptics.onFeedback(state.feedback)
    }
    LaunchedEffect(state.status) {
        if (state.status == "FINISHED") haptics.onRunFinished()
    }

    val accent by animateColorAsState(
        targetValue = when (state.feedback) {
            "HARSH_BRAKE", "HARD_LAUNCH" -> WearPalette.Coral
            else -> WearPalette.Mint
        },
        animationSpec = tween(250),
        label = "watch_accent"
    )

    val pagerState = rememberPagerState(pageCount = { 3 })

    MaterialTheme {
        AppScaffold(timeText = { TimeText() }) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(WearPalette.Void)
            ) {
                HorizontalPager(state = pagerState) { page ->
                    when (page) {
                        0 -> DialPage(state, accent)
                        1 -> ControlsPage(state, accent, onCommand)
                        else -> PodiumPage(state)
                    }
                }
            }
        }
    }
}

@Composable
private fun DialPage(state: WatchHudState, accent: Color) {
    val sweep by animateFloatAsState(
        targetValue = (state.ecoBoostPct / 100f).coerceIn(0f, 1f) * 260f,
        animationSpec = spring(stiffness = Spring.StiffnessLow),
        label = "watch_sweep"
    )

    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        Canvas(modifier = Modifier.fillMaxSize().padding(10.dp)) {
            val strokeW = 5.dp.toPx()
            val inset = strokeW / 2f
            val arcSize = Size(size.width - strokeW, size.height - strokeW)
            drawArc(
                color = WearPalette.Hairline,
                startAngle = 140f,
                sweepAngle = 260f,
                useCenter = false,
                topLeft = Offset(inset, inset),
                size = arcSize,
                style = Stroke(width = strokeW, cap = StrokeCap.Round)
            )
            if (sweep > 1f) {
                drawArc(
                    color = accent,
                    startAngle = 140f,
                    sweepAngle = sweep,
                    useCenter = false,
                    topLeft = Offset(inset, inset),
                    size = arcSize,
                    style = Stroke(width = strokeW, cap = StrokeCap.Round)
                )
            }
        }

        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Text(
                text = "#${state.currentRank}/${state.totalDrivers}",
                fontFamily = FontFamily.Monospace,
                color = if (state.currentRank <= 3) WearPalette.Mint else WearPalette.TextMuted,
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = "%,d".format(state.score),
                fontFamily = FontFamily.Monospace,
                color = WearPalette.TextPrimary,
                fontSize = 34.sp,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = "${state.speedKmh.toInt()} km/h · x%.1f".format(state.comboMultiplier),
                fontFamily = FontFamily.Monospace,
                color = accent,
                fontSize = 10.sp,
                fontWeight = FontWeight.SemiBold
            )
        }
    }
}

@Composable
private fun ControlsPage(
    state: WatchHudState,
    accent: Color,
    onCommand: (String) -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 20.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Text(
            text = if (state.gapToNextRival > 0) "-%,d".format(state.gapToNextRival) else "LEAD",
            fontFamily = FontFamily.Monospace,
            color = if (state.gapToNextRival > 0) WearPalette.Amber else WearPalette.Mint,
            fontSize = 18.sp,
            fontWeight = FontWeight.Bold
        )
        Text(
            text = if (state.gapToNextRival > 0) "to ${state.nextRivalCallsign}" else state.callsign,
            color = WearPalette.TextMuted,
            fontSize = 10.sp
        )
        Spacer(Modifier.height(12.dp))
        Button(
            onClick = {
                onCommand(if (state.isActive) WearStateRepository.CMD_FINISH else WearStateRepository.CMD_START)
            },
            modifier = Modifier.fillMaxWidth().height(40.dp),
            colors = ButtonDefaults.buttonColors(
                containerColor = if (state.isActive) WearPalette.Coral else WearPalette.Mint,
                contentColor = WearPalette.Void
            )
        ) {
            Text(
                text = if (state.isActive) "End Drive" else "Start Drive",
                fontWeight = FontWeight.Bold,
                fontSize = 12.sp
            )
        }
        Spacer(Modifier.height(6.dp))
        OutlinedButton(
            onClick = { onCommand(WearStateRepository.CMD_TOGGLE_DEMO) },
            modifier = Modifier.fillMaxWidth().height(34.dp)
        ) {
            Text(
                text = if (state.isDemoMode) "Demo" else "GPS",
                color = accent,
                fontSize = 10.sp,
                fontWeight = FontWeight.SemiBold
            )
        }
    }
}

@Composable
private fun PodiumPage(state: WatchHudState) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 22.dp, vertical = 24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(5.dp)
    ) {
        Text(
            "TOP 3",
            fontFamily = FontFamily.Monospace,
            color = WearPalette.TextMuted,
            fontSize = 10.sp,
            fontWeight = FontWeight.Bold
        )
        state.podium.take(3).forEach { entry ->
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(10.dp))
                    .background(WearPalette.Surface)
                    .border(
                        1.dp,
                        if (entry.isPlayer) WearPalette.Mint else WearPalette.Hairline,
                        RoundedCornerShape(10.dp)
                    )
                    .padding(horizontal = 10.dp, vertical = 6.dp),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    "#${entry.rank} ${entry.callsign}",
                    color = WearPalette.TextPrimary,
                    fontSize = 10.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                Text(
                    "%,d".format(entry.score),
                    fontFamily = FontFamily.Monospace,
                    color = if (entry.rank == 1) WearPalette.Mint else WearPalette.TextMuted,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }
}
