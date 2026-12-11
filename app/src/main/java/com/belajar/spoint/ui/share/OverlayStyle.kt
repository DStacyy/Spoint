package com.belajar.spoint.ui.share

enum class OverlayStylePreset(
    val label: String,
    val swatchColorArgb: Int,
    val textColorArgb: Int,
    val backdropColorArgb: Int?,
    val shadowColorArgb: Int?
) {
    WHITE_CLEAN(
        label = "Putih Bersih",
        swatchColorArgb = 0xFFFFFFFF.toInt(),
        textColorArgb = 0xFFFFFFFF.toInt(),
        backdropColorArgb = null,
        shadowColorArgb = 0x88000000.toInt()
    ),
    BLACK_CLEAN(
        label = "Hitam Bersih",
        swatchColorArgb = 0xFF1A1A1A.toInt(),
        textColorArgb = 0xFF141816.toInt(),
        backdropColorArgb = null,
        shadowColorArgb = 0x66FFFFFF.toInt()
    ),
    WHITE_FROSTED(
        label = "Kaca Gelap",
        swatchColorArgb = 0xFF2B3530.toInt(),
        textColorArgb = 0xFFFFFFFF.toInt(),
        backdropColorArgb = 0x99141A16.toInt(),
        shadowColorArgb = null
    ),
    BLACK_FROSTED(
        label = "Kaca Terang",
        swatchColorArgb = 0xFFEAF2EC.toInt(),
        textColorArgb = 0xFF141816.toInt(),
        backdropColorArgb = 0xB8FFFFFF.toInt(),
        shadowColorArgb = null
    ),
    PASTEL_GREEN(
        label = "Hijau Spoint",
        swatchColorArgb = 0xFF7CC49E.toInt(),
        textColorArgb = 0xFFA8E6C3.toInt(),
        backdropColorArgb = 0x88121C16.toInt(),
        shadowColorArgb = null
    );

    fun next(): OverlayStylePreset {
        val all = entries
        return all[(ordinal + 1) % all.size]
    }
}

object OverlayGeometry {
    /**
     * Clamps normalized center coordinates (0f..1f) so the overlay box stays inside the photo bounds.
     */
    fun clampCenter(
        normalizedX: Float,
        normalizedY: Float,
        halfBoxWidthRatio: Float,
        halfBoxHeightRatio: Float
    ): Pair<Float, Float> {
        val minX = halfBoxWidthRatio.coerceIn(0.05f, 0.45f)
        val maxX = (1f - minX).coerceAtLeast(minX)
        val minY = halfBoxHeightRatio.coerceIn(0.05f, 0.45f)
        val maxY = (1f - minY).coerceAtLeast(minY)
        return normalizedX.coerceIn(minX, maxX) to normalizedY.coerceIn(minY, maxY)
    }
}
