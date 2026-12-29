package com.ecodrive.app.data

import com.ecodrive.app.model.DriverProfile
import com.ecodrive.app.model.LeaderboardEntry
import com.ecodrive.app.model.LeaderboardFilter
import com.ecodrive.app.model.TripRecord
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.OutputStreamWriter
import java.net.HttpURLConnection
import java.net.URL

data class CloudConfig(
    val supabaseUrl: String = "",
    val supabaseAnonKey: String = ""
) {
    val isConfigured: Boolean
        get() = supabaseUrl.startsWith("https://") && supabaseAnonKey.isNotBlank()
}

/**
 * Offline-first Cloud Leaderboard decorator backed by Supabase PostgREST.
 * Falls back transparently to [local] when unconfigured or offline, ensuring
 * zero build breakage when credentials aren't present.
 */
class CloudLeaderboardRepository(
    private val local: LeaderboardRepository,
    private val config: CloudConfig = CloudConfig()
) : LeaderboardRepository {

    override val profile: StateFlow<DriverProfile> get() = local.profile
    override val leaderboard: StateFlow<List<LeaderboardEntry>> get() = local.leaderboard
    override val tripHistory: StateFlow<List<TripRecord>> get() = local.tripHistory

    override fun getFilteredLeaderboard(filter: LeaderboardFilter): List<LeaderboardEntry> {
        return local.getFilteredLeaderboard(filter)
    }

    override suspend fun saveTrip(record: TripRecord) {
        local.saveTrip(record)
        if (config.isConfigured && !record.isDemo) {
            uploadTripScore(record)
        }
    }

    override suspend fun updateProfile(transform: (DriverProfile) -> DriverProfile) {
        local.updateProfile(transform)
    }

    suspend fun fetchRemoteLeaderboard(): Result<List<LeaderboardEntry>> = withContext(Dispatchers.IO) {
        if (!config.isConfigured) {
            return@withContext Result.success(local.leaderboard.value)
        }
        runCatching {
            val endpoint = "${config.supabaseUrl.trimEnd('/')}/rest/v1/leaderboard?select=*&order=best_score.desc&limit=50"
            val conn = (URL(endpoint).openConnection() as HttpURLConnection).apply {
                requestMethod = "GET"
                connectTimeout = TIMEOUT_MS
                readTimeout = TIMEOUT_MS
                setRequestProperty("apikey", config.supabaseAnonKey)
                setRequestProperty("Authorization", "Bearer ${config.supabaseAnonKey}")
            }
            val body = conn.inputStream.bufferedReader().use { it.readText() }
            conn.disconnect()

            val arr = JSONArray(body)
            List(arr.length()) { i ->
                val obj = arr.getJSONObject(i)
                LeaderboardEntry(
                    id = obj.getString("driver_id"),
                    callsign = obj.getString("callsign"),
                    carName = obj.optString("car_name", "Daily Commuter"),
                    bestScore = obj.getInt("best_score"),
                    smoothnessPct = obj.optInt("smoothness_pct", 0),
                    brakingPct = obj.optInt("braking_pct", 0),
                    consistencyPct = obj.optInt("consistency_pct", 0),
                    isFriend = obj.optBoolean("is_friend", false),
                    isGhost = obj.optBoolean("is_ghost", true),
                    isPlayer = obj.optString("driver_id") == LocalLeaderboardRepository.PLAYER_ID,
                    rank = i + 1
                )
            }
        }
    }

    private suspend fun uploadTripScore(record: TripRecord): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching {
            val p = local.profile.value
            val endpoint = "${config.supabaseUrl.trimEnd('/')}/rest/v1/trips"
            val payload = JSONObject().apply {
                put("trip_id", record.id)
                put("callsign", p.callsign)
                put("car_name", p.carName)
                put("score", record.score)
                put("distance_km", record.distanceKm.toDouble())
                put("duration_sec", record.durationSec)
                put("smoothness_pct", record.smoothnessPct)
                put("braking_pct", record.brakingPct)
                put("consistency_pct", record.consistencyPct)
            }.toString()

            val conn = (URL(endpoint).openConnection() as HttpURLConnection).apply {
                requestMethod = "POST"
                doOutput = true
                connectTimeout = TIMEOUT_MS
                readTimeout = TIMEOUT_MS
                setRequestProperty("Content-Type", "application/json")
                setRequestProperty("apikey", config.supabaseAnonKey)
                setRequestProperty("Authorization", "Bearer ${config.supabaseAnonKey}")
                setRequestProperty("Prefer", "return=minimal")
            }
            OutputStreamWriter(conn.outputStream).use { it.write(payload) }
            conn.responseCode
            conn.disconnect()
            Unit
        }
    }

    companion object {
        private const val TIMEOUT_MS = 5000
    }
}
