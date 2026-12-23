package com.kelegram.messenger.util

import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

/** Date and time helpers that respect the active app language. */
object TimeFormats {

    private val zone: ZoneId
        get() = ZoneId.systemDefault()

    private fun dateOf(timestamp: Long): LocalDate =
        Instant.ofEpochMilli(timestamp).atZone(zone).toLocalDate()

    fun time(timestamp: Long): String =
        Instant.ofEpochMilli(timestamp).atZone(zone).format(DateTimeFormatter.ofPattern("HH:mm"))

    fun isSameDay(first: Long, second: Long): Boolean = dateOf(first) == dateOf(second)

    /** Compact timestamp for the chat list. */
    fun chatTimestamp(
        timestamp: Long,
        locale: Locale,
        todayLabel: String,
        yesterdayLabel: String,
    ): String {
        val date = dateOf(timestamp)
        val today = LocalDate.now(zone)
        return when {
            date == today -> time(timestamp)
            date == today.minusDays(1) -> yesterdayLabel
            date.year == today.year -> date.format(DateTimeFormatter.ofPattern("d MMM", locale))
            else -> date.format(DateTimeFormatter.ofPattern("dd.MM.yy", locale))
        }
    }

    /** Separator label shown between message groups. */
    fun dayHeader(
        timestamp: Long,
        locale: Locale,
        todayLabel: String,
        yesterdayLabel: String,
    ): String {
        val date = dateOf(timestamp)
        val today = LocalDate.now(zone)
        return when {
            date == today -> todayLabel
            date == today.minusDays(1) -> yesterdayLabel
            date.year == today.year -> date.format(DateTimeFormatter.ofPattern("d MMMM", locale))
            else -> date.format(DateTimeFormatter.ofPattern("d MMMM yyyy", locale))
        }
    }
}
