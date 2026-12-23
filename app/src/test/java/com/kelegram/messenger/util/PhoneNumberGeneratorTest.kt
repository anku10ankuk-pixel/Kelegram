package com.kelegram.messenger.util

import kotlin.random.Random
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class PhoneNumberGeneratorTest {

    @Test
    fun generatedNumberStartsWithRegionDialCode() {
        PhoneRegion.entries.forEach { region ->
            val number = PhoneNumberGenerator.generate(region, Random(7))
            assertTrue(number.startsWith(region.dialCode))
        }
    }

    @Test
    fun generatedNumberKeepsTemplateDigitCount() {
        PhoneRegion.entries.forEach { region ->
            val number = PhoneNumberGenerator.generate(region, Random(21))
            val expected = region.dialCode.count { it.isDigit() } +
                region.template.count { it == 'X' || it.isDigit() }
            assertEquals(expected, number.count { it.isDigit() })
        }
    }

    @Test
    fun subscriberNumberNeverStartsWithZero() {
        repeat(200) { seed ->
            PhoneRegion.entries.forEach { region ->
                val number = PhoneNumberGenerator.generate(region, Random(seed))
                val subscriber = number.removePrefix(region.dialCode).filter { it.isDigit() }
                assertTrue(subscriber.isNotEmpty())
                assertTrue(subscriber.first() != '0')
            }
        }
    }

    @Test
    fun generatedNumbersAreRandom() {
        val numbers = (0 until 50).map { PhoneNumberGenerator.generate(PhoneRegion.UKRAINE) }.toSet()
        assertTrue(numbers.size > 40)
    }
}
