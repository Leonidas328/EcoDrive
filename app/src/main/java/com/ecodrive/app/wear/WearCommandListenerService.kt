package com.ecodrive.app.wear

import com.ecodrive.app.EcoDriveApplication
import com.google.android.gms.wearable.MessageEvent
import com.google.android.gms.wearable.WearableListenerService

/**
 * Receives remote Start / Finish / Demo commands sent from the paired Wear OS watch.
 */
class WearCommandListenerService : WearableListenerService() {

    override fun onMessageReceived(messageEvent: MessageEvent) {
        if (messageEvent.path != WearSyncBridge.PATH_CMD) return
        val cmd = messageEvent.data.toString(Charsets.UTF_8).trim()
        val app = applicationContext as? EcoDriveApplication ?: return
        val controller = app.runController

        when (cmd) {
            WearSyncBridge.CMD_START -> controller.startRun()
            WearSyncBridge.CMD_FINISH -> controller.finishRun()
            WearSyncBridge.CMD_TOGGLE_DEMO -> controller.setDemoMode(!controller.runState.value.isDemoMode)
        }
    }
}
