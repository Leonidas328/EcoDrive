package com.ecodrive.wear.data

import android.content.Context
import com.google.android.gms.wearable.DataClient
import com.google.android.gms.wearable.DataEvent
import com.google.android.gms.wearable.DataEventBuffer
import com.google.android.gms.wearable.DataMapItem
import com.google.android.gms.wearable.Wearable
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * Listens to live EcoDrive snapshots from the phone via DataClient
 * and sends remote commands (START / FINISH / TOGGLE_DEMO) via MessageClient.
 */
class WearStateRepository(context: Context) : DataClient.OnDataChangedListener {

    private val appContext = context.applicationContext
    private val dataClient = Wearable.getDataClient(appContext)
    private val messageClient = Wearable.getMessageClient(appContext)
    private val nodeClient = Wearable.getNodeClient(appContext)
    private val prefs = appContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    private val _state = MutableStateFlow(loadCached())
    val state: StateFlow<WatchHudState> = _state.asStateFlow()

    fun start() {
        dataClient.addListener(this)
    }

    fun stop() {
        dataClient.removeListener(this)
    }

    override fun onDataChanged(dataEvents: DataEventBuffer) {
        dataEvents.forEach { event ->
            if (event.type == DataEvent.TYPE_CHANGED && event.dataItem.uri.path == PATH_LIVE_STATE) {
                val dataMap = DataMapItem.fromDataItem(event.dataItem).dataMap
                val raw = dataMap.getString(KEY_PAYLOAD) ?: return@forEach
                val decoded = WatchHudState.fromJson(raw, connected = true) ?: return@forEach
                _state.value = decoded
                prefs.edit().putString(KEY_LAST_JSON, raw).apply()
            }
        }
    }

    fun sendCommand(command: String) {
        val bytes = command.toByteArray(Charsets.UTF_8)
        nodeClient.connectedNodes.addOnSuccessListener { nodes ->
            nodes.forEach { node ->
                messageClient.sendMessage(node.id, PATH_CMD, bytes)
            }
        }
    }

    private fun loadCached(): WatchHudState {
        val cached = prefs.getString(KEY_LAST_JSON, null) ?: return WatchHudState(connected = false)
        return WatchHudState.fromJson(cached, connected = false) ?: WatchHudState(connected = false)
    }

    companion object {
        const val PATH_LIVE_STATE = "/ecodrive/live_state"
        const val PATH_CMD = "/ecodrive/cmd"
        const val KEY_PAYLOAD = "payload"
        const val CMD_START = "START"
        const val CMD_FINISH = "FINISH"
        const val CMD_TOGGLE_DEMO = "TOGGLE_DEMO"

        private const val PREFS_NAME = "ecodrive_wear_cache"
        private const val KEY_LAST_JSON = "last_live_state_json"

        fun readCached(context: Context): WatchHudState {
            val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            val cached = prefs.getString(KEY_LAST_JSON, null) ?: return WatchHudState(connected = false)
            return WatchHudState.fromJson(cached, connected = false) ?: WatchHudState(connected = false)
        }
    }
}
