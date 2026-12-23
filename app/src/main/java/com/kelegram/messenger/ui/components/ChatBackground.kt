package com.kelegram.messenger.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.ImageShader
import androidx.compose.ui.graphics.ShaderBrush
import androidx.compose.ui.graphics.TileMode
import androidx.compose.ui.res.imageResource
import com.kelegram.messenger.R
import com.kelegram.messenger.data.settings.Wallpaper
import com.kelegram.messenger.data.settings.ThemeMode
import com.kelegram.messenger.ui.theme.kelegramColors

/**
 * The chat wallpaper: a gradient base with the hand-drawn doodle pattern that
 * ships with Telegram, or a plain or gradient variant.
 */
@Composable
fun ChatBackground(
    wallpaper: Wallpaper,
    theme: ThemeMode,
    modifier: Modifier = Modifier,
    content: @Composable BoxScope.() -> Unit,
) {
    val colors = kelegramColors
    val dark = theme != ThemeMode.LIGHT
    val pattern: ImageBitmap? = if (wallpaper == Wallpaper.DOODLES) {
        ImageBitmap.imageResource(
            if (dark) R.drawable.chat_pattern_dark else R.drawable.chat_pattern_light,
        )
    } else {
        null
    }

    val baseBrush = when (wallpaper) {
        Wallpaper.PLAIN -> Brush.verticalGradient(listOf(colors.wallpaperTop, colors.wallpaperTop))
        Wallpaper.GRADIENT -> Brush.linearGradient(
            colors = listOf(
                colors.wallpaperTop,
                colors.wallpaperBottom,
                colors.wallpaperTop.copy(alpha = 0.92f),
            ),
            start = Offset.Zero,
            end = Offset.Infinite,
        )

        Wallpaper.DOODLES -> Brush.verticalGradient(
            listOf(colors.wallpaperTop, colors.wallpaperBottom),
        )
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(baseBrush)
            .then(
                if (pattern != null) {
                    Modifier.drawBehind {
                        drawRect(
                            brush = ShaderBrush(
                                ImageShader(pattern, TileMode.Repeated, TileMode.Repeated),
                            ),
                            alpha = colors.patternAlpha,
                        )
                    }
                } else {
                    Modifier
                },
            ),
        content = content,
    )
}
