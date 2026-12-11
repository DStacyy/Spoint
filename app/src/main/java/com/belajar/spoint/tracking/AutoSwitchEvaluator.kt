package com.belajar.spoint.tracking

import com.belajar.spoint.model.AutoSwitchSensitivity
import com.belajar.spoint.model.SportType
import com.belajar.spoint.model.WorkoutState

data class AutoSwitchDecision(
    val nextState: WorkoutState,
    val nextLowActivitySeconds: Int,
    val triggeredAutoPause: Boolean,
    val triggeredAutoResume: Boolean
)

object AutoSwitchEvaluator {

    fun speedThresholdKmh(sportType: SportType): Double = when (sportType) {
        SportType.CYCLING -> 3.5
        SportType.RUNNING -> 2.0
        SportType.WALKING -> 1.2
    }

    fun evaluate(
        currentState: WorkoutState,
        sportType: SportType,
        autoSwitchEnabled: Boolean,
        lockModeEnabled: Boolean,
        sensitivity: AutoSwitchSensitivity,
        elapsedSeconds: Long,
        currentSpeedKmh: Double,
        millisSinceGps: Long,
        millisSinceMotion: Long,
        consecutiveMotionSamples: Int,
        lowActivitySeconds: Int
    ): AutoSwitchDecision {
        if (!autoSwitchEnabled && !lockModeEnabled) {
            return AutoSwitchDecision(currentState, 0, false, false)
        }

        // Cycling start grace period (12s) so user can lock phone & put it in bag
        if (sportType == SportType.CYCLING && elapsedSeconds < 12L && currentState == WorkoutState.RUNNING) {
            return AutoSwitchDecision(WorkoutState.RUNNING, 0, false, false)
        }

        val threshold = speedThresholdKmh(sportType)
        // Tighter GPS freshness window (3.5s) prevents stale speed from delaying auto-pause
        val isGpsMoving = millisSinceGps <= 3500L && currentSpeedKmh >= threshold
        val isSensorMoving = millisSinceMotion <= 2500L

        return when (currentState) {
            WorkoutState.RUNNING -> {
                if (!isGpsMoving && !isSensorMoving) {
                    val nextLow = lowActivitySeconds + 1
                    if (nextLow >= sensitivity.pauseDelaySeconds) {
                        AutoSwitchDecision(WorkoutState.PAUSED_AUTO, nextLow, triggeredAutoPause = true, triggeredAutoResume = false)
                    } else {
                        AutoSwitchDecision(WorkoutState.RUNNING, nextLow, false, false)
                    }
                } else {
                    AutoSwitchDecision(WorkoutState.RUNNING, 0, false, false)
                }
            }
            WorkoutState.PAUSED_AUTO -> {
                if (isGpsMoving || consecutiveMotionSamples >= 3) {
                    AutoSwitchDecision(WorkoutState.RUNNING, 0, triggeredAutoPause = false, triggeredAutoResume = true)
                } else {
                    AutoSwitchDecision(WorkoutState.PAUSED_AUTO, lowActivitySeconds, false, false)
                }
            }
            else -> AutoSwitchDecision(currentState, lowActivitySeconds, false, false)
        }
    }
}
