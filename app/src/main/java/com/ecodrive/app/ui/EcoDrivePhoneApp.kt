package com.ecodrive.app.ui

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.EmojiEvents
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.Speed
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Text
import androidx.compose.material3.VerticalDivider
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.ecodrive.app.data.LeaderboardRepository
import com.ecodrive.app.model.DriveGrade
import com.ecodrive.app.model.DriverProfile
import com.ecodrive.app.model.FeedbackEvent
import com.ecodrive.app.model.LiveRunState
import com.ecodrive.app.model.RunStatus
import com.ecodrive.app.model.TripRecord
import com.ecodrive.app.model.TripType
import com.ecodrive.app.service.RunController
import com.ecodrive.app.ui.components.AvatarMonogram
import com.ecodrive.app.ui.components.DockItem
import com.ecodrive.app.ui.components.LiveIndicatorDot
import com.ecodrive.app.ui.components.LiveTelemetrySparkline
import com.ecodrive.app.ui.components.MinimalCapsuleDock
import com.ecodrive.app.ui.components.MinimalInputRow
import com.ecodrive.app.ui.components.PrecisionEcoDial
import com.ecodrive.app.ui.components.StatusTag
import com.ecodrive.app.ui.theme.EcoColors
import com.ecodrive.app.ui.theme.EcoFonts
import com.ecodrive.app.ui.theme.EcoType
import kotlinx.coroutines.launch

@Composable
fun EcoDrivePhoneApp(
    runController: RunController,
    repository: LeaderboardRepository
) {
    val runState by runController.runState.collectAsStateWithLifecycle()
    val profile by repository.profile.collectAsStateWithLifecycle()
    val trips by repository.tripHistory.collectAsStateWithLifecycle()

    var selectedTab by remember { mutableIntStateOf(0) }
    val scope = rememberCoroutineScope()

    val gradeColor = gradeAccent(runState.score, runState.feedback)

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(EcoColors.VoidBlack)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
        ) {
            AnimatedContent(
                targetState = selectedTab,
                transitionSpec = { fadeIn() togetherWith fadeOut() },
                modifier = Modifier.weight(1f),
                label = "screen_switch"
            ) { tab ->
                when (tab) {
                    0 -> {
                        val lastTrip = runState.lastTrip
                        if (runState.status == RunStatus.FINISHED && lastTrip != null) {
                            TripReportScreen(
                                trip = lastTrip,
                                bestScore = profile.bestScore,
                                onDone = { runController.dismissLastTripReport() },
                                onDriveAgain = { runController.startRun(runState.tripType) }
                            )
                        } else {
                            LiveDriveScreen(
                                state = runState,
                                profile = profile,
                                accent = gradeColor,
                                onSelectTripType = { runController.setTripType(it) },
                                onToggleRun = { runController.toggleRun() },
                                onToggleDemo = { runController.setDemoMode(!runState.isDemoMode) },
                                onDismissIntro = {
                                    scope.launch { repository.updateProfile { it.copy(hasSeenIntro = true) } }
                                }
                            )
                        }
                    }
                    1 -> PersonalBestsScreen(
                        trips = trips,
                        profile = profile
                    )
                    2 -> DriverProfileScreen(
                        profile = profile,
                        trips = trips,
                        onSaveProfile = { callsign, carName ->
                            scope.launch {
                                repository.updateProfile {
                                    it.copy(
                                        callsign = callsign.trim().ifBlank { "Driver" },
                                        carName = carName.trim().ifBlank { "Tata Nexon" }
                                    )
                                }
                            }
                        }
                    )
                }
            }

            Box(modifier = Modifier.navigationBarsPadding()) {
                MinimalCapsuleDock(
                    items = listOf(
                        DockItem("Drive", Icons.Outlined.Speed),
                        DockItem("Trips", Icons.Outlined.EmojiEvents),
                        DockItem("Driver", Icons.Outlined.Person)
                    ),
                    selectedIndex = selectedTab,
                    onSelect = { selectedTab = it }
                )
            }
        }
    }
}

private fun gradeAccent(score: Int, feedback: FeedbackEvent = FeedbackEvent.NONE): Color = when {
    feedback == FeedbackEvent.HARSH_BRAKE || feedback == FeedbackEvent.HARD_LAUNCH -> EcoColors.Coral
    score >= 78 -> EcoColors.Mint
    score >= 58 -> EcoColors.Amber
    else -> EcoColors.Coral
}

@Composable
private fun LiveDriveScreen(
    state: LiveRunState,
    profile: DriverProfile,
    accent: Color,
    onSelectTripType: (TripType) -> Unit,
    onToggleRun: () -> Unit,
    onToggleDemo: () -> Unit,
    onDismissIntro: () -> Unit
) {
    val isActive = state.status == RunStatus.ACTIVE

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Header: Brand + explicit mode pill
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                LiveIndicatorDot(color = if (isActive) accent else EcoColors.TextMuted, active = isActive)
                Text(
                    text = "ECODRIVE",
                    fontFamily = EcoFonts.Display,
                    fontWeight = FontWeight.Bold,
                    fontSize = 18.sp,
                    letterSpacing = 1.6.sp,
                    color = EcoColors.TextPrimary
                )
            }
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(20.dp))
                    .background(EcoColors.Surface)
                    .border(1.dp, if (state.isDemoMode) EcoColors.Amber.copy(alpha = 0.5f) else EcoColors.Mint.copy(alpha = 0.5f), RoundedCornerShape(20.dp))
                    .clickable(onClick = onToggleDemo)
                    .padding(horizontal = 12.dp, vertical = 6.dp)
            ) {
                Text(
                    text = if (state.isDemoMode) "SIMULATED DEMO" else "REAL GPS",
                    fontFamily = EcoFonts.Mono,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold,
                    color = if (state.isDemoMode) EcoColors.Amber else EcoColors.Mint
                )
            }
        }

        // First-time plain-English explainer card (dismissible)
        if (!profile.hasSeenIntro && !isActive) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .background(EcoColors.Surface)
                    .border(1.dp, EcoColors.Hairline, RoundedCornerShape(16.dp))
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        "How EcoDrive Works",
                        fontFamily = EcoFonts.Display,
                        fontWeight = FontWeight.Bold,
                        fontSize = 15.sp,
                        color = EcoColors.TextPrimary
                    )
                    Text(
                        "Got it",
                        fontFamily = EcoFonts.Sans,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 12.sp,
                        color = EcoColors.Mint,
                        modifier = Modifier.clickable(onClick = onDismissIntro)
                    )
                }
                Text(
                    "• Every trip starts at 100 (Grade S).\n• Hard braking or sudden launches lower your score.\n• Smooth stops & steady speed keep your grade high.",
                    fontFamily = EcoFonts.Sans,
                    fontSize = 12.sp,
                    lineHeight = 18.sp,
                    color = EcoColors.TextSecondary
                )
            }
        }

        // Trip Type selector (only when idle)
        if (!isActive) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(EcoColors.Surface)
                    .border(1.dp, EcoColors.Hairline, RoundedCornerShape(12.dp))
                    .padding(4.dp)
            ) {
                TripType.entries.forEach { type ->
                    val selected = state.tripType == type
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(9.dp))
                            .background(if (selected) EcoColors.SurfaceElevated else Color.Transparent)
                            .clickable { onSelectTripType(type) }
                            .padding(vertical = 8.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = type.label,
                            fontFamily = EcoFonts.Sans,
                            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
                            fontSize = 12.sp,
                            color = if (selected) EcoColors.TextPrimary else EcoColors.TextMuted
                        )
                    }
                }
            }
        }

        // Core Focal View: 0–100 Score + Grade + Dial
        Column(
            modifier = Modifier.fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            PrecisionEcoDial(
                speedKmh = state.speedKmh,
                ecoBoostPct = state.score.toFloat(),
                comboMultiplier = 1.0f,
                accentColor = accent,
                isActive = isActive,
                size = 228.dp
            )

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text("DRIVE SCORE", style = EcoType.Label, color = EcoColors.TextMuted, fontSize = 10.sp)
                    Text(
                        text = "${state.score}",
                        style = EcoType.TelemetryValue,
                        color = EcoColors.TextPrimary,
                        fontSize = 48.sp
                    )
                }
                VerticalDivider(modifier = Modifier.height(42.dp), color = EcoColors.Hairline)
                Column(horizontalAlignment = Alignment.Start) {
                    Text("GRADE ${state.grade.letter}", style = EcoType.Label, color = accent, fontSize = 12.sp)
                    Text(
                        text = state.grade.caption,
                        fontFamily = EcoFonts.Display,
                        fontWeight = FontWeight.Bold,
                        fontSize = 18.sp,
                        color = EcoColors.TextPrimary
                    )
                }
            }

            // Plain-English live cause -> effect coaching line
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(if (isActive && (state.feedback == FeedbackEvent.HARSH_BRAKE || state.feedback == FeedbackEvent.HARD_LAUNCH)) EcoColors.Coral.copy(alpha = 0.14f) else EcoColors.Surface)
                    .border(
                        1.dp,
                        if (isActive && (state.feedback == FeedbackEvent.HARSH_BRAKE || state.feedback == FeedbackEvent.HARD_LAUNCH)) EcoColors.Coral.copy(alpha = 0.5f) else EcoColors.Hairline,
                        RoundedCornerShape(12.dp)
                    )
                    .padding(horizontal = 14.dp, vertical = 10.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = state.eventMessage,
                    fontFamily = EcoFonts.Sans,
                    fontWeight = FontWeight.Medium,
                    fontSize = 13.sp,
                    color = if (state.feedback == FeedbackEvent.HARSH_BRAKE || state.feedback == FeedbackEvent.HARD_LAUNCH) EcoColors.Coral else EcoColors.TextSecondary,
                    textAlign = TextAlign.Center
                )
            }
        }

        // Clean real-world event counters (no jargon)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(16.dp))
                .background(EcoColors.Surface)
                .border(1.dp, EcoColors.Hairline, RoundedCornerShape(16.dp))
                .padding(vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            TripStatCell("DISTANCE", String.format("%.1f km", state.distanceKm), EcoColors.TextPrimary, Modifier.weight(1f))
            VerticalDivider(modifier = Modifier.height(28.dp), color = EcoColors.Hairline)
            TripStatCell("HARD BRAKES", "${state.harshBrakeCount}", if (state.harshBrakeCount > 0) EcoColors.Coral else EcoColors.Mint, Modifier.weight(1f))
            VerticalDivider(modifier = Modifier.height(28.dp), color = EcoColors.Hairline)
            TripStatCell("TIME", formatDuration(state.durationSec), EcoColors.TextPrimary, Modifier.weight(1f))
        }

        // Smoothness trend chart (clean visual feedback during drive)
        LiveTelemetrySparkline(
            samples = state.recentQualityHistory,
            harshIndices = state.harshEventIndices,
            accentColor = accent
        )

        // Primary CTA
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(54.dp)
                .clip(RoundedCornerShape(27.dp))
                .background(if (isActive) EcoColors.Coral else EcoColors.Mint)
                .clickable(onClick = onToggleRun),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = if (isActive) "End Drive & View Report" else "Start ${state.tripType.label} Drive",
                fontFamily = EcoFonts.Display,
                fontWeight = FontWeight.Bold,
                fontSize = 15.sp,
                color = EcoColors.VoidBlack
            )
        }
    }
}

@Composable
private fun TripReportScreen(
    trip: TripRecord,
    bestScore: Int,
    onDone: () -> Unit,
    onDriveAgain: () -> Unit
) {
    val grade = DriveGrade.fromScore(trip.score)
    val accent = gradeAccent(trip.score)

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 20.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text("Trip Complete", style = EcoType.Label, color = EcoColors.TextMuted, fontSize = 11.sp)
        Text(
            text = "${trip.tripType}${if (trip.isDemo) " (Demo)" else ""}",
            fontFamily = EcoFonts.Display,
            fontWeight = FontWeight.Bold,
            fontSize = 24.sp,
            color = EcoColors.TextPrimary
        )

        // Hero Grade Circle
        Box(
            modifier = Modifier
                .size(144.dp)
                .clip(CircleShape)
                .background(accent.copy(alpha = 0.12f))
                .border(2.dp, accent, CircleShape),
            contentAlignment = Alignment.Center
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    text = grade.letter,
                    fontFamily = EcoFonts.Display,
                    fontWeight = FontWeight.Bold,
                    fontSize = 52.sp,
                    color = accent
                )
                Text(
                    text = "${trip.score} / 100",
                    fontFamily = EcoFonts.Mono,
                    fontWeight = FontWeight.Bold,
                    fontSize = 14.sp,
                    color = EcoColors.TextPrimary
                )
            }
        }

        if (trip.isPersonalBest) {
            StatusTag("NEW PERSONAL BEST", EcoColors.Mint, filled = true)
        }

        // Plain-English Coaching Tip
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(16.dp))
                .background(EcoColors.Surface)
                .border(1.dp, EcoColors.Hairline, RoundedCornerShape(16.dp))
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Text("COACHING TIP", style = EcoType.Label, color = accent, fontSize = 10.sp)
            Text(
                text = trip.coachingTip.ifBlank { "Smooth driving! Keep steady pacing on your next trip." },
                fontFamily = EcoFonts.Sans,
                fontSize = 14.sp,
                lineHeight = 20.sp,
                color = EcoColors.TextPrimary
            )
        }

        // Key Breakdown
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(16.dp))
                .background(EcoColors.Surface)
                .border(1.dp, EcoColors.Hairline, RoundedCornerShape(16.dp))
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            ReportRow("Distance", String.format("%.2f km", trip.distanceKm))
            HorizontalDivider(color = EcoColors.Hairline)
            ReportRow("Duration", formatDuration(trip.durationSec))
            HorizontalDivider(color = EcoColors.Hairline)
            ReportRow("Hard Brakes", "${trip.harshBrakeCount}", if (trip.harshBrakeCount > 0) EcoColors.Coral else EcoColors.Mint)
            HorizontalDivider(color = EcoColors.Hairline)
            ReportRow("Quick Launches", "${trip.hardLaunchCount}", if (trip.hardLaunchCount > 0) EcoColors.Amber else EcoColors.Mint)
            HorizontalDivider(color = EcoColors.Hairline)
            ReportRow("Smoothness / Braking / Pacing", "${trip.smoothnessPct}% / ${trip.brakingPct}% / ${trip.consistencyPct}%")
            HorizontalDivider(color = EcoColors.Hairline)
            ReportRow("Your Best Score", "$bestScore / 100", EcoColors.Mint)
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Box(
                modifier = Modifier
                    .weight(1f)
                    .height(50.dp)
                    .clip(RoundedCornerShape(25.dp))
                    .background(EcoColors.Surface)
                    .border(1.dp, EcoColors.HairlineStrong, RoundedCornerShape(25.dp))
                    .clickable(onClick = onDone),
                contentAlignment = Alignment.Center
            ) {
                Text("Done", fontFamily = EcoFonts.Sans, fontWeight = FontWeight.SemiBold, color = EcoColors.TextPrimary)
            }
            Box(
                modifier = Modifier
                    .weight(1f)
                    .height(50.dp)
                    .clip(RoundedCornerShape(25.dp))
                    .background(EcoColors.Mint)
                    .clickable(onClick = onDriveAgain),
                contentAlignment = Alignment.Center
            ) {
                Text("Drive Again", fontFamily = EcoFonts.Display, fontWeight = FontWeight.Bold, color = EcoColors.VoidBlack)
            }
        }
    }
}

@Composable
private fun ReportRow(label: String, value: String, valueColor: Color = EcoColors.TextPrimary) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(label, fontFamily = EcoFonts.Sans, fontSize = 13.sp, color = EcoColors.TextMuted)
        Text(value, fontFamily = EcoFonts.Mono, fontWeight = FontWeight.SemiBold, fontSize = 13.sp, color = valueColor)
    }
}

@Composable
private fun TripStatCell(label: String, value: String, color: Color, modifier: Modifier = Modifier) {
    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(2.dp)
    ) {
        Text(label, style = EcoType.Label, color = EcoColors.TextMuted, fontSize = 9.sp)
        Text(value, style = EcoType.TelemetryValue, color = color, fontSize = 16.sp)
    }
}

@Composable
private fun PersonalBestsScreen(
    trips: List<TripRecord>,
    profile: DriverProfile
) {
    val avgScore = if (trips.isNotEmpty()) trips.map { it.score }.average().toInt() else 0
    val totalKm = trips.sumOf { it.distanceKm.toDouble() }.toFloat()
    val rankedTrips = remember(trips) { trips.sortedByDescending { it.score } }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 20.dp),
        contentPadding = PaddingValues(top = 12.dp, bottom = 20.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    "My Trips",
                    fontFamily = EcoFonts.Display,
                    fontWeight = FontWeight.Bold,
                    fontSize = 26.sp,
                    color = EcoColors.TextPrimary
                )
                Text(
                    "Your real Personal Bests — no fake bot scores",
                    fontFamily = EcoFonts.Sans,
                    fontSize = 12.sp,
                    color = EcoColors.TextMuted
                )
            }
        }

        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .background(EcoColors.Surface)
                    .border(1.dp, EcoColors.Hairline, RoundedCornerShape(16.dp))
                    .padding(vertical = 14.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                TripStatCell("BEST", if (profile.bestScore > 0) "${profile.bestScore}" else "--", EcoColors.Mint, Modifier.weight(1f))
                VerticalDivider(modifier = Modifier.height(28.dp), color = EcoColors.Hairline)
                TripStatCell("AVERAGE", if (avgScore > 0) "$avgScore" else "--", EcoColors.TextPrimary, Modifier.weight(1f))
                VerticalDivider(modifier = Modifier.height(28.dp), color = EcoColors.Hairline)
                TripStatCell("TOTAL KM", String.format("%.1f", totalKm), EcoColors.TextPrimary, Modifier.weight(1f))
            }
        }

        if (rankedTrips.isEmpty()) {
            item {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(16.dp))
                        .background(EcoColors.Surface)
                        .border(1.dp, EcoColors.Hairline, RoundedCornerShape(16.dp))
                        .padding(24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        "No drives recorded yet",
                        fontFamily = EcoFonts.Display,
                        fontWeight = FontWeight.Bold,
                        fontSize = 16.sp,
                        color = EcoColors.TextPrimary
                    )
                    Text(
                        "Complete a trip on the Drive tab to set your first benchmark. Friends will appear here once cloud sync is enabled.",
                        fontFamily = EcoFonts.Sans,
                        fontSize = 12.sp,
                        color = EcoColors.TextMuted,
                        textAlign = TextAlign.Center
                    )
                }
            }
        } else {
            item {
                Text("BEST DRIVES RANKED", style = EcoType.Label, color = EcoColors.TextMuted, fontSize = 10.sp)
            }
            items(rankedTrips, key = { it.id }) { trip ->
                val accent = gradeAccent(trip.score)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .background(EcoColors.Surface)
                        .border(1.dp, EcoColors.Hairline, RoundedCornerShape(14.dp))
                        .padding(14.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(38.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(accent.copy(alpha = 0.14f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                trip.grade,
                                fontFamily = EcoFonts.Display,
                                fontWeight = FontWeight.Bold,
                                fontSize = 18.sp,
                                color = accent
                            )
                        }
                        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Text(
                                    "${trip.tripType}${if (trip.isDemo) " · Demo" else ""}",
                                    fontFamily = EcoFonts.Sans,
                                    fontWeight = FontWeight.SemiBold,
                                    fontSize = 14.sp,
                                    color = EcoColors.TextPrimary
                                )
                                if (trip.isPersonalBest) StatusTag("PB", EcoColors.Mint)
                            }
                            Text(
                                String.format("%.1f km · %s · %d hard brake(s)", trip.distanceKm, formatDuration(trip.durationSec), trip.harshBrakeCount),
                                fontFamily = EcoFonts.Sans,
                                fontSize = 11.sp,
                                color = EcoColors.TextMuted
                            )
                        }
                    }
                    Text(
                        "${trip.score}",
                        style = EcoType.TelemetryValue,
                        fontSize = 20.sp,
                        color = accent
                    )
                }
            }
        }
    }
}

@Composable
private fun DriverProfileScreen(
    profile: DriverProfile,
    trips: List<TripRecord>,
    onSaveProfile: (String, String) -> Unit
) {
    var callsign by remember(profile.callsign) { mutableStateOf(profile.callsign) }
    var carName by remember(profile.carName) { mutableStateOf(profile.carName) }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 20.dp),
        contentPadding = PaddingValues(top = 12.dp, bottom = 20.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Text(
                "Driver",
                fontFamily = EcoFonts.Display,
                fontWeight = FontWeight.Bold,
                fontSize = 26.sp,
                color = EcoColors.TextPrimary
            )
        }

        item {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(18.dp))
                    .background(EcoColors.Surface)
                    .border(1.dp, EcoColors.Hairline, RoundedCornerShape(18.dp))
                    .padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    AvatarMonogram(name = profile.callsign, tint = EcoColors.Mint, size = 50.dp)
                    Column(Modifier.weight(1f)) {
                        Text(profile.callsign, fontFamily = EcoFonts.Display, fontWeight = FontWeight.Bold, fontSize = 19.sp, color = EcoColors.TextPrimary)
                        Text(profile.carName, fontFamily = EcoFonts.Sans, fontSize = 12.sp, color = EcoColors.TextMuted)
                    }
                    StatusTag("CREW: SOLO", EcoColors.TextSecondary)
                }

                Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    TripStatCell("BEST", if (profile.bestScore > 0) "${profile.bestScore}" else "--", EcoColors.Mint, Modifier.weight(1f))
                    VerticalDivider(modifier = Modifier.height(26.dp), color = EcoColors.Hairline)
                    TripStatCell("TRIPS", "${trips.size}", EcoColors.TextPrimary, Modifier.weight(1f))
                    VerticalDivider(modifier = Modifier.height(26.dp), color = EcoColors.Hairline)
                    TripStatCell("SENSORS", "GPS+IMU", EcoColors.TextSecondary, Modifier.weight(1f))
                }
            }
        }

        item {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .background(EcoColors.Surface)
                    .border(1.dp, EcoColors.Hairline, RoundedCornerShape(16.dp))
                    .padding(horizontal = 16.dp, vertical = 10.dp)
            ) {
                MinimalInputRow("YOUR NAME", callsign, { callsign = it })
                HorizontalDivider(color = EcoColors.Hairline)
                MinimalInputRow("CAR MODEL", carName, { carName = it })
                Spacer(Modifier.height(8.dp))
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(42.dp)
                        .clip(RoundedCornerShape(21.dp))
                        .background(EcoColors.SurfaceElevated)
                        .border(1.dp, EcoColors.HairlineStrong, RoundedCornerShape(21.dp))
                        .clickable { onSaveProfile(callsign, carName) },
                    contentAlignment = Alignment.Center
                ) {
                    Text("Save", fontFamily = EcoFonts.Sans, fontWeight = FontWeight.SemiBold, fontSize = 13.sp, color = EcoColors.TextPrimary)
                }
                Spacer(Modifier.height(6.dp))
            }
        }
    }
}

private fun formatDuration(seconds: Int): String {
    val mins = seconds / 60
    val secs = seconds % 60
    return "%d:%02d".format(mins, secs)
}
