package com.example.myapplication.domain

import com.example.myapplication.data.ActionRuleEntity
import com.example.myapplication.data.RepeatKind
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.YearMonth

object RecurrenceCalculator {
    fun dueDates(rule: ActionRuleEntity, through: LocalDate): List<LocalDate> {
        if (!rule.isActive || through.isBefore(rule.generatedThrough.plusDays(1))) {
            return emptyList()
        }

        val firstDate = rule.generatedThrough.plusDays(1)
        return when (rule.repeatKind) {
            RepeatKind.ONCE -> {
                if (!rule.createdOn.isBefore(firstDate) && !rule.createdOn.isAfter(through)) {
                    listOf(rule.createdOn)
                } else {
                    emptyList()
                }
            }
            RepeatKind.DAILY -> generateSequence(firstDate) { it.plusDays(1) }
                .takeWhile { !it.isAfter(through) }
                .toList()
            RepeatKind.WEEKDAYS -> generateSequence(firstDate) { it.plusDays(1) }
                .takeWhile { !it.isAfter(through) }
                .filter { matchesWeekday(rule.weekdaysMask, it.dayOfWeek) }
                .toList()
            RepeatKind.MONTHLY -> generateSequence(firstDate) { it.plusDays(1) }
                .takeWhile { !it.isAfter(through) }
                .filter { date ->
                    val desiredDay = rule.monthDay ?: return@filter false
                    desiredDay <= YearMonth.from(date).lengthOfMonth() &&
                        date.dayOfMonth == desiredDay
                }
                .toList()
        }
    }

    fun matches(rule: ActionRuleEntity, date: LocalDate): Boolean =
        when (rule.repeatKind) {
            RepeatKind.ONCE -> date == rule.createdOn
            RepeatKind.DAILY -> true
            RepeatKind.WEEKDAYS -> matchesWeekday(rule.weekdaysMask, date.dayOfWeek)
            RepeatKind.MONTHLY -> rule.monthDay?.let {
                it <= date.lengthOfMonth() && date.dayOfMonth == it
            } ?: false
        }

    fun weekdayBit(dayOfWeek: DayOfWeek): Int = 1 shl (dayOfWeek.value - 1)

    fun matchesWeekday(mask: Int, dayOfWeek: DayOfWeek): Boolean =
        mask and weekdayBit(dayOfWeek) != 0
}
