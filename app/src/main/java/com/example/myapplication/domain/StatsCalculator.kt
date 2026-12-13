package com.example.myapplication.domain

import com.example.myapplication.data.CompletionRecordEntity
import com.example.myapplication.data.DayCompletion
import com.example.myapplication.data.ExecutionStats
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId

object StatsCalculator {
    fun calculate(
        records: List<CompletionRecordEntity>,
        today: LocalDate,
        zoneId: ZoneId = ZoneId.systemDefault(),
    ): ExecutionStats {
        val countsByDate = records
            .groupingBy {
                Instant.ofEpochMilli(it.completedAt).atZone(zoneId).toLocalDate()
            }
            .eachCount()

        val streakEnd = when {
            countsByDate.containsKey(today) -> today
            countsByDate.containsKey(today.minusDays(1)) -> today.minusDays(1)
            else -> return ExecutionStats(
                todayCount = 0,
                currentStreak = 0,
                lastSevenDays = sevenDays(countsByDate, today),
            )
        }

        var streak = 0
        var cursor = streakEnd
        while (countsByDate.containsKey(cursor)) {
            streak += 1
            cursor = cursor.minusDays(1)
        }

        return ExecutionStats(
            todayCount = countsByDate[today] ?: 0,
            currentStreak = streak,
            lastSevenDays = sevenDays(countsByDate, today),
        )
    }

    private fun sevenDays(
        countsByDate: Map<LocalDate, Int>,
        today: LocalDate,
    ): List<DayCompletion> = (6 downTo 0).map { offset ->
        val date = today.minusDays(offset.toLong())
        DayCompletion(date, countsByDate[date] ?: 0)
    }
}
