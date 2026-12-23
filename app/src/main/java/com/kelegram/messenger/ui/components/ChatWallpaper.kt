package com.kelegram.messenger.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.dp
import com.kelegram.messenger.ui.theme.LocalKelegramColors

/** Soft patterned background that sits behind message bubbles. */
@Composable
fun ChatWallpaper(modifier: Modifier = Modifier) {
    val colors = LocalKelegramColors.current
    Canvas(modifier = modifier.fillMaxSize()) {
        drawRect(
            brush = Brush.verticalGradient(
                listOf(colors.wallpaperTop, colors.wallpaperBottom),
            ),
        )
        val step = 104.dp.toPx()
        val ringColor = colors.wallpaperPattern.copy(alpha = 0.10f)
        val dotColor = colors.wallpaperPattern.copy(alpha = 0.08f)
        var row = 0
        var y = -step * 0.5f
        while (y < size.height + step) {
            var x = if (row % 2 == 0) -step * 0.5f else 0f
            while (x < size.width + step) {
                drawCircle(
                    color = ringColor,
                    radius = 26.dp.toPx(),
                    center = Offset(x, y),
                    style = Stroke(width = 1.2.dp.toPx()),
                )
                drawCircle(color = dotColor, radius = 5.dp.toPx(), center = Offset(x, y))
                x += step
            }
            y += step * 0.82f
            row++
        }
    }
}
