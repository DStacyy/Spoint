package com.belajar.spoint.data

import java.util.Locale
import kotlin.math.abs

data class FunFactResult(
    val text: String,
    val category: String
)

private data class DistanceLandmark(
    val name: String,
    val meters: Double,
    val category: String,
    val verb: String
)

object FunFactProvider {
    private val landmarks = listOf(
        DistanceLandmark("tinggi Monas Jakarta", 132.0, "monument", "mendaki"),
        DistanceLandmark("panjang lintasan lari standar 400m", 400.0, "track", "mengelilingi"),
        DistanceLandmark("panjang Jembatan Ampera Palembang", 1177.0, "bridge", "melintasi"),
        DistanceLandmark("ketinggian puncak Gunung Bromo", 2329.0, "mountain", "mendaki"),
        DistanceLandmark("ketinggian puncak Gunung Semeru", 3676.0, "mountain", "mendaki"),
        DistanceLandmark("panjang Sirkuit Mandalika", 4310.0, "track", "mengelilingi"),
        DistanceLandmark("panjang Jembatan Suramadu", 5438.0, "bridge", "melintasi"),
        DistanceLandmark("ketinggian puncak Gunung Everest", 8848.0, "mountain", "mendaki"),
        DistanceLandmark("jarak lari 10K standar", 10000.0, "track", "menempuh"),
        DistanceLandmark("panjang Half Marathon", 21097.0, "track", "menuntaskan"),
        DistanceLandmark("lebar Selat Sunda", 26000.0, "bridge", "menyeberangi"),
        DistanceLandmark("jarak Full Marathon", 42195.0, "track", "menuntaskan"),
        DistanceLandmark("panjang Terowongan Channel Inggris–Prancis", 50450.0, "bridge", "menyusuri"),
        DistanceLandmark("ketinggian batas luar angkasa (Garis Kármán)", 100000.0, "space", "menuju")
    )

    fun generate(distanceMeters: Double): FunFactResult {
        if (distanceMeters < 100.0) {
            return FunFactResult(
                text = "Langkah awal yang bagus! Setiap meter yang kamu tempuh hari ini tetap berarti.",
                category = "track"
            )
        }

        // Pick a landmark where ratio is ideally between 0.5x and 4.0x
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

        val text = when {
            ratio in 0.92..1.08 -> {
                "Jarak $formattedKm km hampir tepat setara dengan ${chosen.verb} ${chosen.name}!"
            }
            ratio < 1.0 -> {
                val percent = (ratio * 100).toInt().coerceIn(1, 99)
                "Jarak $formattedKm km sudah mencapai $percent% dari ${chosen.name}."
            }
            else -> {
                val formattedRatio = String.format(Locale("id", "ID"), "%.1f", ratio)
                "Jarak $formattedKm km setara dengan ${formattedRatio}x ${chosen.verb} ${chosen.name}!"
            }
        }

        return FunFactResult(text = text, category = chosen.category)
    }
}
