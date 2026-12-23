package com.kelegram.messenger.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.kelegram.messenger.ui.theme.kelegramColors
import com.kelegram.messenger.util.AvatarPalette
import java.io.File

/** Avatar shape used for people (circle) and channels (rounded square). */
enum class AvatarShape { CIRCLE, ROUNDED }

/**
 * Telegram-style avatar: a photo when available, otherwise a diagonal gradient
 * with the initials of the title.
 */
@Composable
fun Avatar(
    name: String,
    colorSeed: Int,
    modifier: Modifier = Modifier,
    size: Dp = 54.dp,
    photoUri: String? = null,
    shape: AvatarShape = AvatarShape.CIRCLE,
    online: Boolean = false,
) {
    val clipShape: Shape = if (shape == AvatarShape.CIRCLE) CircleShape else RoundedCornerShape(size * 0.28f)
    val colors = AvatarPalette.gradientFor(colorSeed)
    Box(modifier = modifier.size(size), contentAlignment = Alignment.Center) {
        Box(
            modifier = Modifier
                .size(size)
                .clip(clipShape)
                .background(Brush.linearGradient(colors)),
            contentAlignment = Alignment.Center,
        ) {
            if (photoUri != null) {
                AsyncImage(
                    model = File(photoUri),
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.size(size).clip(clipShape),
                )
            } else {
                Text(
                    text = AvatarPalette.initialsOf(name),
                    color = androidx.compose.ui.graphics.Color.White,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = (size.value * 0.36f).sp,
                    style = MaterialTheme.typography.titleMedium,
                )
            }
        }
        if (online) {
            Box(
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .size(size * 0.26f)
                    .clip(CircleShape)
                    .background(kelegramColors.online),
            )
        }
    }
}
