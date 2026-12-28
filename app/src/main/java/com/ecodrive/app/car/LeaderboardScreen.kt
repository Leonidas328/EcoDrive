package com.ecodrive.app.car

import androidx.car.app.CarContext
import androidx.car.app.Screen
import androidx.car.app.model.Action
import androidx.car.app.model.ActionStrip
import androidx.car.app.model.ItemList
import androidx.car.app.model.ListTemplate
import androidx.car.app.model.Row
import androidx.car.app.model.Template
import com.ecodrive.app.EcoDriveApplication
import com.ecodrive.app.model.LeaderboardFilter

/**
 * In-car IRL Leaderboard screen using ListTemplate for universal Android Auto compatibility.
 * Allows filtering between ALL / CREW / GHOSTS and tapping a rival to set them as your target.
 */
class LeaderboardScreen(carContext: CarContext) : Screen(carContext) {

    private val app = carContext.applicationContext as EcoDriveApplication
    private val repository = app.leaderboardRepository
    private val runController = app.runController
    private var activeFilter = LeaderboardFilter.ALL

    override fun onGetTemplate(): Template {
        val entries = repository.getFilteredLeaderboard(activeFilter).take(6)
        val leaderScore = entries.firstOrNull()?.bestScore ?: 0
        val targetId = repository.profile.value.targetRivalId

        val listBuilder = ItemList.Builder()
        entries.forEach { entry ->
            val gap = leaderScore - entry.bestScore
            val badge = when {
                entry.isPlayer -> " [YOU]"
                entry.id == targetId -> " [TARGET]"
                entry.isGhost -> " [GHOST]"
                else -> ""
            }
            val gapText = if (gap == 0) "LEADER" else "-$gap pts"
            val row = Row.Builder()
                .setTitle("#${entry.rank}  ${entry.callsign}$badge")
                .addText("${entry.bestScore} PTS  •  $gapText  •  Smooth ${entry.smoothnessPct}%")
                .setOnClickListener {
                    if (!entry.isPlayer) {
                        runController.setTargetRival(entry.id)
                        invalidate()
                    }
                }
                .build()
            listBuilder.addItem(row)
        }

        val actionStrip = ActionStrip.Builder()
            .addAction(
                Action.Builder()
                    .setTitle(if (activeFilter == LeaderboardFilter.ALL) "• ALL" else "ALL")
                    .setOnClickListener {
                        activeFilter = LeaderboardFilter.ALL
                        invalidate()
                    }
                    .build()
            )
            .addAction(
                Action.Builder()
                    .setTitle(if (activeFilter == LeaderboardFilter.FRIENDS) "• CREW" else "CREW")
                    .setOnClickListener {
                        activeFilter = LeaderboardFilter.FRIENDS
                        invalidate()
                    }
                    .build()
            )
            .addAction(
                Action.Builder()
                    .setTitle(if (activeFilter == LeaderboardFilter.GHOSTS) "• GHOST" else "GHOST")
                    .setOnClickListener {
                        activeFilter = LeaderboardFilter.GHOSTS
                        invalidate()
                    }
                    .build()
            )
            .build()

        return ListTemplate.Builder()
            .setSingleList(listBuilder.build())
            .setTitle("IRL Leaderboard — ${activeFilter.label}")
            .setHeaderAction(Action.BACK)
            .setActionStrip(actionStrip)
            .build()
    }
}
