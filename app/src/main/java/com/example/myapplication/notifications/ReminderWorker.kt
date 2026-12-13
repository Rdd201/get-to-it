package com.example.myapplication.notifications

import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import com.example.myapplication.GetToItApplication
import com.example.myapplication.domain.ReminderScheduleCalculator
import kotlinx.coroutines.flow.first
import java.time.ZonedDateTime

class ReminderWorker(
    appContext: Context,
    params: WorkerParameters,
) : CoroutineWorker(appContext, params) {
    override suspend fun doWork(): Result {
        val app = applicationContext as GetToItApplication
        val now = ZonedDateTime.now()
        app.actionRepository.syncRecurrences(now.toLocalDate())
        val settings = app.preferencesRepository.settings.first()
        val window = settings.toWindow()

        if (
            !settings.notificationsEnabled ||
            settings.isPausedToday(now.toLocalDate()) ||
            !ReminderScheduleCalculator.isInside(now, window)
        ) {
            app.reminderScheduler.reconcile(now)
            return Result.success()
        }

        val current = app.actionRepository.getCurrentAction()
        if (current == null) {
            ReminderNotification.cancel(applicationContext)
            app.reminderScheduler.cancel()
            return Result.success()
        }

        ReminderNotification.show(applicationContext, current)
        app.reminderScheduler.reconcile(now)
        return Result.success()
    }
}
