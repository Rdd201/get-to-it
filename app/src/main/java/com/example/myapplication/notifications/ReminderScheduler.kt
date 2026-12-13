package com.example.myapplication.notifications

import android.content.Context
import androidx.work.ExistingWorkPolicy
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager
import com.example.myapplication.data.ActionRepository
import com.example.myapplication.data.PreferencesRepository
import com.example.myapplication.data.UserSettings
import com.example.myapplication.domain.ReminderScheduleCalculator
import com.example.myapplication.domain.ReminderWindow
import kotlinx.coroutines.flow.first
import java.time.Duration
import java.time.ZonedDateTime
import java.util.concurrent.TimeUnit

class ReminderScheduler(
    context: Context,
    private val preferencesRepository: PreferencesRepository,
    private val actionRepository: ActionRepository,
) {
    private val appContext = context.applicationContext
    private val workManager = WorkManager.getInstance(appContext)

    suspend fun reconcile(now: ZonedDateTime = ZonedDateTime.now()): ZonedDateTime? {
        actionRepository.syncRecurrences(now.toLocalDate())
        val settings = preferencesRepository.settings.first()
        val hasAction = actionRepository.getCurrentAction() != null
        if (!settings.notificationsEnabled || !hasAction) {
            cancel()
            return null
        }

        val window = settings.toWindow()
        val target = if (settings.isPausedToday(now.toLocalDate())) {
            ReminderScheduleCalculator.nextActiveStart(now, window)
        } else {
            ReminderScheduleCalculator.nextSlot(now, window)
        }
        enqueueAt(target, now)
        return target
    }

    suspend fun snoozeTenMinutes(now: ZonedDateTime = ZonedDateTime.now()): ZonedDateTime? {
        val settings = preferencesRepository.settings.first()
        if (!settings.notificationsEnabled || settings.isPausedToday(now.toLocalDate())) {
            return null
        }
        val window = settings.toWindow()
        val requested = ReminderScheduleCalculator.tenMinutesFrom(now)
        val target = if (!ReminderScheduleCalculator.isInside(requested, window)) {
            ReminderScheduleCalculator.nextActiveStart(now, window)
        } else {
            requested
        }
        enqueueAt(target, now)
        return target
    }

    fun cancel() {
        workManager.cancelUniqueWork(WORK_NAME)
    }

    private fun enqueueAt(target: ZonedDateTime, now: ZonedDateTime) {
        val delay = Duration.between(now, target).toMillis().coerceAtLeast(0)
        val request = OneTimeWorkRequestBuilder<ReminderWorker>()
            .setInitialDelay(delay, TimeUnit.MILLISECONDS)
            .build()
        workManager.enqueueUniqueWork(WORK_NAME, ExistingWorkPolicy.REPLACE, request)
    }

    companion object {
        private const val WORK_NAME = "get_to_it_reminder_tick"
    }
}

fun UserSettings.toWindow(): ReminderWindow = ReminderWindow(
    startMinutes = startMinutes,
    endMinutes = endMinutes,
    intervalMinutes = intervalMinutes,
)
