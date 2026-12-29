package com.ecodrive.app.ui

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.EmojiEvents
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.Speed
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.LinearProgressIndicator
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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.ecodrive.app.data.LeaderboardRepository
import com.ecodrive.app.model.DriverProfile
import com.ecodrive.app.model.FeedbackEvent
import com.ecodrive.app.model.LeaderboardEntry
import com.ecodrive.app.model.LeaderboardFilter
import com.ecodrive.app.model.LiveRunState
import com.ecodrive.app.model.RunStatus
import com.ecodrive.app.model.TripRecord
import com.ecodrive.app.service.RunController
import com.ecodrive.app.ui.components.AvatarMonogram
import com.ecodrive.app.ui.components.DockItem
import com.ecodrive.app.ui.components.GhostChaseStrip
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
    val leaderboard by repository.leaderboard.collectAsStateWithLifecycle()
    val trips by repository.tripHistory.collectAsStateWithLifecycle()

    var selectedTab by remember { mutableIntStateOf(0) }
    val scope = rememberCoroutineScope()

    val signalAccent = when (runState.feedback) {
        FeedbackEvent.HARSH_BRAKE, FeedbackEvent.HARD_LAUNCH -> EcoColors.Coral
        FeedbackEvent.NONE, FeedbackEvent.GREEN_WAVE, FeedbackEvent.GENTLE_BRAKE, FeedbackEvent.BOOST_READY -> EcoColors.Mint
    }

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
                    0 -> LiveDriveScreen(
                        state = runState,
                        accent = signalAccent,
                        onToggleRun = { runController.toggleRun() },
                        onToggleDemo = { runController.setDemoMode(!runState.isDemoMode) }
                    )
                    1 -> LeaderboardScreen(
                        entries = leaderboard,
                        targetRivalId = profile.targetRivalId,
                        onSelectTarget = { runController.setTargetRival(it) }
                    )
                    2 -> DriverProfileScreen(
                        profile = profile,
                        trips = trips,
                        onSaveProfile = { callsign, carName ->
                            scope.launch {
                                repository.updateProfile {
                                    it.copy(
                                        callsign = callsign.trim().ifBlank { "PLAYER_1" },
                                        carName = carName.trim().ifBlank { "Daily Commuter" }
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
                        DockItem("Board", Icons.Outlined.EmojiEvents),
                        DockItem("Driver", Icons.Outlined.Person)
                    ),
                    selectedIndex = selectedTab,
                    onSelect = { selectedTab = it }
                )
            }
        }
    }
}

@Composable
private fun LiveDriveScreen(
    state: LiveRunState,
    accent: Color,
    onToggleRun: () -> Unit,
    onToggleDemo: () -> Unit
) {
    val isActive = state.status == RunStatus.ACTIVE

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Ultra-clean header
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
                    letterSpacing = 1.8.sp,
                    color = EcoColors.TextPrimary
                )
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(20.dp))
                        .background(EcoColors.Surface)
                        .border(1.dp, EcoColors.Hairline, RoundedCornerShape(20.dp))
                        .clickable(onClick = onToggleDemo)
                        .padding(horizontal = 12.dp, vertical = 6.dp)
                ) {
                    Text(
                        text = if (state.isDemoMode) "DEMO" else "GPS",
                        fontFamily = EcoFonts.Mono,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        color = if (state.isDemoMode) EcoColors.Mint else EcoColors.TextSecondary
                    )
                }
                Text(
                    text = "#${state.currentRank}",
                    fontFamily = EcoFonts.Mono,
                    fontWeight = FontWeight.Bold,
                    fontSize = 16.sp,
                    color = if (state.currentRank <= 3) EcoColors.Mint else EcoColors.TextPrimary
                )
            }
        }

        // Hero Dial + Score Stack
        Column(
            modifier = Modifier.fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            PrecisionEcoDial(
                speedKmh = state.speedKmh,
                ecoBoostPct = state.ecoBoostPct,
                comboMultiplier = state.comboMultiplier,
                accentColor = accent,
                isActive = isActive,
                size = 232.dp
            )

            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text("ECO SCORE", style = EcoType.Label, color = EcoColors.TextMuted, fontSize = 10.sp)
                Text(
                    text = "%,d".format(state.score),
                    style = EcoType.TelemetryValue,
                    color = EcoColors.TextPrimary,
                    fontSize = 44.sp
                )
            }

            AnimatedVisibility(visible = state.feedback != FeedbackEvent.NONE) {
                StatusTag(text = state.feedback.label, color = accent, filled = true)
            }
        }

        // Clean hairline-divided inline metric strip (no nested heavy boxes)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(16.dp))
                .background(EcoColors.Surface)
                .border(1.dp, EcoColors.Hairline, RoundedCornerShape(16.dp))
                .padding(vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            InlineMetric("SMOOTH", "${state.smoothnessPct}%", Modifier.weight(1f))
            VerticalDivider(modifier = Modifier.height(28.dp), color = EcoColors.Hairline)
            InlineMetric("BRAKE", "${state.brakingPct}%", Modifier.weight(1f))
            VerticalDivider(modifier = Modifier.height(28.dp), color = EcoColors.Hairline)
            InlineMetric("STEADY", "${state.consistencyPct}%", Modifier.weight(1f))
        }

        // Live rolling Smoothness curve chart
        LiveTelemetrySparkline(
            samples = state.recentQualityHistory,
            harshIndices = state.harshEventIndices,
            accentColor = accent
        )

        // Ghost Chase hairline split bar
        GhostChaseStrip(
            playerScore = state.score,
            targetCallsign = state.targetRivalCallsign,
            targetScore = state.targetRivalScore,
            accentColor = accent
        )

        // Sector Split + EV Regen Telemetry Strip
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(16.dp))
                .background(EcoColors.Surface)
                .border(1.dp, EcoColors.Hairline, RoundedCornerShape(16.dp))
                .padding(horizontal = 16.dp, vertical = 12.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text("SECTOR", style = EcoType.Label, color = EcoColors.TextMuted, fontSize = 9.sp)
                Text(
                    "${state.currentSector}/${state.totalSectors}",
                    style = EcoType.TelemetryValue,
                    color = EcoColors.TextPrimary,
                    fontSize = 15.sp
                )
            }
            Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text("GHOST SPLIT", style = EcoType.Label, color = EcoColors.TextMuted, fontSize = 9.sp)
                val delta = state.sectorDeltaPts
                Text(
                    text = if (delta >= 0) "+$delta" else "$delta",
                    style = EcoType.TelemetryValue,
                    color = if (delta >= 0) EcoColors.Mint else EcoColors.Amber,
                    fontSize = 15.sp
                )
            }
            Column(horizontalAlignment = Alignment.End, verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text("OBD / SOC", style = EcoType.Label, color = EcoColors.TextMuted, fontSize = 9.sp)
                val socText = state.obdBatterySocPct?.let { "${it.toInt()}%" } ?: "--"
                val regenText = state.obdRegenKw?.let { if (it > 0f) " +${it.toInt()}kW" else "" } ?: ""
                Text(
                    text = "$socText$regenText",
                    style = EcoType.TelemetryValue,
                    color = EcoColors.TextSecondary,
                    fontSize = 15.sp
                )
            }
        }

        // Primary Tactile Pill CTA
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
                text = if (isActive) "End Drive" else "Start Drive",
                fontFamily = EcoFonts.Display,
                fontWeight = FontWeight.Bold,
                fontSize = 15.sp,
                color = EcoColors.VoidBlack,
                letterSpacing = 0.4.sp
            )
        }
    }
}

@Composable
private fun InlineMetric(label: String, value: String, modifier: Modifier = Modifier) {
    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(2.dp)
    ) {
        Text(label, style = EcoType.Label, color = EcoColors.TextMuted, fontSize = 9.sp)
        Text(
            value,
            style = EcoType.TelemetryValue,
            color = EcoColors.TextPrimary,
            fontSize = 18.sp
        )
    }
}

@Composable
private fun LeaderboardScreen(
    entries: List<LeaderboardEntry>,
    targetRivalId: String,
    onSelectTarget: (String) -> Unit
) {
    var filter by remember { mutableStateOf(LeaderboardFilter.ALL) }
    val filtered = remember(entries, filter) {
        val base = when (filter) {
            LeaderboardFilter.ALL -> entries
            LeaderboardFilter.FRIENDS -> entries.filter { it.isFriend || it.isPlayer }
            LeaderboardFilter.GHOSTS -> entries.filter { it.isGhost || it.isPlayer }
        }
        base.sortedByDescending { it.bestScore }.mapIndexed { idx, e -> e.copy(rank = idx + 1) }
    }
    val leaderScore = filtered.firstOrNull()?.bestScore ?: 0
    val top3 = filtered.take(3)

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 20.dp),
        contentPadding = PaddingValues(top = 12.dp, bottom = 20.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Bottom
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        "Leaderboard",
                        fontFamily = EcoFonts.Display,
                        fontWeight = FontWeight.Bold,
                        fontSize = 26.sp,
                        color = EcoColors.TextPrimary
                    )
                    Text(
                        "Tap any driver to set your chase target",
                        fontFamily = EcoFonts.Sans,
                        fontSize = 12.sp,
                        color = EcoColors.TextMuted
                    )
                }
                Text(
                    "S01",
                    fontFamily = EcoFonts.Mono,
                    fontWeight = FontWeight.Bold,
                    fontSize = 12.sp,
                    color = EcoColors.Mint
                )
            }
        }

        // Clean segmented control
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(EcoColors.Surface)
                    .border(1.dp, EcoColors.Hairline, RoundedCornerShape(12.dp))
                    .padding(4.dp)
            ) {
                LeaderboardFilter.entries.forEach { f ->
                    val selected = filter == f
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(9.dp))
                            .background(if (selected) EcoColors.SurfaceElevated else Color.Transparent)
                            .clickable { filter = f }
                            .padding(vertical = 8.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = f.label.lowercase().replaceFirstChar { it.uppercase() },
                            fontFamily = EcoFonts.Sans,
                            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
                            fontSize = 12.sp,
                            color = if (selected) EcoColors.TextPrimary else EcoColors.TextMuted
                        )
                    }
                }
            }
        }

        // Refined Top-3 Podium Strip
        if (top3.size >= 3) {
            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(16.dp))
                        .background(EcoColors.Surface)
                        .border(1.dp, EcoColors.Hairline, RoundedCornerShape(16.dp))
                        .padding(vertical = 16.dp, horizontal = 8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    PodiumColumn(top3[1], EcoColors.Silver, targetRivalId == top3[1].id, Modifier.weight(1f)) {
                        if (!top3[1].isPlayer) onSelectTarget(top3[1].id)
                    }
                    PodiumColumn(top3[0], EcoColors.Gold, targetRivalId == top3[0].id, Modifier.weight(1.1f), isLeader = true) {
                        if (!top3[0].isPlayer) onSelectTarget(top3[0].id)
                    }
                    PodiumColumn(top3[2], EcoColors.Bronze, targetRivalId == top3[2].id, Modifier.weight(1f)) {
                        if (!top3[2].isPlayer) onSelectTarget(top3[2].id)
                    }
                }
            }
        }

        // Hairline-divided editorial rows
        item {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .background(EcoColors.Surface)
                    .border(1.dp, EcoColors.Hairline, RoundedCornerShape(16.dp))
            ) {
                filtered.forEachIndexed { idx, entry ->
                    val isTarget = entry.id == targetRivalId && !entry.isPlayer
                    val tint = when {
                        entry.isPlayer -> EcoColors.Mint
                        isTarget -> EcoColors.Amber
                        entry.rank == 1 -> EcoColors.Gold
                        else -> EcoColors.TextSecondary
                    }
                    val gap = leaderScore - entry.bestScore
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(if (entry.isPlayer) EcoColors.MintSoft else Color.Transparent)
                            .clickable(enabled = !entry.isPlayer) { onSelectTarget(entry.id) }
                            .padding(horizontal = 14.dp, vertical = 13.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "%02d".format(entry.rank),
                            fontFamily = EcoFonts.Mono,
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 12.sp,
                            color = if (entry.rank <= 3) tint else EcoColors.TextMuted,
                            modifier = Modifier.width(26.dp)
                        )
                        AvatarMonogram(name = entry.callsign, tint = tint, size = 34.dp)
                        Spacer(Modifier.width(12.dp))
                        Column(Modifier.weight(1f)) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Text(
                                    text = entry.callsign,
                                    fontFamily = EcoFonts.Sans,
                                    fontWeight = FontWeight.SemiBold,
                                    fontSize = 14.sp,
                                    color = EcoColors.TextPrimary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                if (entry.isPlayer) StatusTag("YOU", EcoColors.Mint)
                                else if (isTarget) StatusTag("TARGET", EcoColors.Amber)
                            }
                            Text(
                                text = "${entry.carName} · ${entry.smoothnessPct}% smooth",
                                fontFamily = EcoFonts.Sans,
                                fontSize = 11.sp,
                                color = EcoColors.TextMuted
                            )
                        }
                        Column(horizontalAlignment = Alignment.End) {
                            Text(
                                text = "%,d".format(entry.bestScore),
                                style = EcoType.TelemetryValue,
                                fontSize = 15.sp,
                                color = EcoColors.TextPrimary
                            )
                            Text(
                                text = if (gap == 0) "LEADER" else "-%,d".format(gap),
                                fontFamily = EcoFonts.Mono,
                                fontSize = 10.sp,
                                color = if (gap == 0) EcoColors.Mint else EcoColors.TextMuted
                            )
                        }
                    }
                    if (idx < filtered.lastIndex) {
                        HorizontalDivider(
                            color = EcoColors.Hairline,
                            modifier = Modifier.padding(horizontal = 14.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun PodiumColumn(
    entry: LeaderboardEntry,
    medal: Color,
    isTarget: Boolean,
    modifier: Modifier = Modifier,
    isLeader: Boolean = false,
    onClick: () -> Unit
) {
    Column(
        modifier = modifier
            .clickable(enabled = !entry.isPlayer, onClick = onClick)
            .padding(horizontal = 4.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Box(
            modifier = Modifier
                .size(6.dp)
                .clip(CircleShape)
                .background(if (isTarget) EcoColors.Amber else medal)
        )
        AvatarMonogram(
            name = entry.callsign,
            tint = if (isTarget) EcoColors.Amber else medal,
            size = if (isLeader) 52.dp else 42.dp
        )
        Text(
            text = entry.callsign,
            fontFamily = EcoFonts.Sans,
            fontWeight = FontWeight.SemiBold,
            fontSize = 12.sp,
            color = EcoColors.TextPrimary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Text(
            text = "%,d".format(entry.bestScore),
            fontFamily = EcoFonts.Mono,
            fontWeight = FontWeight.Bold,
            fontSize = if (isLeader) 14.sp else 12.sp,
            color = medal
        )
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

    val level = (profile.totalXp / 1000L).toInt() + 1
    val xpInLevel = (profile.totalXp % 1000L) / 1000f
    val tier = when {
        profile.bestScore >= 9000 -> "APEX"
        profile.bestScore >= 6500 -> "ACE"
        profile.bestScore >= 3500 -> "CRUISER"
        else -> "ROOKIE"
    }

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

        // Minimalist Driver Pass card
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
                        Text(
                            profile.callsign,
                            fontFamily = EcoFonts.Display,
                            fontWeight = FontWeight.Bold,
                            fontSize = 19.sp,
                            color = EcoColors.TextPrimary
                        )
                        Text(
                            profile.carName,
                            fontFamily = EcoFonts.Sans,
                            fontSize = 12.sp,
                            color = EcoColors.TextMuted
                        )
                    }
                    StatusTag(tier, EcoColors.Mint)
                }

                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text("LEVEL $level", style = EcoType.Label, color = EcoColors.TextMuted, fontSize = 10.sp)
                        Text(
                            "${profile.totalXp} XP",
                            fontFamily = EcoFonts.Mono,
                            fontSize = 11.sp,
                            color = EcoColors.TextSecondary
                        )
                    }
                    LinearProgressIndicator(
                        progress = { xpInLevel.coerceIn(0f, 1f) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(4.dp)
                            .clip(RoundedCornerShape(2.dp)),
                        color = EcoColors.Mint,
                        trackColor = EcoColors.HairlineStrong
                    )
                }

                Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    InlineMetric("BEST", "%,d".format(profile.bestScore), Modifier.weight(1f))
                    VerticalDivider(modifier = Modifier.height(26.dp), color = EcoColors.Hairline)
                    InlineMetric("DRIVES", "${profile.totalRuns}", Modifier.weight(1f))
                    VerticalDivider(modifier = Modifier.height(26.dp), color = EcoColors.Hairline)
                    InlineMetric("LEVEL", "$level", Modifier.weight(1f))
                }
            }
        }

        // Minimal Garage Editor
        item {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .background(EcoColors.Surface)
                    .border(1.dp, EcoColors.Hairline, RoundedCornerShape(16.dp))
                    .padding(horizontal = 16.dp, vertical = 10.dp)
            ) {
                MinimalInputRow("CALLSIGN", callsign, { callsign = it })
                HorizontalDivider(color = EcoColors.Hairline)
                MinimalInputRow("VEHICLE", carName, { carName = it })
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
                    Text(
                        "Save Changes",
                        fontFamily = EcoFonts.Sans,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 13.sp,
                        color = EcoColors.TextPrimary
                    )
                }
                Spacer(Modifier.height(6.dp))
            }
        }

        item {
            Text("RECENT DRIVES", style = EcoType.Label, color = EcoColors.TextMuted, fontSize = 10.sp)
        }

        if (trips.isEmpty()) {
            item {
                Text(
                    "No drives yet. Start a Demo Drive to populate your log.",
                    fontFamily = EcoFonts.Sans,
                    fontSize = 13.sp,
                    color = EcoColors.TextMuted
                )
            }
        } else {
            item {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(16.dp))
                        .background(EcoColors.Surface)
                        .border(1.dp, EcoColors.Hairline, RoundedCornerShape(16.dp))
                ) {
                    trips.forEachIndexed { idx, trip ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 13.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Text(
                                        "%,d pts".format(trip.score),
                                        style = EcoType.TelemetryValue,
                                        fontSize = 15.sp,
                                        color = EcoColors.TextPrimary
                                    )
                                    if (trip.isPersonalBest) StatusTag("PB", EcoColors.Mint)
                                }
                                Text(
                                    String.format("#%d · %.2f km · %d%% smooth", trip.finalRank, trip.distanceKm, trip.smoothnessPct),
                                    fontFamily = EcoFonts.Sans,
                                    fontSize = 11.sp,
                                    color = EcoColors.TextMuted
                                )
                            }
                            Text(
                                "+${trip.xpEarned} XP",
                                fontFamily = EcoFonts.Mono,
                                fontWeight = FontWeight.SemiBold,
                                fontSize = 12.sp,
                                color = EcoColors.Mint
                            )
                        }
                        if (idx < trips.lastIndex) {
                            HorizontalDivider(
                                color = EcoColors.Hairline,
                                modifier = Modifier.padding(horizontal = 14.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}
