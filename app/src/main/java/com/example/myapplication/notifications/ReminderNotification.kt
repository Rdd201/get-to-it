package com.example.myapplication.notifications

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.example.myapplication.MainActivity
import com.example.myapplication.R
import com.example.myapplication.data.QueueItem

object ReminderNotification {
    const val CHANNEL_ID = "get_to_it_reminders"
    const val NOTIFICATION_ID = 4101

    fun createChannel(context: Context) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return
        val channel = NotificationChannel(
            CHANNEL_ID,
            "Get to It / 该做正事了",
            NotificationManager.IMPORTANCE_DEFAULT,
        ).apply {
            description = "Small actions and reminders / 微行动与提醒"
        }
        context.getSystemService(NotificationManager::class.java)
            .createNotificationChannel(channel)
    }

    fun show(context: Context, action: QueueItem) {
        if (
            Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) !=
            PackageManager.PERMISSION_GRANTED
        ) {
            return
        }
        createChannel(context)

        val duration = action.estimatedMinutes?.let { "$it min / $it 分钟" }
        val message = listOfNotNull(action.title, duration).joinToString("\n")
        val completeIntent = Intent(context, MainActivity::class.java).apply {
            setAction(MainActivity.ACTION_COMPLETE)
            putExtra(MainActivity.EXTRA_OCCURRENCE_ID, action.occurrenceId)
        }
        val snoozeIntent = Intent(context, ReminderActionReceiver::class.java).apply {
            setAction(ReminderActionReceiver.ACTION_SNOOZE)
            putExtra(ReminderActionReceiver.EXTRA_OCCURRENCE_ID, action.occurrenceId)
        }
        val openIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP
        }

        val completePendingIntent = PendingIntent.getActivity(
            context,
            action.occurrenceId.hashCode() * 31 + 1,
            completeIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
        val snoozePendingIntent = PendingIntent.getBroadcast(
            context,
            action.occurrenceId.hashCode() * 31 + 2,
            snoozeIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
        val openPendingIntent = PendingIntent.getActivity(
            context,
            action.occurrenceId.hashCode() * 31 + 3,
            openIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )

        val notification = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_notification)
            .setContentTitle("Get to It / 该做正事了")
            .setContentText(action.title)
            .setStyle(NotificationCompat.BigTextStyle().bigText(message))
            .setContentIntent(openPendingIntent)
            .setAutoCancel(true)
            .setOnlyAlertOnce(false)
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .addAction(0, "Done / 完成", completePendingIntent)
            .addAction(0, "Defer 10 min / 延后", snoozePendingIntent)
            .build()

        NotificationManagerCompat.from(context).notify(NOTIFICATION_ID, notification)
    }

    fun cancel(context: Context) {
        NotificationManagerCompat.from(context).cancel(NOTIFICATION_ID)
    }
}
