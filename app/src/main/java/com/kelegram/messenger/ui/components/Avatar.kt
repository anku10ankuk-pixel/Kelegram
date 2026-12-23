package com.kelegram.messenger.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.kelegram.messenger.util.AvatarPalette

/** Round gradient avatar with initials, the standard look of messenger profile pictures. */
@Composable
fun InitialsAvatar(
    name: String,
    colorSeed: Int,
    modifier: Modifier = Modifier,
    size: Dp = 54.dp,
) {
    val color = AvatarPalette.colorFor(colorSeed)
    Box(
        modifier = modifier
            .size(size)
            .clip(CircleShape)
            .background(
                Brush.verticalGradient(
                    listOf(lerp(color, Color.White, 0.18f), color),
                ),
            ),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = AvatarPalette.initialsOf(name),
            color = Color.White,
            fontSize = (size.value * 0.34f).sp,
            fontWeight = FontWeight.Medium,
            maxLines = 1,
        )
    }
}
