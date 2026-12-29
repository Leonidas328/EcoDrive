package com.ecodrive.app

import android.app.Application
import com.ecodrive.app.data.LeaderboardRepository
import com.ecodrive.app.data.LocalLeaderboardRepository
import com.ecodrive.app.service.RunController
import com.ecodrive.app.wear.WearSyncBridge

class EcoDriveApplication : Application() {
    lateinit var leaderboardRepository: LeaderboardRepository
        private set

    lateinit var runController: RunController
        private set

    private lateinit var wearSyncBridge: WearSyncBridge

    override fun onCreate() {
        super.onCreate()
        leaderboardRepository = LocalLeaderboardRepository(this)
        runController = RunController(this, leaderboardRepository)
        wearSyncBridge = WearSyncBridge(this, runController, leaderboardRepository)
        wearSyncBridge.start()
    }
}
