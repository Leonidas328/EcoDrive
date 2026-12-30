package com.ecodrive.app.service

import android.annotation.SuppressLint
import android.content.Context
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.location.Location
import android.location.LocationListener
import android.location.LocationManager
import android.os.Looper
import com.ecodrive.app.data.LeaderboardRepository
import com.ecodrive.app.model.LiveRunState
import com.ecodrive.app.model.RunStatus
import com.ecodrive.app.model.TelemetrySample
import com.ecodrive.app.model.TripRecord
import com.ecodrive.app.model.TripType
import com.ecodrive.app.scoring.EcoScoringEngine
import com.ecodrive.app.scoring.SectorSplitEngine
import com.ecodrive.app.scoring.TelemetrySimulator
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

/**
 * Shared live run controller driving BOTH the Android Auto car screen HUD
 * and the phone companion Jetpack Compose UI in real time.
 */
class RunController(
    private val context: Context,
    val repository: LeaderboardRepository
) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    private val scoringEngine = EcoScoringEngine()
    private val sectorEngine = SectorSplitEngine()
    private val simulator = TelemetrySimulator()

    private val _runState = MutableStateFlow(
        LiveRunState(isDemoMode = repository.profile.value.demoMode)
    )
    val runState: StateFlow<LiveRunState> = _runState.asStateFlow()

    private var demoJob: Job? = null
    private var lastLocation: Location? = null
    private var lastSpeedMs: Float = 0f
    private var latestLongAccel: Float = 0f
    private var latestLatAccel: Float = 0f
    private var sensorsActive = false

    private val sensorManager by lazy {
        context.getSystemService(Context.SENSOR_SERVICE) as SensorManager
    }
    private val locationManager by lazy {
        context.getSystemService(Context.LOCATION_SERVICE) as LocationManager
    }

    private val sensorListener = object : SensorEventListener {
        override fun onSensorChanged(event: SensorEvent) {
            if (event.sensor.type == Sensor.TYPE_LINEAR_ACCELERATION) {
                // Low-pass filter to reduce phone mount vibration noise
                latestLatAccel = latestLatAccel * 0.7f + event.values[0] * 0.3f
                latestLongAccel = latestLongAccel * 0.7f + event.values[1] * 0.3f
            }
        }
        override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) = Unit
    }

    private val locationListener = LocationListener { location ->
        val nowMs = System.currentTimeMillis()
        val prev = lastLocation
        val distKm = if (prev != null) prev.distanceTo(location) / 1000f else 0f
        val dtSec = if (prev != null) ((location.time - prev.time) / 1000f).coerceAtLeast(0.2f) else 1f
        val speedMs = if (location.hasSpeed()) location.speed else (distKm * 1000f / dtSec)
        val gpsAccel = (speedMs - lastSpeedMs) / dtSec
        val blendedAccel = if (sensorsActive) (gpsAccel * 0.65f + latestLongAccel * 0.35f) else gpsAccel

        lastLocation = location
        lastSpeedMs = speedMs

        val sample = TelemetrySample(
            timestampMs = nowMs,
            speedKmh = (speedMs * 3.6f).coerceAtLeast(0f),
            longitudinalAccelMs2 = blendedAccel,
            lateralAccelMs2 = latestLatAccel,
            distanceDeltaKm = distKm
        )
        val p = repository.profile.value
        val base = scoringEngine.onSample(
            sample = sample,
            isDemoMode = false,
            rivals = repository.leaderboard.value,
            targetRivalId = p.targetRivalId
        )
        _runState.value = enrichWithSectorAndObd(base, sample.timestampMs, location.latitude, location.longitude)
    }

    fun startRun(tripType: TripType = _runState.value.tripType) {
        stopTelemetry()
        val profile = repository.profile.value
        val nowMs = System.currentTimeMillis()
        sectorEngine.reset()
        _runState.value = scoringEngine.start(
            nowMs = nowMs,
            isDemoMode = profile.demoMode,
            rivals = repository.leaderboard.value,
            targetRivalId = profile.targetRivalId,
            tripType = tripType
        ).copy(currentSector = 1, totalSectors = sectorEngine.totalSectors)
        if (profile.demoMode) {
            startDemoTelemetry()
        } else {
            startRealTelemetry()
        }
    }

    fun setTripType(tripType: TripType) {
        _runState.value = _runState.value.copy(tripType = tripType)
    }

    fun dismissLastTripReport() {
        _runState.value = _runState.value.copy(
            status = RunStatus.IDLE,
            lastTrip = null,
            eventMessage = "Tap Start Drive to begin tracking"
        )
    }

    fun finishRun(): TripRecord? {
        if (_runState.value.status != RunStatus.ACTIVE) return null
        stopTelemetry()
        val profile = repository.profile.value
        val (finalState, record) = scoringEngine.finish(
            nowMs = System.currentTimeMillis(),
            isDemoMode = profile.demoMode,
            rivals = repository.leaderboard.value,
            targetRivalId = profile.targetRivalId,
            previousBestScore = profile.bestScore
        )
        _runState.value = finalState
        scope.launch { repository.saveTrip(record) }
        return record
    }

    fun toggleRun(): TripRecord? {
        return if (_runState.value.status == RunStatus.ACTIVE) {
            finishRun()
        } else {
            startRun()
            null
        }
    }

    fun setDemoMode(enabled: Boolean) {
        scope.launch {
            repository.updateProfile { it.copy(demoMode = enabled) }
        }
        _runState.value = _runState.value.copy(isDemoMode = enabled)
        if (_runState.value.status == RunStatus.ACTIVE) {
            stopTelemetry()
            if (enabled) startDemoTelemetry() else startRealTelemetry()
        }
    }

    fun setTargetRival(rivalId: String) {
        val rival = repository.leaderboard.value.firstOrNull { it.id == rivalId }
        scope.launch {
            repository.updateProfile { it.copy(targetRivalId = rivalId) }
        }
        if (rival != null) {
            _runState.value = _runState.value.copy(
                targetRivalCallsign = rival.callsign,
                targetRivalScore = rival.bestScore
            )
        }
    }

    private fun startDemoTelemetry() {
        simulator.reset()
        demoJob = scope.launch {
            while (true) {
                delay(500L)
                val sample = simulator.nextSample(System.currentTimeMillis(), dtSec = 0.5f)
                val p = repository.profile.value
                val base = scoringEngine.onSample(
                    sample = sample,
                    isDemoMode = true,
                    rivals = repository.leaderboard.value,
                    targetRivalId = p.targetRivalId
                )
                _runState.value = enrichWithSectorAndObd(base, sample.timestampMs)
            }
        }
    }

    private fun enrichWithSectorAndObd(
        state: LiveRunState,
        nowMs: Long,
        latitude: Double? = null,
        longitude: Double? = null
    ): LiveRunState {
        val completed = sectorEngine.onProgress(state.distanceKm, state.score, latitude, longitude)
        return state.copy(
            currentSector = sectorEngine.getCurrentSectorIndex(),
            totalSectors = sectorEngine.totalSectors,
            sectorDeltaPts = sectorEngine.liveGhostDelta(),
            lastSectorLabel = completed?.label ?: _runState.value.lastSectorLabel,
            obdRegenKw = null,
            obdBatterySocPct = null
        )
    }

    @SuppressLint("MissingPermission")
    private fun startRealTelemetry() {
        lastLocation = null
        lastSpeedMs = 0f
        val linearAccel = sensorManager.getDefaultSensor(Sensor.TYPE_LINEAR_ACCELERATION)
        if (linearAccel != null) {
            sensorManager.registerListener(sensorListener, linearAccel, SensorManager.SENSOR_DELAY_GAME)
            sensorsActive = true
        }
        runCatching {
            locationManager.requestLocationUpdates(
                LocationManager.GPS_PROVIDER,
                500L,
                1f,
                locationListener,
                Looper.getMainLooper()
            )
        }.onFailure {
            // Fall back cleanly to simulator if location permission isn't granted yet
            startDemoTelemetry()
        }
    }

    private fun stopTelemetry() {
        demoJob?.cancel()
        demoJob = null
        if (sensorsActive) {
            sensorManager.unregisterListener(sensorListener)
            sensorsActive = false
        }
        runCatching { locationManager.removeUpdates(locationListener) }
    }
}
