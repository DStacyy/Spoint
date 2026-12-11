package com.belajar.spoint.tracking

import android.annotation.SuppressLint
import android.content.Context
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.location.Location
import android.location.LocationListener
import android.location.LocationManager
import android.os.Bundle
import android.os.Looper
import com.belajar.spoint.data.Formatters
import com.belajar.spoint.data.FunFactProvider
import com.belajar.spoint.data.SettingsStore
import com.belajar.spoint.data.WorkoutDatabaseHelper
import com.belajar.spoint.model.KmSplit
import com.belajar.spoint.model.LiveWorkoutSnapshot
import com.belajar.spoint.model.SportType
import com.belajar.spoint.model.WorkoutSession
import com.belajar.spoint.model.WorkoutState
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlin.math.sqrt

class WorkoutTrackerEngine private constructor(private val appContext: Context) {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private val locationManager = appContext.getSystemService(Context.LOCATION_SERVICE) as LocationManager
    private val sensorManager = appContext.getSystemService(Context.SENSOR_SERVICE) as SensorManager
    private val dbHelper = WorkoutDatabaseHelper(appContext)
    private val settingsStore = SettingsStore(appContext)

    private val _snapshot = MutableStateFlow(LiveWorkoutSnapshot())
    val snapshot: StateFlow<LiveWorkoutSnapshot> = _snapshot.asStateFlow()

    private var timerJob: Job? = null
    private var isLocationListening = false
    private var isSensorListening = false

    private var lastValidLocation: Location? = null
    private var lastGpsUpdateMillis: Long = 0L
    private var lastMotionMillis: Long = 0L
    private var lowActivitySeconds: Int = 0
    private var consecutiveMotionSamples: Int = 0

    private var nextSplitTargetMeters: Double = 1000.0
    private var lastSplitMovingSeconds: Long = 0L
    private val completedSplits = mutableListOf<KmSplit>()

    // Gravity filter fallback for devices without TYPE_LINEAR_ACCELERATION
    private val gravity = FloatArray(3)
    private var usingRawAccel = false

    private val locationListener = object : LocationListener {
        override fun onLocationChanged(location: Location) {
            handleNewLocation(location)
        }

        @Deprecated("Deprecated in Java")
        override fun onStatusChanged(provider: String?, status: Int, extras: Bundle?) {}
        override fun onProviderEnabled(provider: String) {}
        override fun onProviderDisabled(provider: String) {
            _snapshot.update { it.copy(gpsReady = false, gpsAccuracyMeters = null) }
        }
    }

    private val sensorListener = object : SensorEventListener {
        override fun onSensorChanged(event: SensorEvent) {
            val sensitivity = settingsStore.sensitivity.value
            val magnitude = if (usingRawAccel) {
                val alpha = 0.8f
                gravity[0] = alpha * gravity[0] + (1 - alpha) * event.values[0]
                gravity[1] = alpha * gravity[1] + (1 - alpha) * event.values[1]
                gravity[2] = alpha * gravity[2] + (1 - alpha) * event.values[2]
                val lx = event.values[0] - gravity[0]
                val ly = event.values[1] - gravity[1]
                val lz = event.values[2] - gravity[2]
                sqrt(lx * lx + ly * ly + lz * lz)
            } else {
                val x = event.values[0]
                val y = event.values[1]
                val z = event.values[2]
                sqrt(x * x + y * y + z * z)
            }

            if (magnitude > sensitivity.accelThreshold) {
                lastMotionMillis = System.currentTimeMillis()
                consecutiveMotionSamples++
            } else {
                consecutiveMotionSamples = 0
            }
        }

        override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) {}
    }

    fun selectSportType(sportType: SportType) {
        if (_snapshot.value.state == WorkoutState.IDLE) {
            _snapshot.update { it.copy(sportType = sportType) }
        }
    }

    fun setAutoSwitchEnabled(enabled: Boolean) {
        _snapshot.update { current ->
            if (current.lockModeEnabled) current else current.copy(autoSwitchEnabled = enabled)
        }
    }

    fun setLockModeEnabled(enabled: Boolean) {
        _snapshot.update { current ->
            if (enabled) {
                current.copy(lockModeEnabled = true, autoSwitchEnabled = true)
            } else {
                current.copy(lockModeEnabled = false)
            }
        }
    }

    @SuppressLint("MissingPermission")
    fun startGpsWarmup() {
        if (isLocationListening) return
        runCatching {
            if (locationManager.isProviderEnabled(LocationManager.GPS_PROVIDER)) {
                locationManager.requestLocationUpdates(
                    LocationManager.GPS_PROVIDER,
                    1500L,
                    1f,
                    locationListener,
                    Looper.getMainLooper()
                )
                isLocationListening = true
            }
        }
    }

    fun stopGpsWarmupIfIdle() {
        if (_snapshot.value.state == WorkoutState.IDLE && isLocationListening) {
            runCatching { locationManager.removeUpdates(locationListener) }
            isLocationListening = false
        }
    }

    @SuppressLint("MissingPermission")
    fun startWorkout(sportType: SportType, autoSwitch: Boolean) {
        val now = System.currentTimeMillis()
        lastValidLocation = null
        lastGpsUpdateMillis = 0L
        lastMotionMillis = now
        lowActivitySeconds = 0
        consecutiveMotionSamples = 0
        nextSplitTargetMeters = 1000.0
        lastSplitMovingSeconds = 0L
        completedSplits.clear()

        _snapshot.value = LiveWorkoutSnapshot(
            sportType = sportType,
            state = WorkoutState.RUNNING,
            autoSwitchEnabled = autoSwitch,
            lockModeEnabled = false,
            startTimeMillis = now,
            gpsAccuracyMeters = _snapshot.value.gpsAccuracyMeters,
            gpsReady = _snapshot.value.gpsReady
        )

        ensureLocationUpdatesActive()
        startSensors()
        startTimer()
    }

    fun pauseManual() {
        val current = _snapshot.value
        if (current.lockModeEnabled) return
        if (current.state == WorkoutState.RUNNING || current.state == WorkoutState.PAUSED_AUTO) {
            _snapshot.update { it.copy(state = WorkoutState.PAUSED_MANUAL, currentSpeedKmh = 0.0) }
        }
    }

    fun resumeManual() {
        val current = _snapshot.value
        if (current.lockModeEnabled && current.state != WorkoutState.PAUSED_MANUAL) return
        if (current.state == WorkoutState.PAUSED_MANUAL || current.state == WorkoutState.PAUSED_AUTO) {
            lastValidLocation = null // avoid jump across pause gap
            lastMotionMillis = System.currentTimeMillis()
            lowActivitySeconds = 0
            _snapshot.update { it.copy(state = WorkoutState.RUNNING) }
        }
    }

    fun finishWorkout(): WorkoutSession? {
        val current = _snapshot.value
        if (current.state == WorkoutState.IDLE) return null

        timerJob?.cancel()
        timerJob = null
        stopSensors()

        val endMillis = System.currentTimeMillis()
        val finalSplits = completedSplits.toMutableList()
        val completedDistance = (completedSplits.size) * 1000.0
        val remainingMeters = (current.distanceMeters - completedDistance).coerceAtLeast(0.0)
        val remainingSeconds = (current.movingSeconds - lastSplitMovingSeconds).coerceAtLeast(1L)

        if (remainingMeters >= 150.0) {
            val speedKmh = (remainingMeters / 1000.0) / (remainingSeconds / 3600.0)
            finalSplits.add(
                KmSplit(
                    kmIndex = completedSplits.size + 1,
                    durationSeconds = remainingSeconds,
                    avgSpeedKmh = speedKmh,
                    paceSecondsPerKm = Formatters.speedToPaceSeconds(speedKmh),
                    isPartial = true
                )
            )
        }

        val avgSpeed = if (current.movingSeconds > 0) {
            (current.distanceMeters / 1000.0) / (current.movingSeconds / 3600.0)
        } else 0.0

        val funFact = FunFactProvider.generate(current.distanceMeters)
        val session = WorkoutSession(
            title = Formatters.defaultSessionTitle(current.sportType, current.startTimeMillis),
            sportType = current.sportType,
            startTimeMillis = current.startTimeMillis,
            endTimeMillis = endMillis,
            movingSeconds = current.movingSeconds,
            elapsedSeconds = current.elapsedSeconds,
            distanceMeters = current.distanceMeters,
            avgSpeedKmh = avgSpeed,
            maxSpeedKmh = current.maxSpeedKmh.coerceAtLeast(avgSpeed),
            splits = finalSplits,
            funFactText = funFact.text,
            funFactCategory = funFact.category
        )

        val insertedId = dbHelper.insertSession(session)
        _snapshot.value = LiveWorkoutSnapshot(
            sportType = current.sportType,
            gpsAccuracyMeters = current.gpsAccuracyMeters,
            gpsReady = current.gpsReady
        )
        return session.copy(id = insertedId)
    }

    @SuppressLint("MissingPermission")
    private fun ensureLocationUpdatesActive() {
        if (isLocationListening) {
            runCatching { locationManager.removeUpdates(locationListener) }
            isLocationListening = false
        }
        runCatching {
            if (locationManager.isProviderEnabled(LocationManager.GPS_PROVIDER)) {
                locationManager.requestLocationUpdates(
                    LocationManager.GPS_PROVIDER,
                    1000L,
                    1f,
                    locationListener,
                    Looper.getMainLooper()
                )
                isLocationListening = true
            }
        }
    }

    private fun startSensors() {
        if (isSensorListening) return
        val linear = sensorManager.getDefaultSensor(Sensor.TYPE_LINEAR_ACCELERATION)
        val sensor = if (linear != null) {
            usingRawAccel = false
            linear
        } else {
            usingRawAccel = true
            sensorManager.getDefaultSensor(Sensor.TYPE_ACCELEROMETER)
        }
        if (sensor != null) {
            sensorManager.registerListener(sensorListener, sensor, SensorManager.SENSOR_DELAY_NORMAL)
            isSensorListening = true
        }
    }

    private fun stopSensors() {
        if (isSensorListening) {
            sensorManager.unregisterListener(sensorListener)
            isSensorListening = false
        }
    }

    private fun startTimer() {
        timerJob?.cancel()
        timerJob = scope.launch {
            while (true) {
                delay(1000L)
                onTimerTick()
            }
        }
    }

    private fun onTimerTick() {
        val current = _snapshot.value
        if (current.state == WorkoutState.IDLE) return

        val now = System.currentTimeMillis()
        val elapsed = ((now - current.startTimeMillis) / 1000L).coerceAtLeast(0L)
        val sensitivity = settingsStore.sensitivity.value
        val speedThreshold = if (current.sportType == SportType.CYCLING) 3.5 else 2.0

        val gpsFresh = (now - lastGpsUpdateMillis) <= 6000L
        val isGpsMoving = gpsFresh && current.currentSpeedKmh >= speedThreshold
        val isSensorMoving = (now - lastMotionMillis) <= (sensitivity.pauseDelaySeconds * 1000L)

        var nextState = current.state
        var nextSpeed = current.currentSpeedKmh

        if (current.autoSwitchEnabled || current.lockModeEnabled) {
            when (current.state) {
                WorkoutState.RUNNING -> {
                    if (!isGpsMoving && !isSensorMoving) {
                        lowActivitySeconds++
                        if (lowActivitySeconds >= sensitivity.pauseDelaySeconds) {
                            nextState = WorkoutState.PAUSED_AUTO
                            nextSpeed = 0.0
                        }
                    } else {
                        lowActivitySeconds = 0
                    }
                }
                WorkoutState.PAUSED_AUTO -> {
                    if (isGpsMoving || (consecutiveMotionSamples >= 3)) {
                        nextState = WorkoutState.RUNNING
                        lowActivitySeconds = 0
                        lastValidLocation = null
                    }
                }
                else -> Unit
            }
        }

        val nextMoving = if (nextState == WorkoutState.RUNNING) current.movingSeconds + 1L else current.movingSeconds
        val nextAvg = if (nextMoving > 0) {
            (current.distanceMeters / 1000.0) / (nextMoving / 3600.0)
        } else 0.0

        _snapshot.update {
            it.copy(
                state = nextState,
                movingSeconds = nextMoving,
                elapsedSeconds = elapsed,
                currentSpeedKmh = nextSpeed,
                avgSpeedKmh = nextAvg
            )
        }
    }

    private fun handleNewLocation(location: Location) {
        val accuracy = if (location.hasAccuracy()) location.accuracy else 99f
        val isReady = accuracy <= 25f
        _snapshot.update { it.copy(gpsAccuracyMeters = accuracy, gpsReady = isReady) }

        val current = _snapshot.value
        if (current.state != WorkoutState.RUNNING) {
            if (current.state == WorkoutState.PAUSED_AUTO && location.hasSpeed()) {
                val kmh = (location.speed * 3.6).toDouble()
                _snapshot.update { it.copy(currentSpeedKmh = kmh) }
                lastGpsUpdateMillis = System.currentTimeMillis()
            }
            return
        }

        if (accuracy > 25f) return

        val now = System.currentTimeMillis()
        lastGpsUpdateMillis = now

        val prev = lastValidLocation
        if (prev == null) {
            lastValidLocation = location
            return
        }

        val deltaMeters = prev.distanceTo(location).toDouble()
        val deltaSeconds = ((location.time - prev.time) / 1000.0).coerceAtLeast(0.5)

        // Filter out GPS jitter when stationary and unrealistic teleports
        val maxRealisticKmh = if (current.sportType == SportType.CYCLING) 85.0 else 32.0
        val impliedKmh = (deltaMeters / 1000.0) / (deltaSeconds / 3600.0)

        if (deltaMeters < 2.0 || impliedKmh > maxRealisticKmh) {
            if (location.hasSpeed()) {
                val gpsKmh = (location.speed * 3.6).toDouble().coerceAtMost(maxRealisticKmh)
                _snapshot.update { it.copy(currentSpeedKmh = gpsKmh) }
            }
            return
        }

        lastValidLocation = location
        val instantKmh = if (location.hasSpeed() && location.speed > 0.3f) {
            (location.speed * 3.6).toDouble().coerceAtMost(maxRealisticKmh)
        } else {
            impliedKmh
        }

        val newDistance = current.distanceMeters + deltaMeters
        val newMax = maxOf(current.maxSpeedKmh, instantKmh)

        // Record 1km splits
        while (newDistance >= nextSplitTargetMeters) {
            val splitDuration = (current.movingSeconds - lastSplitMovingSeconds).coerceAtLeast(1L)
            val splitSpeedKmh = 1.0 / (splitDuration / 3600.0)
            completedSplits.add(
                KmSplit(
                    kmIndex = completedSplits.size + 1,
                    durationSeconds = splitDuration,
                    avgSpeedKmh = splitSpeedKmh,
                    paceSecondsPerKm = Formatters.speedToPaceSeconds(splitSpeedKmh),
                    isPartial = false
                )
            )
            lastSplitMovingSeconds = current.movingSeconds
            nextSplitTargetMeters += 1000.0
        }

        _snapshot.update {
            it.copy(
                distanceMeters = newDistance,
                currentSpeedKmh = instantKmh,
                maxSpeedKmh = newMax,
                splits = completedSplits.toList()
            )
        }
    }

    companion object {
        @Volatile
        private var instance: WorkoutTrackerEngine? = null

        fun getInstance(context: Context): WorkoutTrackerEngine {
            return instance ?: synchronized(this) {
                instance ?: WorkoutTrackerEngine(context.applicationContext).also { instance = it }
            }
        }
    }
}
