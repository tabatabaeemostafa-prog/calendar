package com.example.shamsicalendar

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.shamsicalendar.data.local.AssetHolidayLocalDataSource
import com.example.shamsicalendar.data.reminder.ReminderNotificationHelper
import com.example.shamsicalendar.data.reminder.ReminderRescheduler
import com.example.shamsicalendar.data.repository.HolidayRepository
import com.example.shamsicalendar.ui.calendar.CalendarScreen
import com.example.shamsicalendar.ui.calendar.CalendarViewModel
import com.example.shamsicalendar.ui.calendar.DayDetailsViewModel
import com.example.shamsicalendar.ui.prayer.PrayerTimesViewModel
import com.example.shamsicalendar.ui.reminder.ReminderScreen
import com.example.shamsicalendar.ui.reminder.ReminderViewModel
import com.example.shamsicalendar.ui.theme.ShamsiCalendarTheme

class MainActivity : ComponentActivity() {

    private val viewModel: CalendarViewModel by viewModels {
        val dataSource = AssetHolidayLocalDataSource(applicationContext)
        val repository = HolidayRepository(dataSource)
        CalendarViewModel.Factory(repository)
    }

    private val reminderViewModel: ReminderViewModel by viewModels {
        ReminderViewModel.Factory(applicationContext)
    }

    private val prayerTimesViewModel: PrayerTimesViewModel by viewModels {
        PrayerTimesViewModel.Factory(applicationContext)
    }

    private val dayDetailsViewModel: DayDetailsViewModel by viewModels {
        DayDetailsViewModel.Factory(applicationContext)
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        ReminderNotificationHelper.createChannel(applicationContext)
        // Rebuild alarms from Room on every app launch, using an application
        // scope rather than Compose/ViewModel lifecycle.
        ReminderRescheduler.rescheduleAllAsync(applicationContext)

        setContent {
            ShamsiCalendarTheme {
                var screen by rememberSaveable { mutableStateOf(SCREEN_CALENDAR) }
                val reminders by reminderViewModel.reminders.collectAsStateWithLifecycle()

                when (screen) {
                    SCREEN_REMINDER_FORM -> ReminderScreen(
                        viewModel = reminderViewModel,
                        onBack = { screen = SCREEN_CALENDAR },
                        onSaved = { screen = SCREEN_CALENDAR }
                    )
                    else -> CalendarScreen(
                        viewModel = viewModel,
                        prayerTimesViewModel = prayerTimesViewModel,
                        dayDetailsViewModel = dayDetailsViewModel,
                        reminders = reminders,
                        onAddReminder = {
                            reminderViewModel.startNewReminder()
                            screen = SCREEN_REMINDER_FORM
                        },
                        onEditReminder = { reminder ->
                            reminderViewModel.startEditReminder(reminder)
                            screen = SCREEN_REMINDER_FORM
                        },
                        onToggleReminder = reminderViewModel::onToggleReminder,
                        onDeleteReminder = reminderViewModel::onDeleteReminder
                    )
                }
            }
        }
    }

    override fun onResume() {
        super.onResume()
        // Refresh "today" when returning to app (in case date changed while app was paused).
        viewModel.refreshToday()
    }

    companion object {
        private const val SCREEN_CALENDAR = "calendar"
        private const val SCREEN_REMINDER_FORM = "reminder_form"
    }
}
