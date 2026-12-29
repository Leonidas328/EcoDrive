package com.ecodrive.app.model

/**
 * A geographic or distance-based checkpoint dividing a commute into scored sectors.
 * Intentionally compares Eco/Smoothness scores per sector — never raw lap times.
 */
data class RouteCheckpoint(
    val index: Int,
    val label: String,
    val targetDistanceKm: Float,
    val latitude: Double? = null,
    val longitude: Double? = null,
    val radiusMeters: Float = 80f
)

data class SectorSplit(
    val sectorIndex: Int,
    val label: String,
    val playerScore: Int,
    val ghostScore: Int,
    val deltaPts: Int // + ahead of ghost, - behind ghost
)

data class SavedRoute(
    val id: String,
    val name: String,
    val checkpoints: List<RouteCheckpoint>,
    val ghostSectorScores: List<Int>
)
