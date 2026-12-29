package com.ecodrive.app.scoring

import com.ecodrive.app.model.RouteCheckpoint
import com.ecodrive.app.model.SavedRoute
import com.ecodrive.app.model.SectorSplit
import kotlin.math.asin
import kotlin.math.cos
import kotlin.math.pow
import kotlin.math.sin
import kotlin.math.sqrt

/**
 * Tracks Eco/Smoothness sector splits against a rival or personal-best ghost.
 * Supports both distance-based checkpoints (Demo & any road) and GPS geofence matching.
 */
class SectorSplitEngine(
    private var route: SavedRoute = defaultCommuteRoute
) {
    private var currentSectorIdx = 0
    private var sectorStartScore = 0
    private val completedSplits = mutableListOf<SectorSplit>()

    val totalSectors: Int get() = route.checkpoints.size

    fun reset(newRoute: SavedRoute = route) {
        route = newRoute
        currentSectorIdx = 0
        sectorStartScore = 0
        completedSplits.clear()
    }

    fun getCurrentSectorIndex(): Int = (currentSectorIdx + 1).coerceAtMost(totalSectors)

    fun getCompletedSplits(): List<SectorSplit> = completedSplits.toList()

    /**
     * Evaluates whether the driver crossed the next checkpoint and returns the newly completed
     * [SectorSplit] if so.
     */
    fun onProgress(
        totalDistanceKm: Float,
        currentScore: Int,
        latitude: Double? = null,
        longitude: Double? = null
    ): SectorSplit? {
        val cp = route.checkpoints.getOrNull(currentSectorIdx) ?: return null

        val reachedByGps = if (latitude != null && longitude != null && cp.latitude != null && cp.longitude != null) {
            haversineMeters(latitude, longitude, cp.latitude, cp.longitude) <= cp.radiusMeters
        } else {
            false
        }
        val reachedByDistance = totalDistanceKm >= cp.targetDistanceKm

        if (!reachedByGps && !reachedByDistance) return null

        val sectorScore = (currentScore - sectorStartScore).coerceAtLeast(0)
        val ghostScore = route.ghostSectorScores.getOrElse(currentSectorIdx) { 0 }
        val split = SectorSplit(
            sectorIndex = currentSectorIdx + 1,
            label = cp.label,
            playerScore = sectorScore,
            ghostScore = ghostScore,
            deltaPts = sectorScore - ghostScore
        )
        completedSplits.add(split)
        sectorStartScore = currentScore
        currentSectorIdx++
        return split
    }

    /**
     * Live cumulative delta against the ghost pace up through completed sectors.
     */
    fun liveGhostDelta(): Int = completedSplits.sumOf { it.deltaPts }

    companion object {
        val defaultCommuteRoute = SavedRoute(
            id = "route_daily_commute",
            name = "Daily Commute",
            checkpoints = listOf(
                RouteCheckpoint(0, "Sector 1 · Launch", 0.25f),
                RouteCheckpoint(1, "Sector 2 · Cruise", 0.60f),
                RouteCheckpoint(2, "Sector 3 · Approach", 1.00f),
                RouteCheckpoint(3, "Sector 4 · Finish", 1.50f)
            ),
            ghostSectorScores = listOf(280, 420, 510, 620)
        )

        fun haversineMeters(lat1: Double, lon1: Double, lat2: Double, lon2: Double): Double {
            val r = 6_371_000.0
            val dLat = Math.toRadians(lat2 - lat1)
            val dLon = Math.toRadians(lon2 - lon1)
            val a = sin(dLat / 2).pow(2) +
                cos(Math.toRadians(lat1)) * cos(Math.toRadians(lat2)) *
                sin(dLon / 2).pow(2)
            val c = 2 * asin(sqrt(a.coerceIn(0.0, 1.0)))
            return r * c
        }
    }
}
