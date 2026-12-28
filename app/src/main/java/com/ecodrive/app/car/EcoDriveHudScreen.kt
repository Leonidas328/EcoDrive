package com.ecodrive.app.car

import androidx.car.app.AppManager
import androidx.car.app.CarContext
import androidx.car.app.Screen
import androidx.car.app.model.Action
import androidx.car.app.model.ActionStrip
import androidx.car.app.model.CarColor
import androidx.car.app.model.Template
import androidx.car.app.navigation.model.NavigationTemplate
import androidx.lifecycle.DefaultLifecycleObserver
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.lifecycleScope
import com.ecodrive.app.EcoDriveApplication
import com.ecodrive.app.model.RunStatus
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch

/**
 * Main Android Auto screen.
 * Hosts the custom NFS-style Canvas Surface behind the NavigationTemplate ActionStrip.
 */
class EcoDriveHudScreen(carContext: CarContext) : Screen(carContext) {

    private val app = carContext.applicationContext as EcoDriveApplication
    private val runController = app.runController
    private val hudRenderer = NfsHudSurfaceRenderer { runController.runState.value }

    init {
        lifecycle.addObserver(object : DefaultLifecycleObserver {
            override fun onCreate(owner: LifecycleOwner) {
                carContext.getCarService(AppManager::class.java)
                    .setSurfaceCallback(hudRenderer)

                owner.lifecycleScope.launch {
                    var lastStatus = runController.runState.value.status
                    var lastDemo = runController.runState.value.isDemoMode
                    runController.runState.collectLatest { state ->
                        // Only invalidate the template when button states change;
                        // the Surface Canvas updates continuously at 30fps without template flicker.
                        if (state.status != lastStatus || state.isDemoMode != lastDemo) {
                            lastStatus = state.status
                            lastDemo = state.isDemoMode
                            invalidate()
                        }
                    }
                }
            }

            override fun onDestroy(owner: LifecycleOwner) {
                hudRenderer.release()
                carContext.getCarService(AppManager::class.java).setSurfaceCallback(null)
            }
        })
    }

    override fun onGetTemplate(): Template {
        val state = runController.runState.value
        val isActive = state.status == RunStatus.ACTIVE

        val primaryAction = Action.Builder()
            .setTitle(if (isActive) "FINISH" else "START")
            .setBackgroundColor(if (isActive) CarColor.RED else CarColor.GREEN)
            .setOnClickListener {
                if (isActive) {
                    val record = runController.finishRun()
                    if (record != null) {
                        screenManager.push(RunSummaryScreen(carContext, record))
                    }
                } else {
                    runController.startRun()
                }
                invalidate()
            }
            .build()

        val boardAction = Action.Builder()
            .setTitle("BOARD")
            .setOnClickListener {
                screenManager.push(LeaderboardScreen(carContext))
            }
            .build()

        val demoAction = Action.Builder()
            .setTitle(if (state.isDemoMode) "DEMO ON" else "GPS")
            .setOnClickListener {
                runController.setDemoMode(!state.isDemoMode)
                invalidate()
            }
            .build()

        val actionStrip = ActionStrip.Builder()
            .addAction(primaryAction)
            .addAction(boardAction)
            .addAction(demoAction)
            .build()

        return NavigationTemplate.Builder()
            .setActionStrip(actionStrip)
            .setBackgroundColor(CarColor.SECONDARY)
            .build()
    }
}
