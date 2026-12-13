package com.example.myapplication

import android.app.Application
import com.example.myapplication.data.ActionRepository
import com.example.myapplication.data.AppDatabase
import com.example.myapplication.data.PreferencesRepository
import com.example.myapplication.notifications.ReminderNotification
import com.example.myapplication.notifications.ReminderScheduler
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

class GetToItApplication : Application() {
    val database: AppDatabase by lazy { AppDatabase.create(this) }
    val preferencesRepository: PreferencesRepository by lazy { PreferencesRepository(this) }
    val actionRepository: ActionRepository by lazy { ActionRepository(database) }
    val reminderScheduler: ReminderScheduler by lazy {
        ReminderScheduler(this, preferencesRepository, actionRepository)
    }

    override fun onCreate() {
        super.onCreate()
        ReminderNotification.createChannel(this)
        CoroutineScope(SupervisorJob() + Dispatchers.IO).launch {
            reminderScheduler.reconcile()
        }
    }
}
