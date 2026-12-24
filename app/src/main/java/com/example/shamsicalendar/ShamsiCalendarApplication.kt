package com.example.shamsicalendar

import android.app.Application
import com.example.shamsicalendar.data.reminder.ReminderNotificationHelper

/**
 * Application entry point used for initialization that must not depend on an
 * Activity or Compose being alive (for example notification channels needed by
 * background alarm broadcasts on a cold-start process).
 */
class ShamsiCalendarApplication : Application() {

    override fun onCreate() {
        super.onCreate()
        ReminderNotificationHelper.createChannel(this)
    }
}
