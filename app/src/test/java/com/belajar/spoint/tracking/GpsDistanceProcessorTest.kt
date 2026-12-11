package com.belajar.spoint.tracking

import com.belajar.spoint.data.Formatters
import com.belajar.spoint.model.SportType
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class GpsDistanceProcessorTest {

    // 1 degree of latitude is ~111,111 meters
    private fun metersToLatDelta(meters: Double): Double = meters / 111111.0

    @Test
    fun linear500mRun_withOfflineAccuracyFluctuations_tracksAccurately() {
        val processor = GpsDistanceProcessor()
        val baseLat = -6.200000
        val baseLon = 106.816666
        val startTime = 1_700_000_000_000L

        // Simulate 240 seconds (4 minutes) of running 500 meters (~2.08 m/s = ~7.5 km/h = 8:00/km pace)
        // Accuracy fluctuates between 14m and 38m (typical offline GPS on Helio G96)
        val steps = 120 // every 2 seconds -> ~4.17m per step
        var lat = baseLat
        val stepMeters = 500.0 / steps

        processor.process(
            GpsSample(lat, baseLon, startTime, accuracyMeters = 18f),
            SportType.RUNNING, isRunning = true, currentMovingSeconds = 0L, existingSplitsCount = 0
        )

        var previousTotal = 0.0
        for (i in 1..steps) {
            lat += metersToLatDelta(stepMeters)
            val accuracy = if (i % 3 == 0) 36f else if (i % 2 == 0) 27f else 15f
            val update = processor.process(
                GpsSample(
                    latitude = lat,
                    longitude = baseLon,
                    timeMillis = startTime + i * 2000L,
                    accuracyMeters = accuracy,
                    speedMetersPerSec = (stepMeters / 2.0).toFloat()
                ),
                SportType.RUNNING,
                isRunning = true,
                currentMovingSeconds = i * 2L,
                existingSplitsCount = 0
            )
            // Verify monotonic linear increase
            assertTrue("Distance should increase linearly at step $i", update.totalDistanceMeters > previousTotal)
            previousTotal = update.totalDistanceMeters
        }

        assertEquals(500.0, processor.totalDistanceMeters, 3.0)
        val avgKmh = (processor.totalDistanceMeters / 1000.0) / (240.0 / 3600.0)
        val paceSec = Formatters.speedToPaceSeconds(avgKmh)
        // 500m in 4 min = 8:00 /km (480s)
        assertTrue("Pace should be ~480s/km, was $paceSec", paceSec in 475..485)
    }

    @Test
    fun stationaryJitter_belowThreshold_isIgnored() {
        val processor = GpsDistanceProcessor()
        val baseLat = -6.200000
        val baseLon = 106.816666
        val t0 = 1_700_000_000_000L

        processor.process(GpsSample(baseLat, baseLon, t0, 12f), SportType.RUNNING, true, 0L, 0)
        // 0.6m jitter
        processor.process(
            GpsSample(baseLat + metersToLatDelta(0.6), baseLon, t0 + 2000L, 12f),
            SportType.RUNNING, true, 2L, 0
        )
        assertEquals(0.0, processor.totalDistanceMeters, 0.001)
    }

    @Test
    fun teleportSpike_reanchors_soNextPointsStillCount() {
        val processor = GpsDistanceProcessor()
        val baseLat = -6.200000
        val baseLon = 106.816666
        val t0 = 1_700_000_000_000L

        processor.process(GpsSample(baseLat, baseLon, t0, 12f), SportType.RUNNING, true, 0L, 0)
        // Impossible 500m jump in 1s (1800 km/h) with good accuracy -> rejected, but re-anchored
        processor.process(
            GpsSample(baseLat + metersToLatDelta(500.0), baseLon, t0 + 1000L, 15f),
            SportType.RUNNING, true, 1L, 0
        )
        assertEquals(0.0, processor.totalDistanceMeters, 0.001)

        // Next realistic 5m step in 2s from the new anchor must be counted (not stuck!)
        processor.process(
            GpsSample(baseLat + metersToLatDelta(505.0), baseLon, t0 + 3000L, 15f),
            SportType.RUNNING, true, 3L, 0
        )
        assertEquals(5.0, processor.totalDistanceMeters, 0.5)
    }

    @Test
    fun oneKmRun_recordsSplitCorrectly() {
        val processor = GpsDistanceProcessor()
        val baseLat = -6.200000
        val baseLon = 106.816666
        val t0 = 1_700_000_000_000L
        var lat = baseLat
        var splitCount = 0

        processor.process(GpsSample(lat, baseLon, t0, 15f), SportType.CYCLING, true, 0L, 0)

        // 200 steps of 5.1m every 1s (~18.36 km/h) -> crosses 1000m
        for (i in 1..200) {
            lat += metersToLatDelta(5.1)
            val update = processor.process(
                GpsSample(lat, baseLon, t0 + i * 1000L, 18f, 5.1f),
                SportType.CYCLING, true, i.toLong(), splitCount
            )
            splitCount += update.newSplits.size
        }

        assertEquals(1, splitCount)
        assertTrue(processor.totalDistanceMeters >= 1000.0)
    }

    @Test
    fun singleSampleSpeedSpike_isRejectedByMedianFilter() {
        val processor = GpsDistanceProcessor()
        val baseLat = -6.200000
        val baseLon = 106.816666
        val t0 = 1_700_000_000_000L
        var lat = baseLat

        processor.process(GpsSample(lat, baseLon, t0, 12f), SportType.CYCLING, true, 0L, 0)

        // Casual cycling ~13 km/h (~3.61 m/s) with a 1-second 56 km/h (15.55 m/s) GPS glitch
        val speeds = listOf(3.6f, 3.7f, 15.55f, 3.6f, 3.5f)
        speeds.forEachIndexed { idx, spd ->
            lat += metersToLatDelta(spd.toDouble())
            processor.process(
                GpsSample(lat, baseLon, t0 + (idx + 1) * 1000L, 14f, spd),
                SportType.CYCLING, true, (idx + 1).toLong(), 0
            )
        }

        // Max speed must stay near ~13.3 km/h, NOT jump to 56 km/h
        assertTrue("Max speed should stay below 20 km/h, was ${processor.maxSpeedKmh}", processor.maxSpeedKmh < 20.0)
    }
}
