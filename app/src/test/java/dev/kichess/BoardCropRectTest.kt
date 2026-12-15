package dev.kichess

import androidx.compose.ui.geometry.Offset
import org.junit.Assert.assertEquals
import org.junit.Test

class BoardCropRectTest {
    @Test
    fun dragCreatesNormalizedRectangle() {
        val rect = BoardCropRect.fromPoints(
            start = Offset(80f, 40f),
            end = Offset(720f, 760f),
            width = 800f,
            height = 800f
        )

        assertEquals(0.1f, rect.left, 0.001f)
        assertEquals(0.05f, rect.top, 0.001f)
        assertEquals(0.9f, rect.right, 0.001f)
        assertEquals(0.95f, rect.bottom, 0.001f)
    }

    @Test
    fun reverseDragKeepsRectangleOrdered() {
        val rect = BoardCropRect.fromPoints(
            start = Offset(720f, 760f),
            end = Offset(80f, 40f),
            width = 800f,
            height = 800f
        )

        assertEquals(0.1f, rect.left, 0.001f)
        assertEquals(0.05f, rect.top, 0.001f)
        assertEquals(0.9f, rect.right, 0.001f)
        assertEquals(0.95f, rect.bottom, 0.001f)
    }

    @Test
    fun cropIsClampedToImageBounds() {
        val rect = BoardCropRect(-0.5f, 0.2f, 1.5f, 0.1f).clamped()

        assertEquals(0f, rect.left, 0.001f)
        assertEquals(0.2f, rect.top, 0.001f)
        assertEquals(1f, rect.right, 0.001f)
        assertEquals(0.21f, rect.bottom, 0.001f)
    }
}
