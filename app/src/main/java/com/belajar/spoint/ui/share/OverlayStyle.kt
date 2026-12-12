package com.belajar.spoint.ui.share

enum class OverlayTextAlignment {
    LEFT,
    CENTER,
    RIGHT;

    fun next(): OverlayTextAlignment {
        val all = entries
        return all[(ordinal + 1) % all.size]
    }
}

enum class OverlayBackdropStyle(val labelId: String, val labelEn: String) {
    TRANSPARENT("Transparan", "Transparent"),
    DARK_FROSTED("Kaca Gelap", "Dark Glass"),
    LIGHT_FROSTED("Kaca Terang", "Light Glass"),
    OUTLINE("Bingkai Tipis", "Outline"),
    GLASSMORPHISM("Blur Kaca", "Glass Blur");

    fun next(): OverlayBackdropStyle {
        val all = entries
        return all[(ordinal + 1) % all.size]
    }
}

data class OverlayTextColorOption(
    val id: String,
    val colorArgb: Int
)

object OverlayPalette {
    val colors = listOf(
        OverlayTextColorOption("white", 0xFFFFFFFF.toInt()),
        OverlayTextColorOption("black", 0xFF141816.toInt()),
        OverlayTextColorOption("spoint_green", 0xFF8CE0AE.toInt()),
        OverlayTextColorOption("warm_yellow", 0xFFFFD86B.toInt()),
        OverlayTextColorOption("sky_blue", 0xFF82CFFF.toInt()),
        OverlayTextColorOption("coral", 0xFFFF8F82.toInt()),
        OverlayTextColorOption("sunset", 0xFFFFAB66.toInt()),
        OverlayTextColorOption("lavender", 0xFFCDB4FF.toInt())
    )
}

object OverlayGeometry {
    const val MIN_SCALE = 0.7f
    const val MAX_SCALE = 1.6f

    fun clampScale(scale: Float): Float = scale.coerceIn(MIN_SCALE, MAX_SCALE)

    fun clampCenter(
        normalizedX: Float,
        normalizedY: Float,
        halfBoxWidthRatio: Float,
        halfBoxHeightRatio: Float
    ): Pair<Float, Float> {
        val minX = halfBoxWidthRatio.coerceIn(0.05f, 0.48f)
        val maxX = (1f - minX).coerceAtLeast(minX)
        val minY = halfBoxHeightRatio.coerceIn(0.05f, 0.48f)
        val maxY = (1f - minY).coerceAtLeast(minY)
        return normalizedX.coerceIn(minX, maxX) to normalizedY.coerceIn(minY, maxY)
    }
}
