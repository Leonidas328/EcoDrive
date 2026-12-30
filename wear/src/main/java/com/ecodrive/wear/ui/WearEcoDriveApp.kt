package com.ecodrive.wear.ui

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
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
        targetValue = when {
            state.feedback == "HARSH_BRAKE" || state.feedback == "HARD_LAUNCH" -> WearPalette.Coral
            state.score >= 78 -> WearPalette.Mint
            state.score >= 58 -> WearPalette.Amber
            else -> WearPalette.Coral
        },
        animationSpec = tween(250),
        label = "watch_accent"
    )

    val pagerState = rememberPagerState(pageCount = { 2 })

    MaterialTheme {
        AppScaffold(timeText = { TimeText() }) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(WearPalette.Void)
            ) {
                HorizontalPager(state = pagerState) { page ->
                    when (page) {
                        0 -> ScoreDialPage(state, accent)
                        else -> ControlsPage(state, accent, onCommand)
                    }
                }
            }
        }
    }
}

@Composable
private fun ScoreDialPage(state: WatchHudState, accent: Color) {
    val sweep by animateFloatAsState(
        targetValue = (state.score / 100f).coerceIn(0f, 1f) * 260f,
        animationSpec = spring(stiffness = Spring.StiffnessLow),
        label = "watch_score_sweep"
    )

    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        Canvas(modifier = Modifier.fillMaxSize().padding(10.dp)) {
            val strokeW = 6.dp.toPx()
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
            verticalArrangement = Arrangement.spacedBy(2.dp),
            modifier = Modifier.padding(horizontal = 24.dp)
        ) {
            Text(
                text = "GRADE ${state.grade}",
                fontFamily = FontFamily.Monospace,
                color = accent,
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = "${state.score}",
                fontFamily = FontFamily.Monospace,
                color = WearPalette.TextPrimary,
                fontSize = 44.sp,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = if (state.isActive) "${state.speedKmh.toInt()} km/h · ${state.harshBrakeCount} hard" else if (state.connected) "Synced" else "Open phone app",
                color = WearPalette.TextMuted,
                fontSize = 10.sp,
                textAlign = TextAlign.Center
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
            .padding(horizontal = 22.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Text(
            text = "${state.harshBrakeCount} hard brake(s)",
            color = if (state.harshBrakeCount > 0) WearPalette.Coral else WearPalette.Mint,
            fontSize = 12.sp,
            fontWeight = FontWeight.SemiBold
        )
        Spacer(Modifier.height(10.dp))
        Button(
            onClick = {
                onCommand(if (state.isActive) WearStateRepository.CMD_FINISH else WearStateRepository.CMD_START)
            },
            modifier = Modifier.fillMaxWidth().height(42.dp),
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
            modifier = Modifier.fillMaxWidth().height(36.dp)
        ) {
            Text(
                text = if (state.isDemoMode) "Mode: Demo" else "Mode: GPS",
                color = accent,
                fontSize = 10.sp,
                fontWeight = FontWeight.SemiBold
            )
        }
    }
}
