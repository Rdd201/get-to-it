package com.example.myapplication.data

import androidx.room.withTransaction
import com.example.myapplication.domain.RecurrenceCalculator
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import java.time.LocalDate

class ActionRepository(
    private val database: AppDatabase,
) {
    private val dao = database.actionDao()
    private val syncMutex = Mutex()

    val queue: Flow<List<QueueItem>> = dao.observeQueue().map { rows ->
        rows.map { row ->
            QueueItem(
                occurrenceId = row.occurrenceId,
                ruleId = row.ruleId,
                title = row.title,
                estimatedMinutes = row.estimatedMinutes,
                repeatKind = RepeatKind.valueOf(row.repeatKind),
                weekdaysMask = row.weekdaysMask,
                monthDay = row.monthDay,
                dueDate = row.dueDate,
                sortOrder = row.sortOrder,
            )
        }
    }

    val repeatingRules: Flow<List<ActionRuleEntity>> = dao.observeRepeatingRules()
    val history: Flow<List<CompletionRecordEntity>> = dao.observeCompletions()

    suspend fun createAction(
        title: String,
        estimatedMinutes: Int?,
        repeatKind: RepeatKind,
        weekdaysMask: Int,
        monthDay: Int?,
        today: LocalDate = LocalDate.now(),
    ) {
        validateAction(title, estimatedMinutes, repeatKind, weekdaysMask, monthDay)
        val rule = ActionRuleEntity(
            title = title.trim(),
            estimatedMinutes = estimatedMinutes,
            repeatKind = repeatKind,
            weekdaysMask = weekdaysMask,
            monthDay = monthDay,
            createdOn = today,
            generatedThrough = today.minusDays(1),
        )
        dao.insertRule(rule)
        syncRecurrences(today)
    }

    suspend fun updateAction(
        ruleId: Long,
        title: String,
        estimatedMinutes: Int?,
        repeatKind: RepeatKind,
        weekdaysMask: Int,
        monthDay: Int?,
    ) {
        validateAction(title, estimatedMinutes, repeatKind, weekdaysMask, monthDay)
        val current = dao.getRule(ruleId) ?: return
        dao.updateRule(
            current.copy(
                title = title.trim(),
                estimatedMinutes = estimatedMinutes,
                repeatKind = repeatKind,
                weekdaysMask = weekdaysMask,
                monthDay = monthDay,
                isActive = true,
            ),
        )
    }

    suspend fun deleteOccurrence(occurrenceId: Long) {
        val row = dao.getQueueRow(occurrenceId) ?: return
        database.withTransaction {
            dao.deletePending(occurrenceId)
            if (RepeatKind.valueOf(row.repeatKind) == RepeatKind.ONCE) {
                dao.deleteRule(row.ruleId)
            }
        }
    }

    suspend fun deleteRule(ruleId: Long, removePending: Boolean) {
        database.withTransaction {
            if (removePending) {
                dao.deleteRule(ruleId)
            } else {
                dao.deactivateRule(ruleId)
            }
        }
    }

    suspend fun reorder(orderedOccurrenceIds: List<Long>) {
        database.withTransaction {
            orderedOccurrenceIds.forEachIndexed { index, occurrenceId ->
                dao.updateSortOrder(occurrenceId, index.toLong())
            }
        }
    }

    suspend fun completeAction(
        occurrenceId: Long,
        reviewText: String,
        completedAt: Long = System.currentTimeMillis(),
    ): Boolean {
        val review = reviewText.trim()
        require(review.isNotEmpty()) { "A short reflection is required." }
        require(review.length <= 500) { "Reflection must be 500 characters or fewer." }

        return database.withTransaction {
            val row = dao.getQueueRow(occurrenceId) ?: return@withTransaction false
            dao.insertCompletion(
                CompletionRecordEntity(
                    ruleId = row.ruleId,
                    titleSnapshot = row.title,
                    estimatedMinutesSnapshot = row.estimatedMinutes,
                    reviewText = review,
                    dueDate = row.dueDate,
                    completedAt = completedAt,
                ),
            )
            dao.deletePending(occurrenceId)
            if (RepeatKind.valueOf(row.repeatKind) == RepeatKind.ONCE) {
                dao.deactivateRule(row.ruleId)
            }
            true
        }
    }

    suspend fun updateReview(id: Long, reviewText: String) {
        val review = reviewText.trim()
        require(review.isNotEmpty()) { "A short reflection is required." }
        require(review.length <= 500) { "Reflection must be 500 characters or fewer." }
        dao.updateReview(id, review)
    }

    suspend fun deleteCompletion(id: Long) = dao.deleteCompletion(id)

    suspend fun clearHistory() = dao.clearCompletions()

    suspend fun getCurrentAction(): QueueItem? = queue.first().firstOrNull()

    suspend fun getAllCompletions(): List<CompletionRecordEntity> = dao.getAllCompletions()

    suspend fun getRule(ruleId: Long): ActionRuleEntity? = dao.getRule(ruleId)

    suspend fun syncRecurrences(today: LocalDate = LocalDate.now()) {
        syncMutex.withLock {
            val rules = dao.getActiveRules()
            val generated = rules
                .flatMap { rule ->
                    RecurrenceCalculator.dueDates(rule, today).map { date -> rule.id to date }
                }
                .sortedWith(compareBy<Pair<Long, LocalDate>> { it.second }.thenBy { it.first })

            database.withTransaction {
                var nextOrder = dao.getMaxSortOrder() + 1
                generated.forEach { (ruleId, dueDate) ->
                    dao.insertPending(
                        PendingActionEntity(
                            ruleId = ruleId,
                            dueDate = dueDate,
                            sortOrder = nextOrder,
                        ),
                    )
                    nextOrder += 1
                }
                rules.forEach { rule ->
                    if (rule.generatedThrough.isBefore(today)) {
                        dao.updateGeneratedThrough(rule.id, today)
                    }
                }
            }
        }
    }

    private fun validateAction(
        title: String,
        estimatedMinutes: Int?,
        repeatKind: RepeatKind,
        weekdaysMask: Int,
        monthDay: Int?,
    ) {
        require(title.trim().isNotEmpty()) { "Action title is required." }
        require(title.trim().length <= 100) { "Action title must be 100 characters or fewer." }
        require(estimatedMinutes == null || estimatedMinutes in setOf(2, 5, 10)) {
            "Choose 2, 5, or 10 minutes."
        }
        require(repeatKind != RepeatKind.WEEKDAYS || weekdaysMask != 0) {
            "Choose at least one weekday."
        }
        require(repeatKind != RepeatKind.MONTHLY || (monthDay != null && monthDay in 1..31)) {
            "Choose a day from 1 to 31."
        }
    }
}
