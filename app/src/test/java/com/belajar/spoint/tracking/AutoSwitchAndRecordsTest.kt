package com.belajar.spoint.tracking

import com.belajar.spoint.data.PersonalBestCalculator
import com.belajar.spoint.model.AutoSwitchSensitivity
import com.belajar.spoint.model.KmSplit
import com.belajar.spoint.model.SportType
import com.belajar.spoint.model.WorkoutSession
import com.belajar.spoint.model.WorkoutState
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class AutoSwitchAndRecordsTest {

    @Test
    fun autoPause_triggersInFourSecondsWhenStopped() {
        var state = WorkoutState.RUNNING
        var lowSec = 0
        var paused = false

        repeat(4) {
            val d = AutoSwitchEvaluator.evaluate(
                currentState = state,
                sportType = SportType.RUNNING,
                autoSwitchEnabled = true,
                lockModeEnabled = false,
                sensitivity = AutoSwitchSensitivity.NORMAL,
                elapsedSeconds = 60L,
                currentSpeedKmh = 6.0, // stale GPS speed
                millisSinceGps = 4000L, // > 3500ms stale window
                millisSinceMotion = 4000L,
                consecutiveMotionSamples = 0,
                lowActivitySeconds = lowSec
            )
            state = d.nextState
            lowSec = d.nextLowActivitySeconds
            if (d.triggeredAutoPause) paused = true
        }

        assertTrue("Auto-pause should trigger within 4 seconds of stopping", paused)
        assertEquals(WorkoutState.PAUSED_AUTO, state)
    }

    @Test
    fun cyclingStartGracePeriod_preventsPrematurePauseInFirst12Seconds() {
        val d = AutoSwitchEvaluator.evaluate(
            currentState = WorkoutState.RUNNING,
            sportType = SportType.CYCLING,
            autoSwitchEnabled = true,
            lockModeEnabled = false,
            sensitivity = AutoSwitchSensitivity.SENSITIVE,
            elapsedSeconds = 8L,
            currentSpeedKmh = 0.0,
            millisSinceGps = 8000L,
            millisSinceMotion = 8000L,
            consecutiveMotionSamples = 0,
            lowActivitySeconds = 5
        )
        assertFalse(d.triggeredAutoPause)
        assertEquals(WorkoutState.RUNNING, d.nextState)
    }

    @Test
    fun walkingThreshold_isLowerThanRunning() {
        assertTrue(
            AutoSwitchEvaluator.speedThresholdKmh(SportType.WALKING) <
                AutoSwitchEvaluator.speedThresholdKmh(SportType.RUNNING)
        )
    }

    @Test
    fun personalBests_computesMaxDistanceSpeedAndFastestFullKm() {
        val s1 = WorkoutSession(
            id = 1, title = "Lari", sportType = SportType.RUNNING,
            startTimeMillis = 1000L, endTimeMillis = 2000L,
            movingSeconds = 600, elapsedSeconds = 620,
            distanceMeters = 2200.0, avgSpeedKmh = 13.2, maxSpeedKmh = 16.5,
            splits = listOf(
                KmSplit(1, 290, 12.4, 290, isPartial = false),
                KmSplit(2, 270, 13.3, 270, isPartial = false),
                KmSplit(3, 40, 18.0, 200, isPartial = true) // partial should be ignored for fastest 1km
            ),
            funFactText = "", funFactCategory = "track"
        )
        val s2 = WorkoutSession(
            id = 2, title = "Sepeda", sportType = SportType.CYCLING,
            startTimeMillis = 3000L, endTimeMillis = 4000L,
            movingSeconds = 1200, elapsedSeconds = 1200,
            distanceMeters = 8500.0, avgSpeedKmh = 25.5, maxSpeedKmh = 34.2,
            splits = listOf(KmSplit(1, 140, 25.7, 140, isPartial = false)),
            funFactText = "", funFactCategory = "bridge"
        )

        val pb = PersonalBestCalculator.compute(listOf(s1, s2))
        assertEquals(2, pb.totalSessions)
        assertEquals(8500.0, pb.maxDistanceMeters, 0.1)
        assertEquals(34.2, pb.maxSpeedKmh, 0.1)
        assertEquals(140L, pb.fastestKmSeconds)
    }
}
