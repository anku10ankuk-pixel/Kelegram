package com.kelegram.messenger.util

import org.junit.Assert.assertEquals
import org.junit.Test

class AvatarPaletteTest {

    @Test
    fun initialsUseFirstLettersOfFirstAndLastName() {
        assertEquals("JL", AvatarPalette.initialsOf("Jordan Lee"))
        assertEquals("OK", AvatarPalette.initialsOf("Olena Kovalenko"))
        assertEquals("KE", AvatarPalette.initialsOf("Kelegram"))
        assertEquals("?", AvatarPalette.initialsOf("   "))
    }

    @Test
    fun colorSeedIsWrappedIntoThePalette() {
        val paletteSize = AvatarPalette.size
        assertEquals(AvatarPalette.colorFor(2), AvatarPalette.colorFor(2 + paletteSize * 3))
        assertEquals(AvatarPalette.colorFor(0), AvatarPalette.colorFor(-paletteSize))
    }
}
