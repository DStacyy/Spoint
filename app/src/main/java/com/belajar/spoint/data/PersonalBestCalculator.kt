package com.belajar.spoint.data

import com.belajar.spoint.model.PersonalBests
import com.belajar.spoint.model.WorkoutSession

object PersonalBestCalculator {
    fun compute(sessions: List<WorkoutSession>): PersonalBests {
        if (sessions.isEmpty()) return PersonalBests()
        val totalDistance = sessions.sumOf { it.distanceMeters }
        val maxDistance = sessions.maxOf { it.distanceMeters }
        val maxSpeed = sessions.maxOf { it.maxSpeedKmh }
        val fastestKm = sessions
            .flatMap { it.splits }
            .filter { !it.isPartial && it.durationSeconds > 0L }
            .minOfOrNull { it.durationSeconds }

        return PersonalBests(
            totalSessions = sessions.size,
            totalDistanceMeters = totalDistance,
            maxDistanceMeters = maxDistance,
            maxSpeedKmh = maxSpeed,
            fastestKmSeconds = fastestKm
        )
    }
}
