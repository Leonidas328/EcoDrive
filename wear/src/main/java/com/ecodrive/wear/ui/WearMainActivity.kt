package com.ecodrive.wear.ui

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.ecodrive.wear.data.WearStateRepository
import com.ecodrive.wear.haptics.EcoHaptics

class WearMainActivity : ComponentActivity() {

    private lateinit var repository: WearStateRepository
    private lateinit var haptics: EcoHaptics

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        repository = WearStateRepository(this)
        haptics = EcoHaptics(this)

        setContent {
            val state by repository.state.collectAsStateWithLifecycle()
            WearEcoDriveApp(
                state = state,
                haptics = haptics,
                onCommand = { repository.sendCommand(it) }
            )
        }
    }

    override fun onResume() {
        super.onResume()
        repository.start()
    }

    override fun onPause() {
        repository.stop()
        super.onPause()
    }
}
