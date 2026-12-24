package com.example.shamsicalendar.data.reminder

import android.content.Context
import kotlinx.coroutines.launch

/**
 * Rebuilds AlarmManager registrations from the local Room database. This is
 * intentionally independent of any Activity, ViewModel or Compose state so it
 * can be invoked from app startup, boot/time-change broadcasts and permission
 * changes.
 */
object ReminderRescheduler {

    suspend fun rescheduleAll(context: Context) {
        val appContext = context.applicationContext
        val reminders = ReminderDatabase.getInstance(appContext).reminderDao().getAll()
        AndroidReminderScheduler(appContext).rescheduleAll(reminders)
    }

    fun rescheduleAllAsync(context: Context) {
        val appContext = context.applicationContext
        ReminderWorkScope.scope.launch {
            rescheduleAll(appContext)
        }
    }
}
