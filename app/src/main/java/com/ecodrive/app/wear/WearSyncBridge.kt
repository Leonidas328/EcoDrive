package com.ecodrive.app.wear

import android.content.Context
import com.ecodrive.app.data.LeaderboardRepository
import com.ecodrive.app.model.LiveRunState
import com.ecodrive.app.service.RunController
import com.google.android.gms.wearable.PutDataMapRequest
import com.google.android.gms.wearable.Wearable
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.launch
import org.json.JSONArray
import org.json.JSONObject

/**
 * Throttled Wearable Data Layer bridge pushing live EcoDrive telemetry and top-3 podium
 * from the phone's RunController to any paired Wear OS watch.
 *
 * Syncs at most ~4 Hz during active driving, and immediately on status/feedback changes.
 */
class WearSyncBridge(
    context: Context,
    private val runController: RunController,
    private val repository: LeaderboardRepository
) {
    private val dataClient = Wearable.getDataClient(context.applicationContext)
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)

    private var lastSentAtMs = 0L
    private var lastStatus = ""
    private var lastFeedback = ""

    fun start() {
        scope.launch {
            combine(
                runController.runState,
                repository.profile,
                repository.leaderboard
            ) { state, profile, board ->
                Triple(state, profile.callsign, board.take(3))
            }.collect { (state, callsign, top3) ->
                val nowMs = System.currentTimeMillis()
                val statusChanged = state.status.name != lastStatus
                val feedbackChanged = state.feedback.name != lastFeedback
                val elapsed = nowMs - lastSentAtMs

                if (!statusChanged && !feedbackChanged && elapsed < MIN_PUSH_INTERVAL_MS) {
                    return@collect
                }

                lastSentAtMs = nowMs
                lastStatus = state.status.name
                lastFeedback = state.feedback.name

                val payload = encodePayload(state, callsign, top3, nowMs)
                pushToWatch(payload)
            }
        }
    }

    private fun pushToWatch(payloadJson: String) {
        runCatching {
            val req = PutDataMapRequest.create(PATH_LIVE_STATE).apply {
                dataMap.putString(KEY_PAYLOAD, payloadJson)
                dataMap.putLong(KEY_UPDATED_AT, System.currentTimeMillis())
            }.asPutDataRequest().setUrgent()
            dataClient.putDataItem(req)
        }
    }

    companion object {
        const val PATH_LIVE_STATE = "/ecodrive/live_state"
        const val PATH_CMD = "/ecodrive/cmd"
        const val KEY_PAYLOAD = "payload"
        const val KEY_UPDATED_AT = "updated_at"
        const val MIN_PUSH_INTERVAL_MS = 250L // ~4 Hz max

        const val CMD_START = "START"
        const val CMD_FINISH = "FINISH"
        const val CMD_TOGGLE_DEMO = "TOGGLE_DEMO"

        fun encodePayload(
            state: LiveRunState,
            callsign: String,
            top3: List<com.ecodrive.app.model.LeaderboardEntry>,
            timestampMs: Long
        ): String {
            val podiumArr = JSONArray()
            top3.forEach { e ->
                podiumArr.put(JSONObject().apply {
                    put("rank", e.rank)
                    put("callsign", e.callsign)
                    put("score", e.bestScore)
                    put("isPlayer", e.isPlayer)
                })
            }
            return JSONObject().apply {
                put("status", state.status.name)
                put("score", state.score)
                put("speedKmh", state.speedKmh.toDouble())
                put("ecoBoostPct", state.ecoBoostPct.toDouble())
                put("comboMultiplier", state.comboMultiplier.toDouble())
                put("currentRank", state.currentRank)
                put("totalDrivers", state.totalDrivers)
                put("nextRivalCallsign", state.nextRivalCallsign)
                put("gapToNextRival", state.gapToNextRival)
                put("feedback", state.feedback.name)
                put("feedbackLabel", state.eventMessage)
                put("grade", state.grade.letter)
                put("harshBrakeCount", state.harshBrakeCount)
                put("isDemoMode", state.isDemoMode)
                put("callsign", callsign)
                put("updatedAtMs", timestampMs)
                put("podium", podiumArr)
            }.toString()
        }
    }
}
