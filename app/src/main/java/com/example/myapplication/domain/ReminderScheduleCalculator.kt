package com.example.myapplication.domain

import java.time.Duration
import java.time.ZonedDateTime
import java.time.temporal.ChronoUnit

data class ReminderWindow(
    val startMinutes: Int,
    val endMinutes: Int,
    val intervalMinutes: Int,
)

object ReminderScheduleCalculator {
    fun nextSlot(now: ZonedDateTime, window: ReminderWindow): ZonedDateTime {
        require(window.startMinutes in 0 until window.endMinutes)
        require(window.endMinutes <= 24 * 60)
        require(window.intervalMinutes > 0)

        val today = now.toLocalDate()
        val start = today.atStartOfDay(now.zone)
            .plusMinutes(window.startMinutes.toLong())
        val end = today.atStartOfDay(now.zone)
            .plusMinutes(window.endMinutes.toLong())

        if (now.isBefore(start)) {
            return start
        }

        if (!now.isAfter(end)) {
            val elapsedMinutes = Duration.between(start, now).toMinutes()
            val intervals = (elapsedMinutes / window.intervalMinutes) + 1
            val candidate = start.plusMinutes(intervals * window.intervalMinutes.toLong())
            if (!candidate.isAfter(end)) {
                return candidate
            }
        }

        return today.plusDays(1).atStartOfDay(now.zone)
            .plusMinutes(window.startMinutes.toLong())
    }

    fun isInside(now: ZonedDateTime, window: ReminderWindow): Boolean {
        val minute = now.hour * 60 + now.minute
        return minute >= window.startMinutes && minute <= window.endMinutes
    }

    fun delayMillis(now: ZonedDateTime, target: ZonedDateTime): Long =
        Duration.between(now, target).toMillis().coerceAtLeast(0)

    fun shouldBePaused(pausedOn: String?, now: ZonedDateTime): Boolean =
        pausedOn == now.toLocalDate().toString()

    fun nextActiveStart(now: ZonedDateTime, window: ReminderWindow): ZonedDateTime =
        now.toLocalDate().plusDays(1).atStartOfDay(now.zone)
            .plusMinutes(window.startMinutes.toLong())

    fun tenMinutesFrom(now: ZonedDateTime): ZonedDateTime =
        now.plus(10, ChronoUnit.MINUTES)
}
