package com.ecodrive.app.data

import android.content.Context
import com.ecodrive.app.model.DriverProfile
import com.ecodrive.app.model.LeaderboardEntry
import com.ecodrive.app.model.LeaderboardFilter
import com.ecodrive.app.model.TripRecord
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import org.json.JSONArray
import org.json.JSONObject

/**
 * Clean repository abstraction so Firebase Firestore or Supabase can be plugged in later
 * without changing Car screens or Compose UI.
 */
interface LeaderboardRepository {
    val profile: StateFlow<DriverProfile>
    val leaderboard: StateFlow<List<LeaderboardEntry>>
    val tripHistory: StateFlow<List<TripRecord>>

    fun getFilteredLeaderboard(filter: LeaderboardFilter): List<LeaderboardEntry>
    suspend fun saveTrip(record: TripRecord)
    suspend fun updateProfile(transform: (DriverProfile) -> DriverProfile)
}

class LocalLeaderboardRepository(context: Context) : LeaderboardRepository {

    private val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    private val _profile = MutableStateFlow(loadProfile())
    override val profile: StateFlow<DriverProfile> = _profile.asStateFlow()

    private val _tripHistory = MutableStateFlow(loadTripHistory())
    override val tripHistory: StateFlow<List<TripRecord>> = _tripHistory.asStateFlow()

    private val _leaderboard = MutableStateFlow(buildLeaderboard(_profile.value, _tripHistory.value))
    override val leaderboard: StateFlow<List<LeaderboardEntry>> = _leaderboard.asStateFlow()

    override fun getFilteredLeaderboard(filter: LeaderboardFilter): List<LeaderboardEntry> {
        val base = _leaderboard.value
        val filtered = when (filter) {
            LeaderboardFilter.ALL -> base
            LeaderboardFilter.FRIENDS -> base.filter { it.isFriend || it.isPlayer }
            LeaderboardFilter.GHOSTS -> base.filter { it.isGhost || it.isPlayer }
        }
        return filtered.sortedByDescending { it.bestScore }.mapIndexed { idx, entry ->
            entry.copy(rank = idx + 1)
        }
    }

    override suspend fun saveTrip(record: TripRecord) {
        val updatedTrips = (listOf(record) + _tripHistory.value).take(50)
        _tripHistory.value = updatedTrips
        persistTripHistory(updatedTrips)

        val current = _profile.value
        val nextBest = maxOf(current.bestScore, record.score)
        val updatedProfile = current.copy(
            totalXp = current.totalXp + record.xpEarned,
            totalRuns = current.totalRuns + 1,
            bestScore = nextBest
        )
        _profile.value = updatedProfile
        persistProfile(updatedProfile)
        _leaderboard.value = buildLeaderboard(updatedProfile, updatedTrips)
    }

    override suspend fun updateProfile(transform: (DriverProfile) -> DriverProfile) {
        val updated = transform(_profile.value)
        _profile.value = updated
        persistProfile(updated)
        _leaderboard.value = buildLeaderboard(updated, _tripHistory.value)
    }

    private fun buildLeaderboard(profile: DriverProfile, trips: List<TripRecord>): List<LeaderboardEntry> {
        val bestTrip = trips.maxByOrNull { it.score }
        val playerEntry = LeaderboardEntry(
            id = PLAYER_ID,
            callsign = profile.callsign.ifBlank { "PLAYER_1" },
            carName = profile.carName.ifBlank { "Daily Commuter" },
            bestScore = profile.bestScore,
            smoothnessPct = bestTrip?.smoothnessPct ?: 0,
            brakingPct = bestTrip?.brakingPct ?: 0,
            consistencyPct = bestTrip?.consistencyPct ?: 0,
            isFriend = true,
            isGhost = false,
            isPlayer = true
        )
        return (seededRivals + playerEntry)
            .sortedByDescending { it.bestScore }
            .mapIndexed { index, entry -> entry.copy(rank = index + 1) }
    }

    private fun loadProfile(): DriverProfile = DriverProfile(
        callsign = prefs.getString(KEY_CALLSIGN, "PLAYER_1") ?: "PLAYER_1",
        carName = prefs.getString(KEY_CAR_NAME, "Daily Commuter") ?: "Daily Commuter",
        totalXp = prefs.getLong(KEY_TOTAL_XP, 1200L),
        totalRuns = prefs.getInt(KEY_TOTAL_RUNS, 0),
        bestScore = prefs.getInt(KEY_BEST_SCORE, 0),
        demoMode = prefs.getBoolean(KEY_DEMO_MODE, true),
        targetRivalId = prefs.getString(KEY_TARGET_RIVAL, "rival_viper") ?: "rival_viper"
    )

    private fun persistProfile(p: DriverProfile) {
        prefs.edit()
            .putString(KEY_CALLSIGN, p.callsign)
            .putString(KEY_CAR_NAME, p.carName)
            .putLong(KEY_TOTAL_XP, p.totalXp)
            .putInt(KEY_TOTAL_RUNS, p.totalRuns)
            .putInt(KEY_BEST_SCORE, p.bestScore)
            .putBoolean(KEY_DEMO_MODE, p.demoMode)
            .putString(KEY_TARGET_RIVAL, p.targetRivalId)
            .apply()
    }

    private fun loadTripHistory(): List<TripRecord> {
        val raw = prefs.getString(KEY_TRIPS, null) ?: return emptyList()
        return runCatching {
            val arr = JSONArray(raw)
            List(arr.length()) { i ->
                val obj = arr.getJSONObject(i)
                TripRecord(
                    id = obj.getString("id"),
                    timestampMs = obj.getLong("timestampMs"),
                    score = obj.getInt("score"),
                    distanceKm = obj.getDouble("distanceKm").toFloat(),
                    durationSec = obj.getInt("durationSec"),
                    maxCombo = obj.getDouble("maxCombo").toFloat(),
                    smoothnessPct = obj.getInt("smoothnessPct"),
                    brakingPct = obj.getInt("brakingPct"),
                    consistencyPct = obj.getInt("consistencyPct"),
                    finalRank = obj.getInt("finalRank"),
                    xpEarned = obj.getInt("xpEarned"),
                    isPersonalBest = obj.getBoolean("isPersonalBest"),
                    isDemo = obj.optBoolean("isDemo", true)
                )
            }
        }.getOrDefault(emptyList())
    }

    private fun persistTripHistory(trips: List<TripRecord>) {
        val arr = JSONArray()
        trips.forEach { t ->
            arr.put(JSONObject().apply {
                put("id", t.id)
                put("timestampMs", t.timestampMs)
                put("score", t.score)
                put("distanceKm", t.distanceKm.toDouble())
                put("durationSec", t.durationSec)
                put("maxCombo", t.maxCombo.toDouble())
                put("smoothnessPct", t.smoothnessPct)
                put("brakingPct", t.brakingPct)
                put("consistencyPct", t.consistencyPct)
                put("finalRank", t.finalRank)
                put("xpEarned", t.xpEarned)
                put("isPersonalBest", t.isPersonalBest)
                put("isDemo", t.isDemo)
            })
        }
        prefs.edit().putString(KEY_TRIPS, arr.toString()).apply()
    }

    companion object {
        const val PLAYER_ID = "player_local"
        private const val PREFS_NAME = "ecodrive_local_store"
        private const val KEY_CALLSIGN = "callsign"
        private const val KEY_CAR_NAME = "car_name"
        private const val KEY_TOTAL_XP = "total_xp"
        private const val KEY_TOTAL_RUNS = "total_runs"
        private const val KEY_BEST_SCORE = "best_score"
        private const val KEY_DEMO_MODE = "demo_mode"
        private const val KEY_TARGET_RIVAL = "target_rival"
        private const val KEY_TRIPS = "trip_history_json"

        val seededRivals: List<LeaderboardEntry> = listOf(
            LeaderboardEntry("rival_viper", "ViperZero", "Ioniq 5", 9840, 96, 95, 97, isFriend = false, isGhost = true),
            LeaderboardEntry("rival_apex", "ApexEcho", "Civic Hybrid", 8620, 93, 94, 92, isFriend = true, isGhost = true),
            LeaderboardEntry("rival_neon", "NeonLeaf", "Model 3", 7450, 91, 90, 90, isFriend = true, isGhost = false),
            LeaderboardEntry("rival_shift", "NightShift", "Corolla Hybrid", 6280, 88, 86, 89, isFriend = false, isGhost = true),
            LeaderboardEntry("rival_drift", "DriftEco", "Golf GTI", 5110, 84, 83, 85, isFriend = true, isGhost = false),
            LeaderboardEntry("rival_pulse", "PulseRunner", "Prius Prime", 3890, 80, 82, 79, isFriend = false, isGhost = true),
            LeaderboardEntry("rival_turbo", "QuietTurbo", "Mazda3", 2450, 76, 75, 78, isFriend = true, isGhost = false)
        )
    }
}
