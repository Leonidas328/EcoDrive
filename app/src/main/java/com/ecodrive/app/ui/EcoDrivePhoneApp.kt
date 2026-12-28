package com.ecodrive.app.ui

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.Flag
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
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
import androidx.compose.ui.graphics.Brush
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
import com.ecodrive.app.ui.components.AmbientCockpitBackground
import com.ecodrive.app.ui.components.DockItem
import com.ecodrive.app.ui.components.EcoTachometerGauge
import com.ecodrive.app.ui.components.FloatingGlassDock
import com.ecodrive.app.ui.components.GhostChaseRibbon
import com.ecodrive.app.ui.components.LivePulseDot
import com.ecodrive.app.ui.components.SegmentedTelemetryCard
import com.ecodrive.app.ui.components.SkewedBadge
import com.ecodrive.app.ui.components.SlantedPillShape
import com.ecodrive.app.ui.theme.EcoColors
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

    val dynamicAccent = when (runState.feedback) {
        FeedbackEvent.HARSH_BRAKE, FeedbackEvent.HARD_LAUNCH -> EcoColors.Coral
        FeedbackEvent.BOOST_READY -> EcoColors.Emerald
        else -> if (runState.ecoBoostPct >= 75f) EcoColors.Emerald else EcoColors.Cyan
    }

    Box(modifier = Modifier.fillMaxSize()) {
        // Shared animated NFS horizon grid background
        AmbientCockpitBackground(
            accentColor = if (selectedTab == 0) dynamicAccent else EcoColors.Cyan,
            isActive = runState.status == RunStatus.ACTIVE
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
        ) {
            AnimatedContent(
                targetState = selectedTab,
                transitionSpec = { fadeIn() togetherWith fadeOut() },
                modifier = Modifier.weight(1f),
                label = "tab_content"
            ) { tab ->
                when (tab) {
                    0 -> LiveHudTab(
                        state = runState,
                        accent = dynamicAccent,
                        onToggleRun = { runController.toggleRun() },
                        onToggleDemo = { runController.setDemoMode(it) }
                    )
                    1 -> LeaderboardTab(
                        entries = leaderboard,
                        targetRivalId = profile.targetRivalId,
                        onSelectTarget = { runController.setTargetRival(it) }
                    )
                    2 -> ProfileTab(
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

            // Floating glass bottom dock
            Box(modifier = Modifier.navigationBarsPadding()) {
                FloatingGlassDock(
                    items = listOf(
                        DockItem("LIVE HUD", Icons.Default.Speed),
                        DockItem("BOARD", Icons.Default.EmojiEvents),
                        DockItem("DRIVER", Icons.Default.Person)
                    ),
                    selectedIndex = selectedTab,
                    onSelect = { selectedTab = it }
                )
            }
        }
    }
}

@Composable
private fun LiveHudTab(
    state: LiveRunState,
    accent: Color,
    onToggleRun: () -> Unit,
    onToggleDemo: (Boolean) -> Unit
) {
    val isActive = state.status == RunStatus.ACTIVE
    val scroll = rememberScrollState()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(scroll)
            .padding(horizontal = 16.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Cockpit Header
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    LivePulseDot(
                        color = if (isActive) accent else EcoColors.TextMuted,
                        active = isActive
                    )
                    Text(
                        text = "ECODRIVE",
                        color = EcoColors.TextPrimary,
                        fontSize = 21.sp,
                        fontWeight = FontWeight.Black,
                        letterSpacing = 3.sp
                    )
                    if (state.isDemoMode) {
                        SkewedBadge("DEMO", EcoColors.Cyan)
                    }
                }
                Text(
                    text = when {
                        isActive && state.isDemoMode -> "SIMULATED TELEMETRY  •  ANDROID AUTO READY"
                        isActive -> "LIVE GPS & ACCEL TELEMETRY"
                        state.status == RunStatus.FINISHED -> "RUN COMPLETE  •  SAVED TO BOARD"
                        else -> "STANDBY  •  TAP START TO RACE"
                    },
                    style = EcoType.LabelTrack,
                    color = EcoColors.TextMuted,
                    fontSize = 9.sp
                )
            }

            // Slanted Rank Plate
            Box(
                modifier = Modifier
                    .clip(SlantedPillShape)
                    .background(EcoColors.SurfaceElevated)
                    .border(
                        1.5.dp,
                        if (state.currentRank <= 3) EcoColors.Emerald else EcoColors.Cyan,
                        SlantedPillShape
                    )
                    .padding(horizontal = 16.dp, vertical = 8.dp)
            ) {
                Row(verticalAlignment = Alignment.Bottom, horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = "#${state.currentRank}",
                        style = EcoType.DisplayNumeric,
                        color = if (state.currentRank <= 3) EcoColors.Emerald else EcoColors.TextPrimary,
                        fontSize = 22.sp
                    )
                    Text(
                        text = "/${state.totalDrivers}",
                        color = EcoColors.TextMuted,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(bottom = 3.dp)
                    )
                }
            }
        }

        // Hero Score Strip + Tachometer Centerpiece
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 4.dp),
            contentAlignment = Alignment.Center
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                EcoTachometerGauge(
                    speedKmh = state.speedKmh,
                    ecoBoostPct = state.ecoBoostPct,
                    comboMultiplier = state.comboMultiplier,
                    accentColor = accent,
                    isActive = isActive,
                    size = 248.dp
                )

                // Big Tabular Score directly under the dial
                Text(
                    text = "ECO SCORE",
                    style = EcoType.LabelTrack,
                    color = EcoColors.TextMuted
                )
                Text(
                    text = "%,d".format(state.score),
                    style = EcoType.DisplayNumeric,
                    color = EcoColors.TextPrimary,
                    fontSize = 48.sp
                )

                // Animated live event banner
                AnimatedVisibility(
                    visible = state.feedback != FeedbackEvent.NONE,
                    enter = fadeIn() + slideInVertically { it / 2 },
                    exit = fadeOut() + slideOutVertically { -it / 2 }
                ) {
                    SkewedBadge(
                        text = state.feedback.label,
                        color = accent,
                        filled = true,
                        modifier = Modifier.padding(top = 4.dp)
                    )
                }
            }
        }

        // Ghost Chase Head-to-Head Ribbon
        GhostChaseRibbon(
            playerScore = state.score,
            targetCallsign = state.targetRivalCallsign,
            targetScore = state.targetRivalScore,
            accentColor = accent
        )

        // 3-up GT3 Segmented Telemetry Bars
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            SegmentedTelemetryCard("SMOOTH", state.smoothnessPct, EcoColors.Cyan, Modifier.weight(1f))
            SegmentedTelemetryCard("BRAKE", state.brakingPct, EcoColors.Emerald, Modifier.weight(1f))
            SegmentedTelemetryCard("STEADY", state.consistencyPct, EcoColors.Amber, Modifier.weight(1f))
        }

        // Compact Demo Mode Toggle Strip
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(14.dp))
                .background(EcoColors.SurfaceGlass)
                .border(1.dp, EcoColors.Border, RoundedCornerShape(14.dp))
                .padding(horizontal = 14.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(Modifier.weight(1f)) {
                Text(
                    "DHU / Demo Simulator",
                    color = EcoColors.TextPrimary,
                    fontWeight = FontWeight.Bold,
                    fontSize = 13.sp
                )
                Text(
                    "Simulated driving physics synced to car screen",
                    color = EcoColors.TextMuted,
                    fontSize = 11.sp
                )
            }
            Switch(
                checked = state.isDemoMode,
                onCheckedChange = onToggleDemo,
                colors = SwitchDefaults.colors(
                    checkedThumbColor = EcoColors.VoidBlack,
                    checkedTrackColor = EcoColors.Cyan,
                    uncheckedTrackColor = EcoColors.SurfaceElevated
                )
            )
        }

        // Primary Start / Finish Ignition Trigger
        val ctaBrush = if (isActive) {
            Brush.horizontalGradient(listOf(EcoColors.Coral, Color(0xFFFF6E40)))
        } else {
            Brush.horizontalGradient(listOf(EcoColors.Cyan, EcoColors.Emerald))
        }
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(56.dp)
                .clip(SlantedPillShape)
                .background(ctaBrush)
                .clickable(onClick = onToggleRun),
            contentAlignment = Alignment.Center
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = if (isActive) Icons.Default.Stop else Icons.Default.PlayArrow,
                    contentDescription = null,
                    tint = EcoColors.VoidBlack,
                    modifier = Modifier.size(22.dp)
                )
                Text(
                    text = if (isActive) "FINISH RUN & SAVE SCORE" else "IGNITE ECO RUN",
                    color = EcoColors.VoidBlack,
                    fontWeight = FontWeight.Black,
                    fontSize = 14.sp,
                    letterSpacing = 1.6.sp
                )
            }
        }
    }
}

@Composable
private fun LeaderboardTab(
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
            .padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
        contentPadding = PaddingValues(top = 12.dp, bottom = 16.dp)
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Bottom
            ) {
                Column {
                    Text(
                        "IRL LEADERBOARD",
                        color = EcoColors.TextPrimary,
                        fontSize = 21.sp,
                        fontWeight = FontWeight.Black,
                        letterSpacing = 2.sp
                    )
                    Text(
                        "Tap any rival to lock your Ghost Chase target",
                        color = EcoColors.TextMuted,
                        fontSize = 11.sp
                    )
                }
                SkewedBadge("SEASON 01", EcoColors.Cyan)
            }
        }

        // Skewed Filter Selector Strip
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                LeaderboardFilter.entries.forEach { f ->
                    val selected = filter == f
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .clip(SlantedPillShape)
                            .background(
                                if (selected) EcoColors.Cyan else EcoColors.SurfaceGlass
                            )
                            .border(
                                1.dp,
                                if (selected) EcoColors.Cyan else EcoColors.Border,
                                SlantedPillShape
                            )
                            .clickable { filter = f }
                            .padding(vertical = 9.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = f.label,
                            color = if (selected) EcoColors.VoidBlack else EcoColors.TextMuted,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Black,
                            letterSpacing = 1.2.sp
                        )
                    }
                }
            }
        }

        // Stepped Racing Podium Hero
        if (top3.size >= 3) {
            item {
                PodiumHero(
                    first = top3[0],
                    second = top3[1],
                    third = top3[2],
                    targetRivalId = targetRivalId,
                    onSelectTarget = onSelectTarget
                )
            }
        }

        // Full Ranked Rows
        items(filtered, key = { it.id }) { entry ->
            val isTarget = entry.id == targetRivalId && !entry.isPlayer
            val borderColor = when {
                entry.isPlayer -> EcoColors.Emerald
                isTarget -> EcoColors.Amber
                entry.rank == 1 -> EcoColors.Gold
                entry.rank == 2 -> EcoColors.Silver
                entry.rank == 3 -> EcoColors.Bronze
                else -> EcoColors.Border
            }
            val gap = leaderScore - entry.bestScore
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .background(if (entry.isPlayer) EcoColors.SurfaceElevated else EcoColors.SurfaceGlass)
                    .border(1.2.dp, borderColor.copy(alpha = if (entry.rank <= 3 || entry.isPlayer || isTarget) 0.9f else 0.5f), RoundedCornerShape(16.dp))
                    .clickable(enabled = !entry.isPlayer) { onSelectTarget(entry.id) }
                    .padding(12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(38.dp)
                        .clip(SlantedPillShape)
                        .background(borderColor.copy(alpha = 0.16f)),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        "#${entry.rank}",
                        style = EcoType.DisplayNumeric,
                        color = if (entry.rank <= 3) borderColor else EcoColors.TextSecondary,
                        fontSize = 15.sp
                    )
                }
                Spacer(Modifier.width(12.dp))
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            entry.callsign,
                            color = EcoColors.TextPrimary,
                            fontWeight = FontWeight.Black,
                            fontSize = 14.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        if (entry.isPlayer) SkewedBadge("YOU", EcoColors.Emerald, filled = true)
                        else if (isTarget) SkewedBadge("TARGET", EcoColors.Amber)
                        else if (entry.isGhost) SkewedBadge("GHOST", EcoColors.Cyan)
                    }
                    Text(
                        "${entry.carName}  •  Smooth ${entry.smoothnessPct}%  •  Brake ${entry.brakingPct}%",
                        color = EcoColors.TextMuted,
                        fontSize = 11.sp
                    )
                    LinearProgressIndicator(
                        progress = { (entry.smoothnessPct / 100f).coerceIn(0f, 1f) },
                        modifier = Modifier
                            .fillMaxWidth(0.72f)
                            .height(4.dp)
                            .clip(RoundedCornerShape(2.dp)),
                        color = borderColor,
                        trackColor = EcoColors.VoidBlack
                    )
                }
                Column(horizontalAlignment = Alignment.End) {
                    Text(
                        "%,d".format(entry.bestScore),
                        style = EcoType.DisplayNumeric,
                        color = EcoColors.TextPrimary,
                        fontSize = 17.sp
                    )
                    Text(
                        if (gap == 0) "LEADER" else "-$gap",
                        color = if (gap == 0) EcoColors.Emerald else EcoColors.TextMuted,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Black
                    )
                }
            }
        }
    }
}

@Composable
private fun PodiumHero(
    first: LeaderboardEntry,
    second: LeaderboardEntry,
    third: LeaderboardEntry,
    targetRivalId: String,
    onSelectTarget: (String) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 6.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.Bottom
    ) {
        PodiumSlot(second, EcoColors.Silver, 118.dp, targetRivalId == second.id, Modifier.weight(1f)) {
            if (!second.isPlayer) onSelectTarget(second.id)
        }
        PodiumSlot(first, EcoColors.Gold, 146.dp, targetRivalId == first.id, Modifier.weight(1.1f)) {
            if (!first.isPlayer) onSelectTarget(first.id)
        }
        PodiumSlot(third, EcoColors.Bronze, 108.dp, targetRivalId == third.id, Modifier.weight(1f)) {
            if (!third.isPlayer) onSelectTarget(third.id)
        }
    }
}

@Composable
private fun PodiumSlot(
    entry: LeaderboardEntry,
    medalColor: Color,
    height: androidx.compose.ui.unit.Dp,
    isTarget: Boolean,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Column(
        modifier = modifier
            .height(height)
            .clip(RoundedCornerShape(topStart = 18.dp, topEnd = 18.dp, bottomStart = 10.dp, bottomEnd = 10.dp))
            .background(
                Brush.verticalGradient(listOf(medalColor.copy(alpha = 0.22f), EcoColors.SurfaceGlass))
            )
            .border(
                width = if (isTarget) 2.dp else 1.dp,
                color = if (isTarget) EcoColors.Amber else medalColor.copy(alpha = 0.7f),
                shape = RoundedCornerShape(topStart = 18.dp, topEnd = 18.dp, bottomStart = 10.dp, bottomEnd = 10.dp)
            )
            .clickable(enabled = !entry.isPlayer, onClick = onClick)
            .padding(10.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.SpaceBetween
    ) {
        Text(
            "#${entry.rank}",
            style = EcoType.DisplayNumeric,
            color = medalColor,
            fontSize = if (entry.rank == 1) 24.sp else 18.sp
        )
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                entry.callsign,
                color = EcoColors.TextPrimary,
                fontWeight = FontWeight.Black,
                fontSize = 12.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                "%,d".format(entry.bestScore),
                style = EcoType.DisplayNumeric,
                color = medalColor,
                fontSize = 14.sp
            )
        }
    }
}

@Composable
private fun ProfileTab(
    profile: DriverProfile,
    trips: List<TripRecord>,
    onSaveProfile: (String, String) -> Unit
) {
    var callsign by remember(profile.callsign) { mutableStateOf(profile.callsign) }
    var carName by remember(profile.carName) { mutableStateOf(profile.carName) }

    val level = (profile.totalXp / 1000L).toInt() + 1
    val xpInLevel = (profile.totalXp % 1000L) / 1000f
    val tier = when {
        profile.bestScore >= 9000 -> "APEX LEGEND"
        profile.bestScore >= 6500 -> "NIGHT ACE"
        profile.bestScore >= 3500 -> "STREET CRUISER"
        else -> "ROOKIE DRIVER"
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        contentPadding = PaddingValues(top = 12.dp, bottom = 16.dp)
    ) {
        // NFS Driver License Card
        item {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(20.dp))
                    .background(
                        Brush.linearGradient(listOf(Color(0xFF132238), Color(0xFF0A101B)))
                    )
                    .border(1.5.dp, EcoColors.Cyan.copy(alpha = 0.65f), RoundedCornerShape(20.dp))
                    .padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(52.dp)
                                .clip(CircleShape)
                                .background(
                                    Brush.linearGradient(listOf(EcoColors.Cyan, EcoColors.Emerald))
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(Icons.Default.Flag, contentDescription = null, tint = EcoColors.VoidBlack)
                        }
                        Column {
                            Text(
                                profile.callsign,
                                color = EcoColors.TextPrimary,
                                fontSize = 20.sp,
                                fontWeight = FontWeight.Black,
                                letterSpacing = 1.sp
                            )
                            Text(profile.carName, color = EcoColors.TextMuted, fontSize = 12.sp)
                        }
                    }
                    SkewedBadge(tier, EcoColors.Emerald)
                }

                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text("DRIVER LVL $level", style = EcoType.LabelTrack, color = EcoColors.Cyan)
                        Text("${profile.totalXp} XP", style = EcoType.LabelTrack, color = EcoColors.TextMuted)
                    }
                    LinearProgressIndicator(
                        progress = { xpInLevel.coerceIn(0f, 1f) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(8.dp)
                            .clip(RoundedCornerShape(4.dp)),
                        color = EcoColors.Cyan,
                        trackColor = EcoColors.VoidBlack
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    LicenseStatTile("BEST SCORE", "%,d".format(profile.bestScore), EcoColors.Amber, Modifier.weight(1f))
                    LicenseStatTile("RUNS", "${profile.totalRuns}", EcoColors.Emerald, Modifier.weight(1f))
                    LicenseStatTile("TIER LVL", "$level", EcoColors.Cyan, Modifier.weight(1f))
                }
            }
        }

        // Garage / Identity Editor
        item {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .background(EcoColors.SurfaceGlass)
                    .border(1.dp, EcoColors.Border, RoundedCornerShape(16.dp))
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text("GARAGE IDENTITY", style = EcoType.LabelTrack, color = EcoColors.TextMuted)
                OutlinedTextField(
                    value = callsign,
                    onValueChange = { callsign = it },
                    label = { Text("Driver Callsign") },
                    singleLine = true,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = EcoColors.Cyan,
                        focusedLabelColor = EcoColors.Cyan,
                        unfocusedBorderColor = EcoColors.Border,
                        focusedTextColor = EcoColors.TextPrimary,
                        unfocusedTextColor = EcoColors.TextPrimary
                    ),
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = carName,
                    onValueChange = { carName = it },
                    label = { Text("Vehicle Name") },
                    singleLine = true,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = EcoColors.Cyan,
                        focusedLabelColor = EcoColors.Cyan,
                        unfocusedBorderColor = EcoColors.Border,
                        focusedTextColor = EcoColors.TextPrimary,
                        unfocusedTextColor = EcoColors.TextPrimary
                    ),
                    modifier = Modifier.fillMaxWidth()
                )
                Button(
                    onClick = { onSaveProfile(callsign, carName) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(46.dp),
                    shape = SlantedPillShape,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = EcoColors.Cyan,
                        contentColor = EcoColors.VoidBlack
                    )
                ) {
                    Text("UPDATE LICENSE", fontWeight = FontWeight.Black, letterSpacing = 1.2.sp)
                }
            }
        }

        item {
            Text("RECENT TELEMETRY RUNS", style = EcoType.LabelTrack, color = EcoColors.TextMuted)
        }
        if (trips.isEmpty()) {
            item {
                Text(
                    "No runs logged yet. Ignite a Demo Run on the LIVE HUD tab to appear on the board.",
                    color = EcoColors.TextMuted,
                    fontSize = 12.sp
                )
            }
        } else {
            items(trips, key = { it.id }) { trip ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .background(EcoColors.SurfaceGlass)
                        .border(1.dp, EcoColors.Border, RoundedCornerShape(14.dp))
                        .padding(12.dp),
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
                                .clip(SlantedPillShape)
                                .background(
                                    if (trip.finalRank <= 3) EcoColors.Emerald.copy(alpha = 0.2f)
                                    else EcoColors.SurfaceElevated
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                "#${trip.finalRank}",
                                style = EcoType.DisplayNumeric,
                                color = if (trip.finalRank <= 3) EcoColors.Emerald else EcoColors.TextSecondary,
                                fontSize = 14.sp
                            )
                        }
                        Column {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Text(
                                    "%,d PTS".format(trip.score),
                                    style = EcoType.DisplayNumeric,
                                    color = EcoColors.TextPrimary,
                                    fontSize = 16.sp
                                )
                                if (trip.isPersonalBest) SkewedBadge("PB", EcoColors.Amber, filled = true)
                            }
                            Text(
                                String.format("%.2f km • %ds • Smooth %d%%", trip.distanceKm, trip.durationSec, trip.smoothnessPct),
                                color = EcoColors.TextMuted,
                                fontSize = 11.sp
                            )
                        }
                    }
                    Text(
                        "+${trip.xpEarned} XP",
                        color = EcoColors.Emerald,
                        fontWeight = FontWeight.Black,
                        fontSize = 12.sp
                    )
                }
            }
        }
    }
}

@Composable
private fun LicenseStatTile(label: String, value: String, color: Color, modifier: Modifier = Modifier) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(12.dp))
            .background(EcoColors.VoidBlack.copy(alpha = 0.55f))
            .border(1.dp, EcoColors.Border, RoundedCornerShape(12.dp))
            .padding(10.dp),
        verticalArrangement = Arrangement.spacedBy(2.dp)
    ) {
        Text(label, style = EcoType.LabelTrack, color = EcoColors.TextMuted, fontSize = 8.sp)
        Text(value, style = EcoType.DisplayNumeric, color = color, fontSize = 18.sp)
    }
}
