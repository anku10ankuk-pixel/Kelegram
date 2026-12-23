package com.kelegram.messenger.ui.theme

import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color

/** Messenger specific colors that Material does not describe. */
@Immutable
data class KelegramColors(
    val bubbleIncoming: Color,
    val bubbleOutgoing: Color,
    val bubbleIncomingText: Color,
    val bubbleOutgoingText: Color,
    val bubbleMetaIncoming: Color,
    val bubbleMetaOutgoing: Color,
    val bubbleTail: Color,
    val wallpaperTop: Color,
    val wallpaperBottom: Color,
    val wallpaperPattern: Color,
    val patternAlpha: Float,
    val drawerHeaderStart: Color,
    val drawerHeaderEnd: Color,
    val unreadBadge: Color,
    val unreadBadgeText: Color,
    val online: Color,
    val divider: Color,
    val overlay: Color,
    val tickRead: Color,
    val tickDefault: Color,
    val chatBar: Color,
    val composerField: Color,
    val selectedRow: Color,
)

/** Classic light palette: white surfaces, blue accent, green outgoing bubbles. */
internal val LightKelegramColors = KelegramColors(
    bubbleIncoming = Color(0xFFFFFFFF),
    bubbleOutgoing = Color(0xFFEFFDDE),
    bubbleIncomingText = Color(0xFF000000),
    bubbleOutgoingText = Color(0xFF000000),
    bubbleMetaIncoming = Color(0xFF8E9299),
    bubbleMetaOutgoing = Color(0xFF62A052),
    bubbleTail = Color(0xFF3390EC),
    wallpaperTop = Color(0xFFE3EBF1),
    wallpaperBottom = Color(0xFFD2E0EC),
    wallpaperPattern = Color(0xFF7C93A8),
    patternAlpha = 0.10f,
    drawerHeaderStart = Color(0xFF3E9BE9),
    drawerHeaderEnd = Color(0xFF2C7DC7),
    unreadBadge = Color(0xFF3390EC),
    unreadBadgeText = Color(0xFFFFFFFF),
    online = Color(0xFF4FCC5C),
    divider = Color(0xFFE7E9EC),
    overlay = Color(0x33000000),
    tickRead = Color(0xFF4FAE4E),
    tickDefault = Color(0xFF8E9299),
    chatBar = Color(0xFFF7F8FA),
    composerField = Color(0xFFFFFFFF),
    selectedRow = Color(0xFFE7F2FC),
)

/** Telegram dark palette: near-black surfaces with the violet accent. */
internal val DarkKelegramColors = KelegramColors(
    bubbleIncoming = Color(0xFF212121),
    bubbleOutgoing = Color(0xFF8774E1),
    bubbleIncomingText = Color(0xFFFFFFFF),
    bubbleOutgoingText = Color(0xFFFFFFFF),
    bubbleMetaIncoming = Color(0xFF8E8E93),
    bubbleMetaOutgoing = Color(0xFFE4DEFF),
    bubbleTail = Color(0xFF8774E1),
    wallpaperTop = Color(0xFF0F0F0F),
    wallpaperBottom = Color(0xFF1B1B1B),
    wallpaperPattern = Color(0xFFFFFFFF),
    patternAlpha = 0.05f,
    drawerHeaderStart = Color(0xFF2B2B2B),
    drawerHeaderEnd = Color(0xFF1C1C1C),
    unreadBadge = Color(0xFF8774E1),
    unreadBadgeText = Color(0xFFFFFFFF),
    online = Color(0xFF5CC85C),
    divider = Color(0xFF2C2C2C),
    overlay = Color(0x66000000),
    tickRead = Color(0xFFB3A5FF),
    tickDefault = Color(0xFF8E8E93),
    chatBar = Color(0xFF1C1C1C),
    composerField = Color(0xFF2A2A2A),
    selectedRow = Color(0xFF2E2A3D),
)

/** Night blue palette: the classic Telegram dark blue theme. */
internal val NightBlueKelegramColors = KelegramColors(
    bubbleIncoming = Color(0xFF182533),
    bubbleOutgoing = Color(0xFF2B5278),
    bubbleIncomingText = Color(0xFFFFFFFF),
    bubbleOutgoingText = Color(0xFFFFFFFF),
    bubbleMetaIncoming = Color(0xFF6D7F8F),
    bubbleMetaOutgoing = Color(0xFF9EC3E6),
    bubbleTail = Color(0xFF2B5278),
    wallpaperTop = Color(0xFF0E1621),
    wallpaperBottom = Color(0xFF0A111A),
    wallpaperPattern = Color(0xFF7FA8CC),
    patternAlpha = 0.07f,
    drawerHeaderStart = Color(0xFF1C3B57),
    drawerHeaderEnd = Color(0xFF122A3F),
    unreadBadge = Color(0xFF5288C1),
    unreadBadgeText = Color(0xFFFFFFFF),
    online = Color(0xFF4FCC5C),
    divider = Color(0xFF1F2C38),
    overlay = Color(0x66000000),
    tickRead = Color(0xFF6AB2F2),
    tickDefault = Color(0xFF6D7F8F),
    chatBar = Color(0xFF17212B),
    composerField = Color(0xFF242F3D),
    selectedRow = Color(0xFF1E3A52),
)

val LocalKelegramColors = staticCompositionLocalOf { LightKelegramColors }
