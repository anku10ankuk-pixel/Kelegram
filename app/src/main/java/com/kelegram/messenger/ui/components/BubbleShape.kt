package com.kelegram.messenger.ui.components

import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Outline
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp

/** Which side of the conversation a bubble belongs to. */
enum class BubbleSide { INCOMING, OUTGOING }

/**
 * Telegram bubble outline: rounded corners with a pointed tail on the bottom
 * corner of the side the message belongs to. Grouped messages drop the tail.
 */
class BubbleShape(
    private val side: BubbleSide,
    private val hasTail: Boolean,
    private val radius: Dp = 16.dp,
    private val tail: Dp = 7.dp,
) : Shape {

    override fun createOutline(
        size: Size,
        layoutDirection: LayoutDirection,
        density: Density,
    ): Outline = with(density) {
        val r = radius.toPx().coerceAtMost(size.minDimension / 2f)
        val t = if (hasTail) tail.toPx() else 0f
        val w = size.width
        val h = size.height
        val path = Path()

        if (side == BubbleSide.OUTGOING) {
            path.moveTo(r, 0f)
            path.lineTo(w - r, 0f)
            path.quadraticBezierTo(w, 0f, w, r)
            path.lineTo(w, h - t - r)
            path.quadraticBezierTo(w, h - t, w - t * 0.2f, h - t)
            if (hasTail) {
                path.quadraticBezierTo(w - t * 1.4f, h - t * 0.1f, w - t * 2.4f, h)
                path.quadraticBezierTo(w - t * 1.6f, h, w - t * 2.8f, h)
            } else {
                path.quadraticBezierTo(w, h, w - r, h)
            }
            path.lineTo(r, h)
            path.quadraticBezierTo(0f, h, 0f, h - r)
            path.lineTo(0f, r)
            path.quadraticBezierTo(0f, 0f, r, 0f)
        } else {
            path.moveTo(r, 0f)
            path.lineTo(w - r, 0f)
            path.quadraticBezierTo(w, 0f, w, r)
            path.lineTo(w, h - r)
            path.quadraticBezierTo(w, h, w - r, h)
            path.lineTo(t * 2.8f, h)
            if (hasTail) {
                path.quadraticBezierTo(t * 1.6f, h, t * 2.4f, h)
                path.quadraticBezierTo(t * 1.4f, h - t * 0.1f, t * 0.2f, h - t)
            }
            path.quadraticBezierTo(0f, h - t, 0f, h - t - r)
            path.lineTo(0f, r)
            path.quadraticBezierTo(0f, 0f, r, 0f)
        }
        path.close()
        Outline.Generic(path)
    }

    override fun equals(other: Any?): Boolean =
        other is BubbleShape && other.side == side && other.hasTail == hasTail

    override fun hashCode(): Int = 31 * side.hashCode() + hasTail.hashCode()
}

/** Shape used by photo bubbles: rounded on every corner, tail only when needed. */
class MediaBubbleShape(
    private val side: BubbleSide,
    private val hasTail: Boolean,
    private val radius: Dp = 16.dp,
    private val tail: Dp = 7.dp,
) : Shape {
    private val delegate = BubbleShape(side, hasTail, radius, tail)
    private val rounded = androidx.compose.foundation.shape.RoundedCornerShape(radius)

    override fun createOutline(
        size: Size,
        layoutDirection: LayoutDirection,
        density: Density,
    ): Outline = if (hasTail) {
        delegate.createOutline(size, layoutDirection, density)
    } else {
        rounded.createOutline(size, layoutDirection, density)
    }
}

/** Convenience for drawing the reply arrow that appears while swiping. */
internal fun replyArrowBounds(width: Float, height: Float): Rect =
    Rect(0f, 0f, width * 0.5f, height)
