package com.example.shamsicalendar.data.reminder

interface ReminderScheduler {
    fun schedule(reminder: Reminder)
    fun scheduleNext(reminder: Reminder, previousOccurrenceMs: Long)
    fun cancel(reminderId: Long)
    fun rescheduleAll(reminders: List<Reminder>)
}
