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
 * Post-run summary screen displayed after finishing a commute/demo run on the car screen.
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
                    .setTitle("Score: ${record.score} PTS  (#${record.finalRank})$pbTag")
                    .addText("+${record.xpEarned} XP  •  Max Combo x${record.maxCombo}")
                    .build()
            )
            .addRow(
                Row.Builder()
                    .setTitle("Eco Breakdown")
                    .addText("Smooth ${record.smoothnessPct}%  •  Brake ${record.brakingPct}%  •  Steady ${record.consistencyPct}%")
                    .build()
            )
            .addRow(
                Row.Builder()
                    .setTitle("Distance & Time")
                    .addText(String.format("%.2f km  •  %ds%s", record.distanceKm, record.durationSec, if (record.isDemo) " (Demo)" else ""))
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
                    .setTitle("BOARD")
                    .setOnClickListener {
                        screenManager.push(LeaderboardScreen(carContext))
                    }
                    .build()
            )
            .build()

        return PaneTemplate.Builder(pane)
            .setTitle("Run Complete")
            .setHeaderAction(Action.BACK)
            .build()
    }
}
