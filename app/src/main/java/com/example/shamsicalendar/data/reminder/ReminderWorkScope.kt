package com.example.shamsicalendar.data.reminder

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob

/**
 * Application-wide scope for short local reminder operations (save, delete,
 * toggle, reschedule). Operations launched here are not cancelled when the
 * Activity/ViewModel goes away because the user leaves or swipes the app from
 * recents; the persisted reminder and its AlarmManager registration therefore
 * always finish consistently.
 */
object ReminderWorkScope {
    val scope: CoroutineScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
}
