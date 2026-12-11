package com.belajar.spoint.tracking

import com.belajar.spoint.data.Formatters
import com.belajar.spoint.model.KmSplit
import com.belajar.spoint.model.SportType
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.pow
import kotlin.math.sin
import kotlin.math.sqrt

data class GpsSample(
    val latitude: Double,
    val longitude: Double,
    val timeMillis: Long,
    val accuracyMeters: Float,
    val speedMetersPerSec: Float? = null
)

data class GpsProcessUpdate(
    val addedDistanceMeters: Double,
    val totalDistanceMeters: Double,
    val currentSpeedKmh: Double,
    val maxSpeedKmh: Double,
    val newSplits: List<KmSplit>,
    val gpsFreshUpdated: Boolean
)

/**
 * Pure Kotlin processor for offline GPS distance, speed, and 1km split calculation.
 * Shared between production tracking and lightweight JVM unit tests.
 */
class GpsDistanceProcessor {
    private var lastValidSample: GpsSample? = null
    private var nextSplitTargetMeters: Double = 1000.0
    private var lastSplitMovingSeconds: Long = 0L
    private val recentSpeeds = ArrayDeque<Double>()

    var totalDistanceMeters: Double = 0.0
        private set
    var maxSpeedKmh: Double = 0.0
        private set

    fun reset() {
        lastValidSample = null
        nextSplitTargetMeters = 1000.0
        lastSplitMovingSeconds = 0L
        recentSpeeds.clear()
        totalDistanceMeters = 0.0
        maxSpeedKmh = 0.0
    }

    fun clearAnchor() {
        lastValidSample = null
        recentSpeeds.clear()
    }

    fun process(
        sample: GpsSample,
        sportType: SportType,
        isRunning: Boolean,
        currentMovingSeconds: Long,
        existingSplitsCount: Int
    ): GpsProcessUpdate {
        val gpsFreshUpdated = sample.accuracyMeters <= 50f
        if (!isRunning || sample.accuracyMeters > 40f) {
            return GpsProcessUpdate(
                addedDistanceMeters = 0.0,
                totalDistanceMeters = totalDistanceMeters,
                currentSpeedKmh = 0.0,
                maxSpeedKmh = maxSpeedKmh,
                newSplits = emptyList(),
                gpsFreshUpdated = gpsFreshUpdated
            )
        }

        val prev = lastValidSample
        if (prev == null) {
            lastValidSample = sample
            return GpsProcessUpdate(0.0, totalDistanceMeters, 0.0, maxSpeedKmh, emptyList(), gpsFreshUpdated)
        }

        val deltaMeters = haversineMeters(
            prev.latitude, prev.longitude,
            sample.latitude, sample.longitude
        )
        val deltaSeconds = ((sample.timeMillis - prev.timeMillis) / 1000.0).coerceAtLeast(0.5)
        val maxRealisticKmh = when (sportType) {
            SportType.CYCLING -> 65.0
            SportType.RUNNING -> 35.0
            SportType.WALKING -> 14.0
        }
        val impliedKmh = (deltaMeters / 1000.0) / (deltaSeconds / 3600.0)

        if (deltaMeters < 1.2) {
            val speedKmh = sample.speedMetersPerSec?.let {
                (it * 3.6).coerceAtMost(maxRealisticKmh)
            } ?: 0.0
            return GpsProcessUpdate(0.0, totalDistanceMeters, speedKmh, maxSpeedKmh, emptyList(), gpsFreshUpdated)
        }

        if (impliedKmh > maxRealisticKmh) {
            if (sample.accuracyMeters <= 25f) {
                lastValidSample = sample
            }
            return GpsProcessUpdate(0.0, totalDistanceMeters, 0.0, maxSpeedKmh, emptyList(), gpsFreshUpdated)
        }

        lastValidSample = sample
        val instantKmh = if (sample.speedMetersPerSec != null && sample.speedMetersPerSec > 0.3f) {
            (sample.speedMetersPerSec * 3.6).coerceAtMost(maxRealisticKmh)
        } else {
            impliedKmh
        }

        totalDistanceMeters += deltaMeters
        recentSpeeds.addLast(instantKmh)
        if (recentSpeeds.size > 3) {
            recentSpeeds.removeFirst()
        }
        if (recentSpeeds.size == 3) {
            // 3-sample median rejects single-sample GPS spikes (e.g. 56 km/h glitch)
            val confirmedSpeed = recentSpeeds.sorted()[1]
            maxSpeedKmh = maxOf(maxSpeedKmh, confirmedSpeed)
        }

        val addedSplits = mutableListOf<KmSplit>()
        var splitCounter = existingSplitsCount
        while (totalDistanceMeters >= nextSplitTargetMeters) {
            val splitDuration = (currentMovingSeconds - lastSplitMovingSeconds).coerceAtLeast(1L)
            val splitSpeedKmh = 1.0 / (splitDuration / 3600.0)
            splitCounter++
            addedSplits.add(
                KmSplit(
                    kmIndex = splitCounter,
                    durationSeconds = splitDuration,
                    avgSpeedKmh = splitSpeedKmh,
                    paceSecondsPerKm = Formatters.speedToPaceSeconds(splitSpeedKmh),
                    isPartial = false
                )
            )
            lastSplitMovingSeconds = currentMovingSeconds
            nextSplitTargetMeters += 1000.0
        }

        return GpsProcessUpdate(
            addedDistanceMeters = deltaMeters,
            totalDistanceMeters = totalDistanceMeters,
            currentSpeedKmh = instantKmh,
            maxSpeedKmh = maxSpeedKmh,
            newSplits = addedSplits,
            gpsFreshUpdated = gpsFreshUpdated
        )
    }

    fun getLastSplitMovingSeconds(): Long = lastSplitMovingSeconds

    companion object {
        fun haversineMeters(lat1: Double, lon1: Double, lat2: Double, lon2: Double): Double {
            val r = 6371000.0
            val dLat = Math.toRadians(lat2 - lat1)
            val dLon = Math.toRadians(lon2 - lon1)
            val a = sin(dLat / 2).pow(2) +
                cos(Math.toRadians(lat1)) * cos(Math.toRadians(lat2)) *
                sin(dLon / 2).pow(2)
            val c = 2 * atan2(sqrt(a), sqrt(1 - a))
            return r * c
        }
    }
}
