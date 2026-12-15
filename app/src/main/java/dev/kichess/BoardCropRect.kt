package dev.kichess

import androidx.compose.ui.geometry.Offset

/**
 * Board selection stored in normalized image coordinates (0f..1f).
 * It is intentionally independent of screen density and image resolution.
 */
data class BoardCropRect(
    val left: Float,
    val top: Float,
    val right: Float,
    val bottom: Float
) {
    fun clamped(): BoardCropRect {
        val safeLeft = left.coerceIn(0f, 0.99f)
        val safeTop = top.coerceIn(0f, 0.99f)
        val safeRight = right.coerceIn(safeLeft + 0.01f, 1f)
        val safeBottom = bottom.coerceIn(safeTop + 0.01f, 1f)
        return BoardCropRect(safeLeft, safeTop, safeRight, safeBottom)
    }

    companion object {
        fun fromPoints(
            start: Offset,
            end: Offset,
            width: Float,
            height: Float
        ): BoardCropRect {
            if (width <= 0f || height <= 0f) {
                return BoardCropRect(0.08f, 0.08f, 0.92f, 0.92f)
            }

            val x1 = (start.x / width).coerceIn(0f, 1f)
            val y1 = (start.y / height).coerceIn(0f, 1f)
            val x2 = (end.x / width).coerceIn(0f, 1f)
            val y2 = (end.y / height).coerceIn(0f, 1f)

            var left = minOf(x1, x2)
            var top = minOf(y1, y2)
            var right = maxOf(x1, x2)
            var bottom = maxOf(y1, y2)

            if (right - left < 0.01f) {
                right = (left + 0.01f).coerceAtMost(1f)
                left = (right - 0.01f).coerceAtLeast(0f)
            }
            if (bottom - top < 0.01f) {
                bottom = (top + 0.01f).coerceAtMost(1f)
                top = (bottom - 0.01f).coerceAtLeast(0f)
            }

            return BoardCropRect(left, top, right, bottom)
        }
    }
}
