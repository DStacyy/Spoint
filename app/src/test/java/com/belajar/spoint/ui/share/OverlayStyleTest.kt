package com.belajar.spoint.ui.share

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class OverlayStyleTest {

    @Test
    fun backdropStyle_cyclesThroughAllFiveIncludingGlassmorphism() {
        var current = OverlayBackdropStyle.TRANSPARENT
        val visited = mutableListOf(current)
        repeat(OverlayBackdropStyle.entries.size) {
            current = current.next()
            visited.add(current)
        }
        assertEquals(OverlayBackdropStyle.TRANSPARENT, current)
        assertEquals(5, OverlayBackdropStyle.entries.size)
        assertTrue(visited.contains(OverlayBackdropStyle.GLASSMORPHISM))
        assertEquals(OverlayBackdropStyle.entries.size, visited.dropLast(1).toSet().size)
    }

    @Test
    fun igStoryPalette_hasEightDistinctColors() {
        assertEquals(8, OverlayPalette.colors.size)
        assertEquals(8, OverlayPalette.colors.map { it.colorArgb }.toSet().size)
    }

    @Test
    fun clampScale_keepsPinchAndSpreadInBounds() {
        assertEquals(OverlayGeometry.MIN_SCALE, OverlayGeometry.clampScale(0.2f), 0.001f)
        assertEquals(OverlayGeometry.MAX_SCALE, OverlayGeometry.clampScale(3.0f), 0.001f)
        assertEquals(1.25f, OverlayGeometry.clampScale(1.25f), 0.001f)
    }

    @Test
    fun clampCenter_keepsOverlayInsidePhotoBounds() {
        val halfW = 0.42f
        val halfH = 0.12f

        val (leftClampedX, topClampedY) = OverlayGeometry.clampCenter(-0.5f, -0.2f, halfW, halfH)
        assertEquals(0.42f, leftClampedX, 0.001f)
        assertEquals(0.12f, topClampedY, 0.001f)

        val (rightClampedX, bottomClampedY) = OverlayGeometry.clampCenter(1.5f, 1.4f, halfW, halfH)
        assertEquals(0.58f, rightClampedX, 0.001f)
        assertEquals(0.88f, bottomClampedY, 0.001f)

        val (midX, midY) = OverlayGeometry.clampCenter(0.5f, 0.78f, halfW, halfH)
        assertTrue(midX in 0.42f..0.58f)
        assertEquals(0.78f, midY, 0.001f)
    }

    @Test
    fun textAlignment_cyclesLeftCenterRightAndWraps() {
        var current = OverlayTextAlignment.LEFT
        current = current.next()
        assertEquals(OverlayTextAlignment.CENTER, current)
        current = current.next()
        assertEquals(OverlayTextAlignment.RIGHT, current)
        current = current.next()
        assertEquals(OverlayTextAlignment.LEFT, current)
    }
}
