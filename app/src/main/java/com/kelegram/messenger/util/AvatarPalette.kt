package com.kelegram.messenger.util

import androidx.compose.ui.graphics.Color

/** Avatar colors and initials, matching the familiar messenger look. */
object AvatarPalette {

    private val colors = listOf(
        Color(0xFFE17076),
        Color(0xFFFAA774),
        Color(0xFFA695E7),
        Color(0xFF7BC862),
        Color(0xFF6EC9CB),
        Color(0xFF65AADD),
        Color(0xFFEE7C2B),
    )

    val size: Int
        get() = colors.size

    fun colorFor(seed: Int): Color = colors[((seed % colors.size) + colors.size) % colors.size]

    fun initialsOf(name: String): String {
        val words = name.trim().split(Regex("\\s+")).filter { it.isNotEmpty() }
        return when (words.size) {
            0 -> "?"
            1 -> words.first().take(2).uppercase()
            else -> (words.first().take(1) + words.last().take(1)).uppercase()
        }
    }
}
