package com.belajar.spoint.model

enum class SportType(val label: String) {
    CYCLING("Bersepeda"),
    RUNNING("Berlari")
}

enum class WorkoutState {
    IDLE,
    RUNNING,
    PAUSED_MANUAL,
    PAUSED_AUTO
}

enum class ThemeMode(val label: String) {
    SYSTEM("Ikuti Sistem"),
    LIGHT("Mode Terang"),
    DARK("Mode Gelap")
}

enum class AutoSwitchSensitivity(
    val label: String,
    val description: String,
    val pauseDelaySeconds: Int,
    val accelThreshold: Float
) {
    SENSITIVE("Sensitif", "Cepat auto-pause saat berhenti sebentar", 3, 0.7f),
    NORMAL("Normal", "Seimbang untuk lari dan bersepeda", 4, 1.0f),
    RELAXED("Santai", "Toleransi lebih lama sebelum auto-pause", 7, 1.3f)
}

data class KmSplit(
    val kmIndex: Int,
    val durationSeconds: Long,
    val avgSpeedKmh: Double,
    val paceSecondsPerKm: Long,
    val isPartial: Boolean = false
)

data class WorkoutSession(
    val id: Long = 0L,
    val title: String,
    val sportType: SportType,
    val startTimeMillis: Long,
    val endTimeMillis: Long,
    val movingSeconds: Long,
    val elapsedSeconds: Long,
    val distanceMeters: Double,
    val avgSpeedKmh: Double,
    val maxSpeedKmh: Double,
    val splits: List<KmSplit>,
    val funFactText: String,
    val funFactCategory: String
)

data class LiveWorkoutSnapshot(
    val sportType: SportType = SportType.CYCLING,
    val state: WorkoutState = WorkoutState.IDLE,
    val autoSwitchEnabled: Boolean = true,
    val lockModeEnabled: Boolean = false,
    val startTimeMillis: Long = 0L,
    val movingSeconds: Long = 0L,
    val elapsedSeconds: Long = 0L,
    val distanceMeters: Double = 0.0,
    val currentSpeedKmh: Double = 0.0,
    val avgSpeedKmh: Double = 0.0,
    val maxSpeedKmh: Double = 0.0,
    val gpsAccuracyMeters: Float? = null,
    val gpsReady: Boolean = false,
    val splits: List<KmSplit> = emptyList()
)
