package com.example.myapplication

import com.example.myapplication.data.CompletionRecordEntity
import com.example.myapplication.domain.StatsCalculator
import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.LocalDate
import java.time.ZoneId

class StatsCalculatorTest {
    private val zone = ZoneId.of("Asia/Shanghai")
    private val today = LocalDate.of(2026, 12, 13)

    @Test
    fun streakEndsTodayWhenTodayHasCompletion() {
        val records = listOf(
            record(today),
            record(today.minusDays(1)),
            record(today.minusDays(2)),
        )

        val stats = StatsCalculator.calculate(records, today, zone)

        assertEquals(1, stats.todayCount)
        assertEquals(3, stats.currentStreak)
        assertEquals(7, stats.lastSevenDays.size)
    }

    @Test
    fun streakRemainsThroughYesterdayDuringCurrentDay() {
        val records = listOf(
            record(today.minusDays(1)),
            record(today.minusDays(2)),
        )

        val stats = StatsCalculator.calculate(records, today, zone)

        assertEquals(0, stats.todayCount)
        assertEquals(2, stats.currentStreak)
    }

    @Test
    fun missingFullDayBreaksStreak() {
        val records = listOf(
            record(today),
            record(today.minusDays(2)),
        )

        val stats = StatsCalculator.calculate(records, today, zone)

        assertEquals(1, stats.currentStreak)
    }

    @Test
    fun lastSevenDaysCountsMultipleRecordsOnSameDay() {
        val records = listOf(record(today), record(today), record(today.minusDays(6)))

        val stats = StatsCalculator.calculate(records, today, zone)

        assertEquals(2, stats.lastSevenDays.last().completedCount)
        assertEquals(1, stats.lastSevenDays.first().completedCount)
    }

    private fun record(date: LocalDate) = CompletionRecordEntity(
        id = date.toEpochDay(),
        ruleId = 1,
        titleSnapshot = "Ship the draft",
        estimatedMinutesSnapshot = 5,
        reviewText = "Started and finished it.",
        dueDate = date,
        completedAt = date.atTime(12, 0).atZone(zone).toInstant().toEpochMilli(),
    )
}
