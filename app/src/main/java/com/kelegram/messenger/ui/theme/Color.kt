package com.kelegram.messenger.ui.theme

import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color

internal val LightPrimary = Color(0xFF3390EC)
internal val LightOnPrimary = Color(0xFFFFFFFF)
internal val LightPrimaryContainer = Color(0xFFE3F0FC)
internal val LightOnPrimaryContainer = Color(0xFF0B3D6B)
internal val LightBackground = Color(0xFFFFFFFF)
internal val LightOnBackground = Color(0xFF0F1720)
internal val LightSurface = Color(0xFFFFFFFF)
internal val LightOnSurface = Color(0xFF0F1720)
internal val LightSurfaceVariant = Color(0xFFF1F4F8)
internal val LightOnSurfaceVariant = Color(0xFF6C7883)
internal val LightOutline = Color(0xFFD7DEE6)
internal val LightError = Color(0xFFD9534F)

internal val DarkPrimary = Color(0xFF5EB5F7)
internal val DarkOnPrimary = Color(0xFF062033)
internal val DarkPrimaryContainer = Color(0xFF1E3A52)
internal val DarkOnPrimaryContainer = Color(0xFFBFE0FA)
internal val DarkBackground = Color(0xFF0E1621)
internal val DarkOnBackground = Color(0xFFF5F7FA)
internal val DarkSurface = Color(0xFF17212B)
internal val DarkOnSurface = Color(0xFFF5F7FA)
internal val DarkSurfaceVariant = Color(0xFF1F2C39)
internal val DarkOnSurfaceVariant = Color(0xFF8A9AA9)
internal val DarkOutline = Color(0xFF2A3947)
internal val DarkError = Color(0xFFFF8A80)

/** Messenger specific colors that Material does not describe. */
@Immutable
data class KelegramColors(
    val bubbleIncoming: Color,
    val bubbleOutgoing: Color,
    val bubbleIncomingText: Color,
    val bubbleOutgoingText: Color,
    val bubbleMetaIncoming: Color,
    val bubbleMetaOutgoing: Color,
    val wallpaperTop: Color,
    val wallpaperBottom: Color,
    val wallpaperPattern: Color,
    val badgeContainer: Color,
    val badgeContent: Color,
    val drawerHeaderStart: Color,
    val drawerHeaderEnd: Color,
    val unreadBadge: Color,
    val unreadBadgeText: Color,
    val online: Color,
    val divider: Color,
    val overlay: Color,
)

internal val LightKelegramColors = KelegramColors(
    bubbleIncoming = Color(0xFFFFFFFF),
    bubbleOutgoing = Color(0xFFEFFDDE),
    bubbleIncomingText = Color(0xFF0F1720),
    bubbleOutgoingText = Color(0xFF0F1720),
    bubbleMetaIncoming = Color(0xFF7A8A99),
    bubbleMetaOutgoing = Color(0xFF62A052),
    wallpaperTop = Color(0xFFEAF0F6),
    wallpaperBottom = Color(0xFFD6E2EE),
    wallpaperPattern = Color(0xFF9FB6CC),
    badgeContainer = Color(0xFFE8F1FB),
    badgeContent = Color(0xFF2B7CC0),
    drawerHeaderStart = Color(0xFF3E9BE9),
    drawerHeaderEnd = Color(0xFF2E7FCC),
    unreadBadge = Color(0xFF3390EC),
    unreadBadgeText = Color(0xFFFFFFFF),
    online = Color(0xFF4FCC5C),
    divider = Color(0xFFE6EBF0),
    overlay = Color(0x33000000),
)

internal val DarkKelegramColors = KelegramColors(
    bubbleIncoming = Color(0xFF182533),
    bubbleOutgoing = Color(0xFF2B5278),
    bubbleIncomingText = Color(0xFFF5F7FA),
    bubbleOutgoingText = Color(0xFFF5F7FA),
    bubbleMetaIncoming = Color(0xFF7D8E9E),
    bubbleMetaOutgoing = Color(0xFFA9C7E4),
    wallpaperTop = Color(0xFF0B131C),
    wallpaperBottom = Color(0xFF0F1B27),
    wallpaperPattern = Color(0xFF8FB4D6),
    badgeContainer = Color(0xFF1E3A52),
    badgeContent = Color(0xFF7FC4F5),
    drawerHeaderStart = Color(0xFF2C5F87),
    drawerHeaderEnd = Color(0xFF1B3E5C),
    unreadBadge = Color(0xFF4C9EEA),
    unreadBadgeText = Color(0xFF062033),
    online = Color(0xFF4FCC5C),
    divider = Color(0xFF22303D),
    overlay = Color(0x66000000),
)

val LocalKelegramColors = staticCompositionLocalOf { LightKelegramColors }
