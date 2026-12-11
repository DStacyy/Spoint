package com.belajar.spoint.ui.share

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class OverlayStyleTest {

    @Test
    fun colorPreset_cyclesThroughAllFiveAndWrapsAround() {
        var current = OverlayStylePreset.WHITE_CLEAN
        val visited = mutableListOf(current)
        repeat(OverlayStylePreset.entries.size) {
            current = current.next()
            visited.add(current)
        }
        assertEquals(OverlayStylePreset.WHITE_CLEAN, current)
        assertEquals(OverlayStylePreset.entries.size, visited.dropLast(1).toSet().size)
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
}
