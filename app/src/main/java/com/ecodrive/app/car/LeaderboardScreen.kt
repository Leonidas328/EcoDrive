package com.ecodrive.app.car

import androidx.car.app.CarContext
import androidx.car.app.Screen
import androidx.car.app.model.Action
import androidx.car.app.model.ItemList
import androidx.car.app.model.ListTemplate
import androidx.car.app.model.Row
import androidx.car.app.model.Template
import com.ecodrive.app.EcoDriveApplication

/**
 * Honest in-car Personal Bests list (no fake AI rivals).
 */
class LeaderboardScreen(carContext: CarContext) : Screen(carContext) {

    private val app = carContext.applicationContext as EcoDriveApplication
    private val repository = app.leaderboardRepository

    override fun onGetTemplate(): Template {
        val trips = repository.tripHistory.value.sortedByDescending { it.score }.take(6)
        val listBuilder = ItemList.Builder()

        if (trips.isEmpty()) {
            listBuilder.addItem(
                Row.Builder()
                    .setTitle("No trips recorded yet")
                    .addText("Complete a drive to save your first personal best.")
                    .build()
            )
        } else {
            trips.forEachIndexed { idx, trip ->
                val pb = if (trip.isPersonalBest) " [PB]" else ""
                listBuilder.addItem(
                    Row.Builder()
                        .setTitle("#${idx + 1}  Grade ${trip.grade}  •  ${trip.score}/100$pb")
                        .addText(String.format("%s  •  %.1f km  •  %d hard brake(s)", trip.tripType, trip.distanceKm, trip.harshBrakeCount))
                        .build()
                )
            }
        }

        return ListTemplate.Builder()
            .setSingleList(listBuilder.build())
            .setTitle("My Best Drives")
            .setHeaderAction(Action.BACK)
            .build()
    }
}
