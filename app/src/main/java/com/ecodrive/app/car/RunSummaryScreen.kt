package com.ecodrive.app.car

import androidx.car.app.CarContext
import androidx.car.app.Screen
import androidx.car.app.model.Action
import androidx.car.app.model.CarColor
import androidx.car.app.model.Pane
import androidx.car.app.model.PaneTemplate
import androidx.car.app.model.Row
import androidx.car.app.model.Template
import com.ecodrive.app.EcoDriveApplication
import com.ecodrive.app.model.TripRecord

/**
 * Clean post-drive report displayed on the Android Auto car screen.
 */
class RunSummaryScreen(
    carContext: CarContext,
    private val record: TripRecord
) : Screen(carContext) {

    private val app = carContext.applicationContext as EcoDriveApplication

    override fun onGetTemplate(): Template {
        val pbTag = if (record.isPersonalBest) "  •  NEW PB!" else ""
        val pane = Pane.Builder()
            .addRow(
                Row.Builder()
                    .setTitle("Grade ${record.grade}  •  ${record.score}/100$pbTag")
                    .addText(record.coachingTip.ifBlank { "Smooth drive!" })
                    .build()
            )
            .addRow(
                Row.Builder()
                    .setTitle("Events")
                    .addText("${record.harshBrakeCount} hard brake(s)  •  ${record.hardLaunchCount} quick launch(es)")
                    .build()
            )
            .addRow(
                Row.Builder()
                    .setTitle("Trip Stats")
                    .addText(String.format("%.2f km  •  %ds  •  Smoothness %d%%", record.distanceKm, record.durationSec, record.smoothnessPct))
                    .build()
            )
            .addAction(
                Action.Builder()
                    .setTitle("DRIVE AGAIN")
                    .setBackgroundColor(CarColor.GREEN)
                    .setOnClickListener {
                        app.runController.startRun()
                        screenManager.popToRoot()
                    }
                    .build()
            )
            .addAction(
                Action.Builder()
                    .setTitle("TRIPS")
                    .setOnClickListener {
                        screenManager.push(LeaderboardScreen(carContext))
                    }
                    .build()
            )
            .build()

        return PaneTemplate.Builder(pane)
            .setTitle("Trip Complete")
            .setHeaderAction(Action.BACK)
            .build()
    }
}
