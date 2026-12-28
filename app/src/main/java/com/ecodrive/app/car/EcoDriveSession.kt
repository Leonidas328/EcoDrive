package com.ecodrive.app.car

import android.content.Intent
import androidx.car.app.Screen
import androidx.car.app.Session

class EcoDriveSession : Session() {
    override fun onCreateScreen(intent: Intent): Screen {
        return EcoDriveHudScreen(carContext)
    }
}
