package com.belajar.spoint.data

import com.belajar.spoint.model.AppLanguage
import com.belajar.spoint.model.SportType
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

object Formatters {
    fun formatDuration(totalSeconds: Long): String {
        val safe = totalSeconds.coerceAtLeast(0L)
        val hours = safe / 3600
        val minutes = (safe % 3600) / 60
        val seconds = safe % 60
        return if (hours > 0) {
            String.format(Locale.US, "%d:%02d:%02d", hours, minutes, seconds)
        } else {
            String.format(Locale.US, "%02d:%02d", minutes, seconds)
        }
    }

    fun formatDurationReadable(
        totalSeconds: Long,
        lang: AppLanguage = AppLanguage.INDONESIAN
    ): String {
        val safe = totalSeconds.coerceAtLeast(0L)
        val hours = safe / 3600
        val minutes = (safe % 3600) / 60
        val seconds = safe % 60
        return when (lang) {
            AppLanguage.INDONESIAN -> when {
                hours > 0 -> "${hours}j ${minutes}m"
                minutes > 0 -> "${minutes}m ${seconds}d"
                else -> "${seconds}d"
            }
            AppLanguage.ENGLISH -> when {
                hours > 0 -> "${hours}h ${minutes}m"
                minutes > 0 -> "${minutes}m ${seconds}s"
                else -> "${seconds}s"
            }
        }
    }

    fun formatDistanceKm(distanceMeters: Double): String {
        val km = (distanceMeters / 1000.0).coerceAtLeast(0.0)
        return String.format(Locale.forLanguageTag("id-ID"), "%.2f", km)
    }

    fun formatSpeedKmh(speedKmh: Double): String {
        val safe = speedKmh.coerceAtLeast(0.0)
        return String.format(Locale.forLanguageTag("id-ID"), "%.1f", safe)
    }

    fun speedUnit(lang: AppLanguage): String =
        if (lang == AppLanguage.ENGLISH) "km/h" else "km/j"

    fun speedToPaceSeconds(speedKmh: Double): Long {
        if (speedKmh <= 0.3) return 0L
        return ((3600.0 / speedKmh)).toLong().coerceAtMost(3599L)
    }

    fun formatPace(paceSecondsPerKm: Long): String {
        if (paceSecondsPerKm <= 0L) return "--:--"
        val minutes = paceSecondsPerKm / 60
        val seconds = paceSecondsPerKm % 60
        return String.format(Locale.US, "%d:%02d", minutes, seconds)
    }

    fun formatPrimaryMetric(
        sportType: SportType,
        speedKmh: Double,
        lang: AppLanguage = AppLanguage.INDONESIAN
    ): String {
        return when (sportType) {
            SportType.CYCLING -> "${formatSpeedKmh(speedKmh)} ${speedUnit(lang)}"
            SportType.RUNNING, SportType.WALKING -> "${formatPace(speedToPaceSeconds(speedKmh))} /km"
        }
    }

    fun formatDateTime(
        millis: Long,
        lang: AppLanguage = AppLanguage.INDONESIAN
    ): String {
        val locale = if (lang == AppLanguage.ENGLISH) Locale.US else Locale.forLanguageTag("id-ID")
        val pattern = if (lang == AppLanguage.ENGLISH) "EEE, MMM d, yyyy • HH:mm" else "EEE, d MMM yyyy • HH:mm"
        val sdf = SimpleDateFormat(pattern, locale)
        return sdf.format(Date(millis))
    }

    fun defaultSessionTitle(
        sportType: SportType,
        startMillis: Long,
        lang: AppLanguage = AppLanguage.INDONESIAN
    ): String {
        val cal = Calendar.getInstance().apply { timeInMillis = startMillis }
        val hour = cal.get(Calendar.HOUR_OF_DAY)
        return when (lang) {
            AppLanguage.INDONESIAN -> {
                val timeOfDay = when (hour) {
                    in 4..10 -> "Pagi"
                    in 11..14 -> "Siang"
                    in 15..18 -> "Sore"
                    else -> "Malam"
                }
                "${sportType.label(lang)} $timeOfDay"
            }
            AppLanguage.ENGLISH -> {
                val timeOfDay = when (hour) {
                    in 4..11 -> "Morning"
                    in 12..16 -> "Afternoon"
                    in 17..20 -> "Evening"
                    else -> "Night"
                }
                "$timeOfDay ${sportType.label(lang)}"
            }
        }
    }
}
