package com.example.myapplication

import com.example.myapplication.data.ActionRuleEntity
import com.example.myapplication.data.RepeatKind
import com.example.myapplication.domain.RecurrenceCalculator
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.DayOfWeek
import java.time.LocalDate

class RecurrenceCalculatorTest {
    @Test
    fun dailyRuleGeneratesEveryMissedDate() {
        val today = LocalDate.of(2026, 12, 13)
        val rule = rule(
            kind = RepeatKind.DAILY,
            createdOn = LocalDate.of(2026, 12, 10),
            generatedThrough = LocalDate.of(2026, 12, 9),
        )

        val dates = RecurrenceCalculator.dueDates(rule, today)

        assertEquals((10..13).map { LocalDate.of(2026, 12, it) }, dates)
    }

    @Test
    fun weekdayRuleUsesSelectedWeekdayBits() {
        val monday = LocalDate.of(2026, 12, 14)
        val rule = rule(
            kind = RepeatKind.WEEKDAYS,
            createdOn = monday.minusDays(10),
            generatedThrough = monday.minusDays(1),
            weekdayMask = RecurrenceCalculator.weekdayBit(DayOfWeek.MONDAY),
        )

        assertEquals(
            listOf(monday),
            RecurrenceCalculator.dueDates(rule, monday),
        )
    }

    @Test
    fun monthlyRuleSkipsMonthsWithoutRequestedDay() {
        val rule = rule(
            kind = RepeatKind.MONTHLY,
            createdOn = LocalDate.of(2026, 1, 31),
            generatedThrough = LocalDate.of(2026, 1, 31),
            monthDay = 31,
        )

        val dates = RecurrenceCalculator.dueDates(rule, LocalDate.of(2026, 3, 31))

        assertEquals(listOf(LocalDate.of(2026, 3, 31)), dates)
    }

    @Test
    fun onceRuleOnlyGeneratesItsCreationDate() {
        val created = LocalDate.of(2026, 12, 10)
        val rule = rule(
            kind = RepeatKind.ONCE,
            createdOn = created,
            generatedThrough = created.minusDays(1),
        )

        assertEquals(
            listOf(created),
            RecurrenceCalculator.dueDates(rule, LocalDate.of(2026, 12, 13)),
        )
        assertTrue(RecurrenceCalculator.dueDates(rule.copy(generatedThrough = created), created).isEmpty())
    }

    private fun rule(
        kind: RepeatKind,
        createdOn: LocalDate,
        generatedThrough: LocalDate,
        weekdayMask: Int = 0,
        monthDay: Int? = null,
    ) = ActionRuleEntity(
        id = 1,
        title = "Open the document",
        estimatedMinutes = 5,
        repeatKind = kind,
        weekdaysMask = weekdayMask,
        monthDay = monthDay,
        createdOn = createdOn,
        generatedThrough = generatedThrough,
    )
}
