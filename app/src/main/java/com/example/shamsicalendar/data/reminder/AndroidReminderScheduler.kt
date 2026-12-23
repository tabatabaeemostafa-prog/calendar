package com.example.shamsicalendar.data.reminder

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import com.example.shamsicalendar.domain.reminder.RepeatCalculator
import java.util.TimeZone

/**
 * Schedules local reminder notifications using AlarmManager.
 * Uses exact alarms when the platform allows them and falls back to inexact
 * wake-up alarms otherwise. Everything works fully offline.
 */
class AndroidReminderScheduler(
    context: Context,
    private val timeZoneProvider: () -> TimeZone = { TimeZone.getDefault() },
    private val nowProvider: () -> Long = { System.currentTimeMillis() }
) : ReminderScheduler {

    private val appContext = context.applicationContext
    private val alarmManager = appContext.getSystemService(Context.ALARM_SERVICE) as AlarmManager

    override fun schedule(reminder: Reminder) {
        scheduleInternal(reminder, afterOccurrenceMs = null)
    }

    override fun scheduleNext(reminder: Reminder, previousOccurrenceMs: Long) {
        scheduleInternal(reminder, afterOccurrenceMs = previousOccurrenceMs)
    }

    override fun rescheduleAll(reminders: List<Reminder>) {
        val now = nowProvider()
        val timeZone = timeZoneProvider()
        reminders.forEach { reminder ->
            cancel(reminder.id)
            if (!reminder.isEnabled) return@forEach
            val next = RepeatCalculator.nextAlarmAfter(
                reminder = reminder,
                afterOccurrenceMs = null,
                nowMs = now,
                timeZone = timeZone
            ) ?: return@forEach
            setAlarm(reminder.id, next.first, next.second)
        }
    }

    override fun cancel(reminderId: Long) {
        val pendingIntent = PendingIntent.getBroadcast(
            appContext,
            requestCode(reminderId),
            baseIntent(reminderId),
            PendingIntent.FLAG_NO_CREATE or PendingIntent.FLAG_IMMUTABLE
        ) ?: return
        alarmManager.cancel(pendingIntent)
        pendingIntent.cancel()
    }

    private fun scheduleInternal(reminder: Reminder, afterOccurrenceMs: Long?) {
        cancel(reminder.id)
        val next = RepeatCalculator.nextAlarmAfter(
            reminder = reminder,
            afterOccurrenceMs = afterOccurrenceMs,
            nowMs = nowProvider(),
            timeZone = timeZoneProvider()
        ) ?: return
        setAlarm(reminder.id, next.first, next.second)
    }

    private fun setAlarm(reminderId: Long, occurrenceMs: Long, alarmAtMs: Long) {
        val intent = baseIntent(reminderId).apply {
            putExtra(EXTRA_REMINDER_ID, reminderId)
            putExtra(EXTRA_OCCURRENCE_MS, occurrenceMs)
        }
        val pendingIntent = PendingIntent.getBroadcast(
            appContext,
            requestCode(reminderId),
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val canUseExact = Build.VERSION.SDK_INT < Build.VERSION_CODES.S ||
            alarmManager.canScheduleExactAlarms()

        if (canUseExact) {
            try {
                alarmManager.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, alarmAtMs, pendingIntent)
                return
            } catch (_: SecurityException) {
                // Permission was revoked between check and call; fall through to inexact alarm.
            }
        }
        alarmManager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, alarmAtMs, pendingIntent)
    }

    private fun baseIntent(reminderId: Long): Intent {
        return Intent(appContext, ReminderNotificationReceiver::class.java).apply {
            action = ACTION_REMINDER
            data = Uri.parse("shamsi-reminder://$reminderId")
        }
    }

    private fun requestCode(reminderId: Long): Int {
        return (reminderId xor (reminderId ushr 32)).toInt()
    }

    companion object {
        const val ACTION_REMINDER = "com.example.shamsicalendar.action.REMINDER"
        const val EXTRA_REMINDER_ID = "extra_reminder_id"
        const val EXTRA_OCCURRENCE_MS = "extra_occurrence_ms"
    }
}
