package com.example.shamsicalendar.data.reminder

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
import com.example.shamsicalendar.MainActivity
import com.example.shamsicalendar.R
import com.example.shamsicalendar.ui.reminder.AlarmActivity

object ReminderNotificationHelper {

    const val CHANNEL_ID = "shamsi_calendar_reminders"
    const val CHANNEL_NAME = "یادآوری‌ها"
    private const val CHANNEL_DESCRIPTION = "اعلان یادآوری‌های تقویم شمسی"

    const val ALARM_CHANNEL_ID = "shamsi_calendar_alarm"
    const val ALARM_CHANNEL_NAME = "آلارم‌های یادآوری"
    private const val ALARM_CHANNEL_DESCRIPTION = "آلارم یادآوری‌های تقویم شمسی"

    private const val DEFAULT_BODY = "زمان یادآوری فرا رسید"

    fun createChannel(context: Context) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return
        val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager

        if (manager.getNotificationChannel(CHANNEL_ID) == null) {
            val channel = NotificationChannel(
                CHANNEL_ID,
                CHANNEL_NAME,
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = CHANNEL_DESCRIPTION
                enableVibration(true)
            }
            manager.createNotificationChannel(channel)
        }

        if (manager.getNotificationChannel(ALARM_CHANNEL_ID) == null) {
            val alarmChannel = NotificationChannel(
                ALARM_CHANNEL_ID,
                ALARM_CHANNEL_NAME,
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = ALARM_CHANNEL_DESCRIPTION
                // The default alarm ringtone is played separately with USAGE_ALARM,
                // so the channel itself stays silent and does not double-play sound.
                setSound(null, null)
                enableVibration(true)
            }
            manager.createNotificationChannel(alarmChannel)
        }
    }

    fun canPostNotifications(context: Context): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
        } else {
            NotificationManagerCompat.from(context).areNotificationsEnabled()
        }
    }

    /** Shows only a normal local notification; no alarm audio is started here. */
    fun showReminderNotification(context: Context, reminder: Reminder) {
        if (!canPostNotifications(context)) return
        createChannel(context)

        val launchIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val contentIntent = PendingIntent.getActivity(
            context,
            reminder.id.toInt(),
            launchIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val body = reminderBody(reminder)
        val notification = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_notification)
            .setContentTitle(reminder.title)
            .setContentText(body)
            .setStyle(NotificationCompat.BigTextStyle().bigText(body))
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setCategory(NotificationCompat.CATEGORY_REMINDER)
            .setAutoCancel(true)
            .setContentIntent(contentIntent)
            .build()

        try {
            NotificationManagerCompat.from(context).notify(reminder.id.toInt(), notification)
        } catch (_: SecurityException) {
            // Notification permission was revoked; nothing else to do.
        }
    }

    /**
     * Shows the high-priority full-screen/heads-up alarm notification.
     * The alarm sound itself is always the device default alarm ringtone and is
     * started by [ReminderAlarmPlayer] (never a bundled or downloaded sound).
     */
    fun showAlarmNotification(context: Context, reminder: Reminder) {
        if (!canPostNotifications(context)) return
        createChannel(context)

        val alarmIntent = AlarmActivity.createAlarmIntent(
            context = context,
            reminderId = reminder.id,
            title = reminder.title,
            description = reminder.description,
            timeText = reminder.time.formatFa()
        )
        val fullScreenPendingIntent = PendingIntent.getActivity(
            context,
            reminder.id.toInt(),
            alarmIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val stopIntent = AlarmActivity.createStopIntent(context, reminder.id)
        val stopPendingIntent = PendingIntent.getActivity(
            context,
            stopRequestCode(reminder.id),
            stopIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val body = reminderBody(reminder)
        val notification = NotificationCompat.Builder(context, ALARM_CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_notification)
            .setContentTitle(reminder.title)
            .setContentText(body)
            .setStyle(NotificationCompat.BigTextStyle().bigText(body))
            .setPriority(NotificationCompat.PRIORITY_MAX)
            .setCategory(NotificationCompat.CATEGORY_ALARM)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .setOngoing(true)
            .setAutoCancel(false)
            .setContentIntent(fullScreenPendingIntent)
            .setDeleteIntent(stopPendingIntent)
            .setFullScreenIntent(fullScreenPendingIntent, true)
            .addAction(
                R.drawable.ic_notification,
                "توقف آلارم",
                stopPendingIntent
            )
            .build()

        try {
            NotificationManagerCompat.from(context).notify(reminder.id.toInt(), notification)
        } catch (_: SecurityException) {
            // Notification permission was revoked; the alarm sound still runs.
        }
    }

    fun cancelReminderNotification(context: Context, reminderId: Long) {
        try {
            NotificationManagerCompat.from(context).cancel(reminderId.toInt())
        } catch (_: SecurityException) {
            // Nothing to cancel if permission was revoked.
        }
    }

    private fun reminderBody(reminder: Reminder): String {
        return if (reminder.description.isNotBlank()) {
            reminder.description
        } else {
            DEFAULT_BODY
        }
    }

    private fun stopRequestCode(reminderId: Long): Int {
        return reminderId.toInt() xor 0x5A5A5A5A
    }
}
