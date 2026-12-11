package com.belajar.spoint.data

import com.belajar.spoint.model.AppLanguage
import java.util.Locale
import kotlin.math.abs

data class FunFactResult(
    val text: String,
    val category: String
)

private data class DistanceLandmark(
    val nameId: String,
    val nameEn: String,
    val meters: Double,
    val category: String,
    val verbId: String,
    val verbEn: String
)

object FunFactProvider {
    private val landmarks = listOf(
        DistanceLandmark("tinggi Monas Jakarta", "the height of Jakarta's Monas Monument", 132.0, "monument", "mendaki", "climbing"),
        DistanceLandmark("panjang lintasan lari standar 400m", "a standard 400m running track", 400.0, "track", "mengelilingi", "lapping"),
        DistanceLandmark("panjang Jembatan Ampera Palembang", "the length of Ampera Bridge", 1177.0, "bridge", "melintasi", "crossing"),
        DistanceLandmark("ketinggian puncak Gunung Bromo", "the elevation of Mount Bromo", 2329.0, "mountain", "mendaki", "climbing"),
        DistanceLandmark("ketinggian puncak Gunung Semeru", "the elevation of Mount Semeru", 3676.0, "mountain", "mendaki", "climbing"),
        DistanceLandmark("panjang Sirkuit Mandalika", "the Mandalika Circuit lap", 4310.0, "track", "mengelilingi", "lapping"),
        DistanceLandmark("panjang Jembatan Suramadu", "the length of Suramadu Bridge", 5438.0, "bridge", "melintasi", "crossing"),
        DistanceLandmark("ketinggian puncak Gunung Everest", "the height of Mount Everest", 8848.0, "mountain", "mendaki", "climbing"),
        DistanceLandmark("jarak lari 10K standar", "a standard 10K run", 10000.0, "track", "menempuh", "completing"),
        DistanceLandmark("panjang Half Marathon", "a Half Marathon distance", 21097.0, "track", "menuntaskan", "completing"),
        DistanceLandmark("lebar Selat Sunda", "the width of Sunda Strait", 26000.0, "bridge", "menyeberangi", "crossing"),
        DistanceLandmark("jarak Full Marathon", "a Full Marathon distance", 42195.0, "track", "menuntaskan", "completing"),
        DistanceLandmark("panjang Terowongan Channel Inggris–Prancis", "the Channel Tunnel length", 50450.0, "bridge", "menyusuri", "traversing"),
        DistanceLandmark("ketinggian batas luar angkasa (Garis Kármán)", "the Kármán line into space", 100000.0, "space", "menuju", "reaching")
    )

    fun generate(
        distanceMeters: Double,
        lang: AppLanguage = AppLanguage.INDONESIAN
    ): FunFactResult {
        if (distanceMeters < 100.0) {
            return FunFactResult(
                text = when (lang) {
                    AppLanguage.INDONESIAN -> "Langkah awal yang bagus! Setiap meter yang kamu tempuh hari ini tetap berarti."
                    AppLanguage.ENGLISH -> "Great first step! Every single meter you covered today still counts."
                },
                category = "track"
            )
        }

        val candidates = landmarks.filter {
            val ratio = distanceMeters / it.meters
            ratio in 0.45..4.5
        }

        val chosen = if (candidates.isNotEmpty()) {
            candidates.minByOrNull { abs((distanceMeters / it.meters) - 1.5) }!!
        } else {
            landmarks.minByOrNull { abs(distanceMeters - it.meters) }!!
        }

        val ratio = distanceMeters / chosen.meters
        val formattedKm = Formatters.formatDistanceKm(distanceMeters)

        val text = when (lang) {
            AppLanguage.INDONESIAN -> when {
                ratio in 0.92..1.08 ->
                    "Jarak $formattedKm km hampir tepat setara dengan ${chosen.verbId} ${chosen.nameId}!"
                ratio < 1.0 -> {
                    val percent = (ratio * 100).toInt().coerceIn(1, 99)
                    "Jarak $formattedKm km sudah mencapai $percent% dari ${chosen.nameId}."
                }
                else -> {
                    val formattedRatio = String.format(Locale.forLanguageTag("id-ID"), "%.1f", ratio)
                    "Jarak $formattedKm km setara dengan ${formattedRatio}x ${chosen.verbId} ${chosen.nameId}!"
                }
            }
            AppLanguage.ENGLISH -> when {
                ratio in 0.92..1.08 ->
                    "$formattedKm km is almost equal to ${chosen.verbEn} ${chosen.nameEn}!"
                ratio < 1.0 -> {
                    val percent = (ratio * 100).toInt().coerceIn(1, 99)
                    "$formattedKm km already covers $percent% of ${chosen.nameEn}."
                }
                else -> {
                    val formattedRatio = String.format(Locale.US, "%.1f", ratio)
                    "$formattedKm km is equivalent to ${formattedRatio}x ${chosen.verbEn} ${chosen.nameEn}!"
                }
            }
        }

        return FunFactResult(text = text, category = chosen.category)
    }
}
