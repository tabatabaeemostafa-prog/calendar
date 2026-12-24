package com.example.shamsicalendar.data.reminder

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.example.shamsicalendar.data.reminder.AndroidReminderScheduler
import com.example.shamsicalendar.data.reminder.ReminderDatabase
import com.example.shamsicalendar.data.reminder.ReminderNotificationHelper
import com.example.shamsicalendar.data.reminder.ReminderRepository
import com.example.shamsicalendar.domain.reminder.ReminderDeliveryHandler
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

/**
 * Receives scheduled reminder alarms, delegates delivery to
 * [ReminderDeliveryHandler] (local notification + next occurrence scheduling).
 */
class ReminderNotificationReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != AndroidReminderScheduler.ACTION_REMINDER) return
        val reminderId = intent.getLongExtra(AndroidReminderScheduler.EXTRA_REMINDER_ID, -1L)
        if (reminderId <= 0L) return

        val occurrenceExtra = intent.getLongExtra(AndroidReminderScheduler.EXTRA_OCCURRENCE_MS, -1L)
        val occurrenceMs = if (occurrenceExtra > 0L) occurrenceExtra else null
        val pendingResult = goAsync()
        val appContext = context.applicationContext

        CoroutineScope(Dispatchers.Main.immediate).launch {
            try {
                val dao = ReminderDatabase.getInstance(appContext).reminderDao()
                val scheduler = AndroidReminderScheduler(appContext)
                val handler = ReminderDeliveryHandler(
                    repository = ReminderRepository(dao),
                    scheduler = scheduler,
                    notificationNotifier = { reminder ->
                        ReminderNotificationHelper.showReminderNotification(appContext, reminder)
                    },
                    alarmNotifier = { reminder ->
                        ReminderNotificationHelper.showAlarmNotification(appContext, reminder)
                        ReminderAlarmPlayer.play(appContext)
                    }
                )
                handler.handle(reminderId, occurrenceMs)
            } finally {
                pendingResult.finish()
            }
        }
    }
}
