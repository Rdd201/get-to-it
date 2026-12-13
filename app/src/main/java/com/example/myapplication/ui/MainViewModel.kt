package com.example.myapplication.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.myapplication.GetToItApplication
import com.example.myapplication.data.ActionRuleEntity
import com.example.myapplication.data.CompletionRecordEntity
import com.example.myapplication.data.ExecutionStats
import com.example.myapplication.data.QueueItem
import com.example.myapplication.data.RepeatKind
import com.example.myapplication.data.UserSettings
import com.example.myapplication.domain.StatsCalculator
import com.example.myapplication.notifications.ReminderNotification
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.time.LocalDate

class MainViewModel(application: Application) : AndroidViewModel(application) {
    private val app = application as GetToItApplication
    private val repository = app.actionRepository
    private val preferences = app.preferencesRepository

    val settings: StateFlow<UserSettings?> = preferences.settings.stateIn(
        viewModelScope,
        SharingStarted.WhileSubscribed(5_000),
        null,
    )

    val queue: StateFlow<List<QueueItem>> = repository.queue.stateIn(
        viewModelScope,
        SharingStarted.WhileSubscribed(5_000),
        emptyList(),
    )

    val history: StateFlow<List<CompletionRecordEntity>> = repository.history.stateIn(
        viewModelScope,
        SharingStarted.WhileSubscribed(5_000),
        emptyList(),
    )

    val repeatingRules: StateFlow<List<ActionRuleEntity>> = repository.repeatingRules.stateIn(
        viewModelScope,
        SharingStarted.WhileSubscribed(5_000),
        emptyList(),
    )

    private val todayTicker = flow {
        while (true) {
            emit(LocalDate.now())
            delay(60_000)
        }
    }

    val stats: StateFlow<ExecutionStats> = combine(history, todayTicker) { records, today ->
        StatsCalculator.calculate(records, today)
    }.stateIn(
        viewModelScope,
        SharingStarted.WhileSubscribed(5_000),
        ExecutionStats(),
    )

    val completionTarget = MutableStateFlow<QueueItem?>(null)
    val message = MutableStateFlow<String?>(null)

    fun finishOnboarding(
        startMinutes: Int,
        endMinutes: Int,
        intervalMinutes: Int,
        firstTitle: String,
        firstMinutes: Int?,
    ) {
        perform {
            preferences.setSchedule(startMinutes, endMinutes, intervalMinutes)
            if (firstTitle.isNotBlank()) {
                repository.createAction(
                    title = firstTitle,
                    estimatedMinutes = firstMinutes,
                    repeatKind = RepeatKind.ONCE,
                    weekdaysMask = 0,
                    monthDay = null,
                )
            }
            preferences.setOnboardingComplete(true)
            app.reminderScheduler.reconcile()
        }
    }

    fun addAction(
        title: String,
        estimatedMinutes: Int?,
        repeatKind: RepeatKind,
        weekdaysMask: Int,
        monthDay: Int?,
    ) {
        perform {
            repository.createAction(
                title = title,
                estimatedMinutes = estimatedMinutes,
                repeatKind = repeatKind,
                weekdaysMask = weekdaysMask,
                monthDay = monthDay,
            )
            app.reminderScheduler.reconcile()
        }
    }

    fun updateAction(
        ruleId: Long,
        title: String,
        estimatedMinutes: Int?,
        repeatKind: RepeatKind,
        weekdaysMask: Int,
        monthDay: Int?,
    ) {
        perform {
            repository.updateAction(
                ruleId = ruleId,
                title = title,
                estimatedMinutes = estimatedMinutes,
                repeatKind = repeatKind,
                weekdaysMask = weekdaysMask,
                monthDay = monthDay,
            )
            app.reminderScheduler.reconcile()
        }
    }

    fun deleteOccurrence(occurrenceId: Long) {
        perform {
            repository.deleteOccurrence(occurrenceId)
            ReminderNotification.cancel(app)
            app.reminderScheduler.reconcile()
        }
    }

    fun deleteRule(ruleId: Long, removePending: Boolean) {
        perform {
            repository.deleteRule(ruleId, removePending)
            ReminderNotification.cancel(app)
            app.reminderScheduler.reconcile()
        }
    }

    fun reorder(orderedIds: List<Long>) {
        perform {
            repository.reorder(orderedIds)
            ReminderNotification.cancel(app)
            app.reminderScheduler.reconcile()
        }
    }

    fun openCompletion(item: QueueItem) {
        completionTarget.value = item
    }

    fun openCompletion(occurrenceId: Long) {
        viewModelScope.launch {
            completionTarget.value = repository.queue.first()
                .firstOrNull { it.occurrenceId == occurrenceId }
        }
    }

    fun dismissCompletion() {
        completionTarget.value = null
    }

    fun complete(review: String) {
        val target = completionTarget.value ?: return
        perform {
            val completed = repository.completeAction(target.occurrenceId, review)
            if (completed) {
                completionTarget.value = null
                ReminderNotification.cancel(app)
                app.reminderScheduler.reconcile()
            }
        }
    }

    fun updateReview(recordId: Long, review: String) {
        perform { repository.updateReview(recordId, review) }
    }

    fun deleteHistoryRecord(recordId: Long) {
        perform { repository.deleteCompletion(recordId) }
    }

    fun clearHistory() {
        perform { repository.clearHistory() }
    }

    fun setNotificationsEnabled(enabled: Boolean) {
        perform {
            preferences.setNotificationsEnabled(enabled)
            if (!enabled) ReminderNotification.cancel(app)
            app.reminderScheduler.reconcile()
        }
    }

    fun setSchedule(startMinutes: Int, endMinutes: Int, intervalMinutes: Int) {
        if (startMinutes >= endMinutes) {
            message.value = "End time must be later than start time / 结束时间必须晚于开始时间"
            return
        }
        perform {
            preferences.setSchedule(startMinutes, endMinutes, intervalMinutes)
            app.reminderScheduler.reconcile()
        }
    }

    fun setPausedToday(paused: Boolean) {
        perform {
            preferences.setPausedToday(paused)
            if (paused) ReminderNotification.cancel(app)
            app.reminderScheduler.reconcile()
        }
    }

    fun deferTenMinutes() {
        perform {
            ReminderNotification.cancel(app)
            app.reminderScheduler.snoozeTenMinutes()
        }
    }

    fun reconcileSchedule() {
        perform { app.reminderScheduler.reconcile() }
    }

    fun clearMessage() {
        message.value = null
    }

    private fun perform(block: suspend () -> Unit) {
        viewModelScope.launch {
            try {
                block()
            } catch (error: Exception) {
                message.value = error.message ?: "Something went wrong / 出了点问题"
            }
        }
    }
}
