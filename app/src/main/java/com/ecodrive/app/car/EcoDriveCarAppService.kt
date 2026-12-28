package com.ecodrive.app.car

import android.content.Intent
import androidx.car.app.CarAppService
import androidx.car.app.Session
import androidx.car.app.validation.HostValidator

class EcoDriveCarAppService : CarAppService() {
    override fun createHostValidator(): HostValidator {
        // Allows DHU / Unknown Sources during development.
        // For Play Store release, restrict to HostValidator.createDefaultHostValidator(this).
        return HostValidator.ALLOW_ALL_HOSTS_VALIDATOR
    }

    override fun onCreateSession(): Session {
        return EcoDriveSession()
    }
}
