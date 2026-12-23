package com.kelegram.messenger.util

import androidx.annotation.StringRes
import com.kelegram.messenger.R
import kotlin.random.Random

/** Dialing regions used by the virtual number generator. */
enum class PhoneRegion(
    @StringRes val labelRes: Int,
    val dialCode: String,
    val template: String,
) {
    UKRAINE(R.string.region_ukraine, "+380", "XX XXX XX XX"),
    RUSSIA(R.string.region_russia, "+7", "XXX XXX-XX-XX"),
    UNITED_STATES(R.string.region_usa, "+1", "(XXX) XXX-XXXX"),
    UNITED_KINGDOM(R.string.region_uk, "+44", "7XXX XXXXXX"),
    POLAND(R.string.region_poland, "+48", "XXX XXX XXX"),
}

/** Builds random, clearly virtual phone numbers that never leave the device. */
object PhoneNumberGenerator {

    fun generate(region: PhoneRegion, random: Random = Random.Default): String {
        val chars = region.template.toCharArray()
        for (index in chars.indices) {
            if (chars[index] == 'X') {
                chars[index] = '0' + random.nextInt(0, 10)
            }
        }
        val firstDigit = chars.indexOfFirst { it.isDigit() }
        if (firstDigit >= 0 && chars[firstDigit] == '0') {
            chars[firstDigit] = '1' + random.nextInt(0, 9)
        }
        return "${region.dialCode} ${String(chars)}"
    }
}
