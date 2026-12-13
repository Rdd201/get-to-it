package com.example.myapplication

import com.example.myapplication.domain.ReminderScheduleCalculator
import com.example.myapplication.domain.ReminderWindow
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.ZoneId
import java.time.ZonedDateTime

class ReminderScheduleCalculatorTest {
    private val zone = ZoneId.of("Asia/Shanghai")
    private val window = ReminderWindow(
        startMinutes = 8 * 60 + 30,
        endMinutes = 21 * 60 + 30,
        intervalMinutes = 30,
    )

    @Test
    fun beforeWindowSchedulesWindowStart() {
        val now = ZonedDateTime.of(2026, 12, 13, 8, 0, 0, 0, zone)

        val next = ReminderScheduleCalculator.nextSlot(now, window)

        assertEquals(now.toLocalDate().atTime(8, 30).atZone(zone), next)
    }

    @Test
    fun insideWindowUsesNextAnchoredSlot() {
        val next = ReminderScheduleCalculator.nextSlot(
            ZonedDateTime.of(2026, 12, 13, 10, 10, 0, 0, zone),
            window,
        )

        assertEquals(
            ZonedDateTime.of(2026, 12, 13, 10, 30, 0, 0, zone),
            next,
        )
    }

    @Test
    fun afterWindowMovesToNextActiveStart() {
        val next = ReminderScheduleCalculator.nextSlot(
            ZonedDateTime.of(2026, 12, 13, 22, 0, 0, 0, zone),
            window,
        )

        assertEquals(
            ZonedDateTime.of(2026, 12, 14, 8, 30, 0, 0, zone),
            next,
        )
    }

    @Test
    fun insideCheckIncludesBoundaries() {
        assertTrue(
            ReminderScheduleCalculator.isInside(
                ZonedDateTime.of(2026, 12, 13, 8, 30, 0, 0, zone),
                window,
            ),
        )
        assertTrue(
            ReminderScheduleCalculator.isInside(
                ZonedDateTime.of(2026, 12, 13, 21, 30, 0, 0, zone),
                window,
            ),
        )
    }
}
