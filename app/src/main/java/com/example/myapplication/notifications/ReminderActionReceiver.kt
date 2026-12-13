package com.example.myapplication.notifications

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.example.myapplication.GetToItApplication
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

class ReminderActionReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != ACTION_SNOOZE) return
        val pendingResult = goAsync()
        val app = context.applicationContext as GetToItApplication
        CoroutineScope(SupervisorJob() + Dispatchers.IO).launch {
            try {
                val occurrenceId = intent.getLongExtra(EXTRA_OCCURRENCE_ID, -1L)
                val current = app.actionRepository.getCurrentAction()
                if (current?.occurrenceId == occurrenceId) {
                    ReminderNotification.cancel(context)
                    app.reminderScheduler.snoozeTenMinutes()
                }
            } finally {
                pendingResult.finish()
            }
        }
    }

    companion object {
        const val ACTION_SNOOZE = "com.example.myapplication.SNOOZE_REMINDER"
        const val EXTRA_OCCURRENCE_ID = "occurrence_id"
    }
}
