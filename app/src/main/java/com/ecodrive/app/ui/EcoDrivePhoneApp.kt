package com.ecodrive.app.ui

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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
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
import com.ecodrive.app.ui.theme.EcoColors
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

    Scaffold(
        containerColor = EcoColors.Obsidian,
        bottomBar = {
            NavigationBar(containerColor = EcoColors.Surface) {
                val items = listOf(
                    Triple("LIVE HUD", Icons.Default.Speed, 0),
                    Triple("BOARD", Icons.Default.EmojiEvents, 1),
                    Triple("PROFILE", Icons.Default.Person, 2)
                )
                items.forEach { (label, icon, idx) ->
                    NavigationBarItem(
                        selected = selectedTab == idx,
                        onClick = { selectedTab = idx },
                        icon = { Icon(icon, contentDescription = label) },
                        label = { Text(label, fontSize = 11.sp, fontWeight = FontWeight.Bold) },
                        colors = NavigationBarItemDefaults.colors(
                            selectedIconColor = EcoColors.Obsidian,
                            selectedTextColor = EcoColors.Cyan,
                            indicatorColor = EcoColors.Cyan,
                            unselectedIconColor = EcoColors.TextMuted,
                            unselectedTextColor = EcoColors.TextMuted
                        )
                    )
                }
            }
        }
    ) { padding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .background(
                    Brush.verticalGradient(listOf(EcoColors.Obsidian, Color(0xFF0C1628)))
                )
        ) {
            when (selectedTab) {
                0 -> LiveHudTab(
                    state = runState,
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
                                it.copy(callsign = callsign.trim().ifBlank { "PLAYER_1" }, carName = carName.trim().ifBlank { "Daily Commuter" })
                            }
                        }
                    }
                )
            }
        }
    }
}

@Composable
private fun LiveHudTab(
    state: LiveRunState,
    onToggleRun: () -> Unit,
    onToggleDemo: (Boolean) -> Unit
) {
    val isActive = state.status == RunStatus.ACTIVE
    val accent = when (state.feedback) {
        FeedbackEvent.HARSH_BRAKE, FeedbackEvent.HARD_LAUNCH -> EcoColors.Coral
        FeedbackEvent.BOOST_READY -> EcoColors.Emerald
        else -> if (state.ecoBoostPct >= 75f) EcoColors.Emerald else EcoColors.Cyan
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Header
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column {
                Text("ECODRIVE", color = EcoColors.Cyan, fontSize = 22.sp, fontWeight = FontWeight.Black, letterSpacing = 2.sp)
                Text(
                    if (isActive && state.isDemoMode) "DEMO RUN ACTIVE (DHU SYNCED)"
                    else if (isActive) "LIVE GPS TELEMETRY"
                    else "READY FOR ANDROID AUTO",
                    color = EcoColors.TextMuted,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.SemiBold
                )
            }
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(14.dp))
                    .background(EcoColors.SurfaceElevated)
                    .border(1.5.dp, if (state.currentRank <= 3) EcoColors.Emerald else EcoColors.Cyan, RoundedCornerShape(14.dp))
                    .padding(horizontal = 14.dp, vertical = 8.dp)
            ) {
                Text(
                    "#${state.currentRank} / ${state.totalDrivers}",
                    color = if (state.currentRank <= 3) EcoColors.Emerald else EcoColors.TextPrimary,
                    fontWeight = FontWeight.Black,
                    fontSize = 18.sp
                )
            }
        }

        // Main Score Card (mirrors car screen canvas HUD)
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(20.dp))
                .background(EcoColors.Surface)
                .border(1.5.dp, accent.copy(alpha = 0.65f), RoundedCornerShape(20.dp))
                .padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top
            ) {
                Column {
                    Text("ECO SCORE", color = EcoColors.TextMuted, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                    Text(
                        "${state.score}",
                        color = EcoColors.TextPrimary,
                        fontSize = 54.sp,
                        fontWeight = FontWeight.Black
                    )
                }
                Column(horizontalAlignment = Alignment.End) {
                    Text("${state.speedKmh.toInt()}", color = EcoColors.TextPrimary, fontSize = 34.sp, fontWeight = FontWeight.Black)
                    Text("KM/H", color = EcoColors.TextMuted, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                }
            }

            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(10.dp))
                        .background(accent.copy(alpha = 0.18f))
                        .border(1.dp, accent, RoundedCornerShape(10.dp))
                        .padding(horizontal = 12.dp, vertical = 6.dp)
                ) {
                    Text(
                        String.format("COMBO x%.1f", state.comboMultiplier),
                        color = accent,
                        fontWeight = FontWeight.Black,
                        fontSize = 14.sp
                    )
                }
                if (state.feedback != FeedbackEvent.NONE) {
                    Text(state.feedback.label, color = accent, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                }
            }

            Spacer(Modifier.height(4.dp))
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text("ECO BOOST", color = EcoColors.TextMuted, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                Text("${state.ecoBoostPct.toInt()}%", color = accent, fontSize = 11.sp, fontWeight = FontWeight.Black)
            }
            LinearProgressIndicator(
                progress = { (state.ecoBoostPct / 100f).coerceIn(0f, 1f) },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(10.dp)
                    .clip(RoundedCornerShape(5.dp)),
                color = accent,
                trackColor = EcoColors.SurfaceElevated
            )

            val gapText = if (state.gapToNextRival > 0) {
                "-${state.gapToNextRival} pts to ${state.nextRivalCallsign}"
            } else {
                "Holding P1 Lead!"
            }
            Text(gapText, color = EcoColors.Amber, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
        }

        // Breakdown Bars
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            MetricCard("SMOOTH", "${state.smoothnessPct}%", state.smoothnessPct / 100f, EcoColors.Cyan, Modifier.weight(1f))
            MetricCard("BRAKE", "${state.brakingPct}%", state.brakingPct / 100f, EcoColors.Emerald, Modifier.weight(1f))
            MetricCard("STEADY", "${state.consistencyPct}%", state.consistencyPct / 100f, EcoColors.Amber, Modifier.weight(1f))
        }

        // Demo Mode Toggle Card
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(14.dp))
                .background(EcoColors.Surface)
                .border(1.dp, EcoColors.Border, RoundedCornerShape(14.dp))
                .padding(horizontal = 16.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(Modifier.weight(1f)) {
                Text("Demo / DHU Simulator Mode", color = EcoColors.TextPrimary, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                Text("Test the NFS car HUD without driving", color = EcoColors.TextMuted, fontSize = 11.sp)
            }
            Switch(
                checked = state.isDemoMode,
                onCheckedChange = onToggleDemo,
                colors = SwitchDefaults.colors(checkedThumbColor = EcoColors.Obsidian, checkedTrackColor = EcoColors.Cyan)
            )
        }

        Spacer(Modifier.weight(1f))

        Button(
            onClick = onToggleRun,
            modifier = Modifier
                .fillMaxWidth()
                .height(54.dp),
            shape = RoundedCornerShape(14.dp),
            colors = ButtonDefaults.buttonColors(
                containerColor = if (isActive) EcoColors.Coral else EcoColors.Emerald,
                contentColor = EcoColors.Obsidian
            )
        ) {
            Text(
                if (isActive) "FINISH RUN & SAVE SCORE" else "START ECO RUN",
                fontWeight = FontWeight.Black,
                fontSize = 15.sp,
                letterSpacing = 1.sp
            )
        }
    }
}

@Composable
private fun MetricCard(label: String, value: String, progress: Float, color: Color, modifier: Modifier = Modifier) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(14.dp))
            .background(EcoColors.Surface)
            .border(1.dp, EcoColors.Border, RoundedCornerShape(14.dp))
            .padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Text(label, color = EcoColors.TextMuted, fontSize = 10.sp, fontWeight = FontWeight.Bold)
        Text(value, color = color, fontSize = 20.sp, fontWeight = FontWeight.Black)
        LinearProgressIndicator(
            progress = { progress.coerceIn(0f, 1f) },
            modifier = Modifier
                .fillMaxWidth()
                .height(6.dp)
                .clip(RoundedCornerShape(3.dp)),
            color = color,
            trackColor = EcoColors.SurfaceElevated
        )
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

    Column(modifier = Modifier.fillMaxSize().padding(16.dp)) {
        Text("IRL LEADERBOARD", color = EcoColors.Cyan, fontSize = 22.sp, fontWeight = FontWeight.Black, letterSpacing = 2.sp)
        Text("Tap any rival to lock them as your target ghost", color = EcoColors.TextMuted, fontSize = 12.sp)
        Spacer(Modifier.height(12.dp))

        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            LeaderboardFilter.entries.forEach { f ->
                FilterChip(
                    selected = filter == f,
                    onClick = { filter = f },
                    label = { Text(f.label, fontWeight = FontWeight.Bold, fontSize = 12.sp) },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = EcoColors.Cyan,
                        selectedLabelColor = EcoColors.Obsidian,
                        containerColor = EcoColors.Surface,
                        labelColor = EcoColors.TextMuted
                    )
                )
            }
        }
        Spacer(Modifier.height(12.dp))

        LazyColumn(
            verticalArrangement = Arrangement.spacedBy(10.dp),
            contentPadding = PaddingValues(bottom = 16.dp)
        ) {
            items(filtered, key = { it.id }) { entry ->
                val isTarget = entry.id == targetRivalId && !entry.isPlayer
                val borderColor = when {
                    entry.isPlayer -> EcoColors.Emerald
                    isTarget -> EcoColors.Amber
                    entry.rank == 1 -> EcoColors.Cyan
                    else -> EcoColors.Border
                }
                val gap = leaderScore - entry.bestScore
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .background(if (entry.isPlayer) EcoColors.SurfaceElevated else EcoColors.Surface)
                        .border(1.5.dp, borderColor, RoundedCornerShape(14.dp))
                        .clickable(enabled = !entry.isPlayer) { onSelectTarget(entry.id) }
                        .padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        "#${entry.rank}",
                        color = if (entry.rank <= 3) EcoColors.Cyan else EcoColors.TextMuted,
                        fontSize = 20.sp,
                        fontWeight = FontWeight.Black,
                        modifier = Modifier.width(42.dp)
                    )
                    Column(Modifier.weight(1f)) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text(
                                entry.callsign,
                                color = EcoColors.TextPrimary,
                                fontWeight = FontWeight.Bold,
                                fontSize = 15.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            if (entry.isPlayer) Badge("YOU", EcoColors.Emerald)
                            else if (isTarget) Badge("TARGET", EcoColors.Amber)
                            else if (entry.isGhost) Badge("GHOST", EcoColors.Cyan)
                        }
                        Text(
                            "${entry.carName}  •  Smooth ${entry.smoothnessPct}%  •  Brake ${entry.brakingPct}%",
                            color = EcoColors.TextMuted,
                            fontSize = 11.sp
                        )
                    }
                    Column(horizontalAlignment = Alignment.End) {
                        Text("${entry.bestScore}", color = EcoColors.TextPrimary, fontWeight = FontWeight.Black, fontSize = 17.sp)
                        Text(
                            if (gap == 0) "LEADER" else "-$gap",
                            color = if (gap == 0) EcoColors.Emerald else EcoColors.TextMuted,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun Badge(text: String, color: Color) {
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(6.dp))
            .background(color.copy(alpha = 0.2f))
            .padding(horizontal = 6.dp, vertical = 2.dp)
    ) {
        Text(text, color = color, fontSize = 9.sp, fontWeight = FontWeight.Black)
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

    LazyColumn(
        modifier = Modifier.fillMaxSize().padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Text("DRIVER PROFILE", color = EcoColors.Cyan, fontSize = 22.sp, fontWeight = FontWeight.Black, letterSpacing = 2.sp)
        }
        item {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                MetricCard("TOTAL XP", "${profile.totalXp}", 1f, EcoColors.Cyan, Modifier.weight(1f))
                MetricCard("RUNS", "${profile.totalRuns}", 1f, EcoColors.Emerald, Modifier.weight(1f))
                MetricCard("BEST PTS", "${profile.bestScore}", 1f, EcoColors.Amber, Modifier.weight(1f))
            }
        }
        item {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .background(EcoColors.Surface)
                    .border(1.dp, EcoColors.Border, RoundedCornerShape(16.dp))
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedTextField(
                    value = callsign,
                    onValueChange = { callsign = it },
                    label = { Text("Driver Callsign") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = carName,
                    onValueChange = { carName = it },
                    label = { Text("Vehicle Name") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Button(
                    onClick = { onSaveProfile(callsign, carName) },
                    modifier = Modifier.fillMaxWidth(),
                    colors = ButtonDefaults.buttonColors(containerColor = EcoColors.Cyan, contentColor = EcoColors.Obsidian)
                ) {
                    Text("SAVE PROFILE", fontWeight = FontWeight.Black)
                }
            }
        }
        item {
            Spacer(Modifier.height(4.dp))
            Text("RECENT RUNS", color = EcoColors.TextMuted, fontSize = 12.sp, fontWeight = FontWeight.Bold)
        }
        if (trips.isEmpty()) {
            item {
                Text("No runs yet. Start a Demo Run on the Live tab or in Android Auto DHU!", color = EcoColors.TextMuted, fontSize = 13.sp)
            }
        } else {
            items(trips, key = { it.id }) { trip ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(EcoColors.Surface)
                        .border(1.dp, EcoColors.Border, RoundedCornerShape(12.dp))
                        .padding(12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(
                            "${trip.score} PTS  (#${trip.finalRank})" + if (trip.isPersonalBest) "  •  PB" else "",
                            color = EcoColors.TextPrimary,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            String.format("%.2f km • %ds • Smooth %d%%", trip.distanceKm, trip.durationSec, trip.smoothnessPct),
                            color = EcoColors.TextMuted,
                            fontSize = 11.sp
                        )
                    }
                    Text("+${trip.xpEarned} XP", color = EcoColors.Emerald, fontWeight = FontWeight.Black, fontSize = 13.sp)
                }
            }
        }
    }
}
