package com.example.shamsicalendar.domain.reminder

import com.example.shamsicalendar.data.reminder.NotificationMethod
import com.example.shamsicalendar.data.reminder.Reminder
import com.example.shamsicalendar.data.reminder.ReminderRepository
import com.example.shamsicalendar.data.reminder.ReminderScheduler
import com.example.shamsicalendar.data.reminder.RepeatType
import java.util.TimeZone

/**
 * Handles a fired reminder alarm: loads the latest reminder from local storage,
 * verifies that the reminder is still enabled and not expired, delivers it
 * according to its selected [NotificationMethod] (a normal local notification
 * or an alarm with the device default alarm sound), then schedules the next
 * occurrence (or cancels everything for disabled/deleted/expired reminders and
 * for one-shot reminders that have already executed).
 *
 * Kept free of Android framework types so the delivery policy can be covered by
 * fast JVM unit tests; the BroadcastReceiver only wires Android dependencies.
 */
class ReminderDeliveryHandler(
    private val repository: ReminderRepository,
    private val scheduler: ReminderScheduler,
    private val notificationNotifier: (Reminder) -> Unit,
    private val alarmNotifier: (Reminder) -> Unit,
    private val timeZoneProvider: () -> TimeZone = { TimeZone.getDefault() },
    private val nowProvider: () -> Long = { System.currentTimeMillis() }
) {

    suspend fun handle(reminderId: Long, occurrenceMs: Long?) {
        val reminder = repository.getById(reminderId)
        val now = nowProvider()
        val timeZone = timeZoneProvider()

        if (reminder != null &&
            RepeatCalculator.shouldDeliver(reminder, occurrenceMs, now, timeZone)
        ) {
            deliver(reminder)
            if (reminder.repeatType == RepeatType.NONE || reminder.repeatUnit == null) {
                // A single-shot reminder is executed exactly once. Mark it as
                // disabled/executed so it is never scheduled or delivered again.
                repository.save(reminder.copy(isEnabled = false, updatedAt = now))
                scheduler.cancel(reminder.id)
            } else if (occurrenceMs != null) {
                scheduler.scheduleNext(reminder, occurrenceMs)
            } else {
                scheduler.schedule(reminder)
            }
        } else {
            // Disabled, deleted or expired reminder: make sure nothing remains scheduled.
            scheduler.cancel(reminderId)
        }
    }

    private fun deliver(reminder: Reminder) {
        when (reminder.notificationMethod) {
            NotificationMethod.ALARM -> alarmNotifier(reminder)
            NotificationMethod.NOTIFICATION -> notificationNotifier(reminder)
            // NONE is rejected by validation; if a legacy row still has it,
            // fall back to a normal notification so the reminder is not lost.
            NotificationMethod.NONE -> notificationNotifier(reminder)
        }
    }
}
