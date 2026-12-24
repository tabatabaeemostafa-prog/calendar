package com.example.shamsicalendar.ui.reminder

import android.content.Context
import android.content.Intent
import android.os.Build
import android.os.Bundle
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Alarm
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.shamsicalendar.data.reminder.ReminderAlarmPlayer
import com.example.shamsicalendar.data.reminder.ReminderNotificationHelper
import com.example.shamsicalendar.ui.theme.ReminderBackground
import com.example.shamsicalendar.ui.theme.ReminderPurple
import com.example.shamsicalendar.ui.theme.ReminderPurpleSoft
import com.example.shamsicalendar.ui.theme.ReminderTextPrimary
import com.example.shamsicalendar.ui.theme.ReminderTextSecondary

/**
 * Full-screen alarm screen shown by the alarm notification's full-screen intent
 * (or heads-up notification when full-screen intents are restricted by the OS).
 * Plays the device default alarm sound and stops it when the user dismisses it.
 */
class AlarmActivity : ComponentActivity() {

    private var reminderId: Long = -1L
    private var alarmTitle by mutableStateOf("یادآوری")
    private var alarmDescription by mutableStateOf("")
    private var alarmTimeText by mutableStateOf("")

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        if (intent?.action == ACTION_STOP_ALARM) {
            reminderId = intent?.getLongExtra(EXTRA_REMINDER_ID, -1L) ?: -1L
            stopAlarmAndFinish()
            return
        }

        configureLockScreenWindow()
        bindAlarmIntent(intent)
        ReminderAlarmPlayer.ensurePlaying(applicationContext)

        setContent {
            com.example.shamsicalendar.ui.theme.ShamsiCalendarTheme {
                BackHandler { stopAlarmAndFinish() }
                AlarmScreenContent(
                    title = alarmTitle,
                    description = alarmDescription,
                    timeText = alarmTimeText,
                    onStop = { stopAlarmAndFinish() }
                )
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        if (intent.action == ACTION_STOP_ALARM) {
            reminderId = intent.getLongExtra(EXTRA_REMINDER_ID, reminderId)
            stopAlarmAndFinish()
            return
        }
        bindAlarmIntent(intent)
        ReminderAlarmPlayer.play(applicationContext)
    }

    override fun onDestroy() {
        ReminderAlarmPlayer.stop()
        if (isFinishing && reminderId > 0L) {
            ReminderNotificationHelper.cancelReminderNotification(applicationContext, reminderId)
        }
        super.onDestroy()
    }

    private fun bindAlarmIntent(intent: Intent?) {
        if (intent == null) return
        reminderId = intent.getLongExtra(EXTRA_REMINDER_ID, -1L)
        alarmTitle = intent.getStringExtra(EXTRA_TITLE)?.takeIf { it.isNotBlank() } ?: "یادآوری"
        alarmDescription = intent.getStringExtra(EXTRA_DESCRIPTION).orEmpty()
        alarmTimeText = intent.getStringExtra(EXTRA_TIME_TEXT).orEmpty()
    }

    private fun configureLockScreenWindow() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O_MR1) {
            setShowWhenLocked(true)
            setTurnScreenOn(true)
        } else {
            @Suppress("DEPRECATION")
            window.addFlags(
                WindowManager.LayoutParams.FLAG_SHOW_WHEN_LOCKED or
                    WindowManager.LayoutParams.FLAG_TURN_SCREEN_ON
            )
        }
        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
    }

    private fun stopAlarmAndFinish() {
        ReminderAlarmPlayer.stop()
        if (reminderId > 0L) {
            ReminderNotificationHelper.cancelReminderNotification(applicationContext, reminderId)
        }
        finish()
    }

    companion object {
        const val ACTION_SHOW_ALARM = "com.example.shamsicalendar.action.SHOW_ALARM"
        const val ACTION_STOP_ALARM = "com.example.shamsicalendar.action.STOP_ALARM"

        const val EXTRA_REMINDER_ID = "extra_alarm_reminder_id"
        const val EXTRA_TITLE = "extra_alarm_title"
        const val EXTRA_DESCRIPTION = "extra_alarm_description"
        const val EXTRA_TIME_TEXT = "extra_alarm_time_text"

        private const val FLAGS = Intent.FLAG_ACTIVITY_NEW_TASK or
            Intent.FLAG_ACTIVITY_CLEAR_TOP or
            Intent.FLAG_ACTIVITY_SINGLE_TOP

        fun createAlarmIntent(
            context: Context,
            reminderId: Long,
            title: String,
            description: String,
            timeText: String
        ): Intent {
            return Intent(context, AlarmActivity::class.java).apply {
                action = ACTION_SHOW_ALARM
                putExtra(EXTRA_REMINDER_ID, reminderId)
                putExtra(EXTRA_TITLE, title)
                putExtra(EXTRA_DESCRIPTION, description)
                putExtra(EXTRA_TIME_TEXT, timeText)
                flags = FLAGS
            }
        }

        fun createStopIntent(context: Context, reminderId: Long): Intent {
            return Intent(context, AlarmActivity::class.java).apply {
                action = ACTION_STOP_ALARM
                putExtra(EXTRA_REMINDER_ID, reminderId)
                flags = FLAGS
            }
        }
    }
}

@Composable
private fun AlarmScreenContent(
    title: String,
    description: String,
    timeText: String,
    onStop: () -> Unit
) {
    Surface(
        modifier = Modifier.fillMaxSize(),
        color = ReminderBackground
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 24.dp, vertical = 24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Box(
                modifier = Modifier
                    .size(88.dp)
                    .clip(CircleShape)
                    .background(ReminderPurpleSoft),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Filled.Alarm,
                    contentDescription = null,
                    tint = ReminderPurple,
                    modifier = Modifier.size(46.dp)
                )
            }

            Spacer(modifier = Modifier.height(20.dp))
            Text(
                text = "آلارم یادآوری",
                color = ReminderPurple,
                fontSize = 18.sp,
                fontWeight = FontWeight.Bold
            )

            if (timeText.isNotBlank()) {
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = timeText,
                    color = ReminderPurple,
                    fontSize = 54.sp,
                    fontWeight = FontWeight.Bold
                )
            }

            Spacer(modifier = Modifier.height(18.dp))
            Text(
                text = title,
                color = ReminderTextPrimary,
                fontSize = 24.sp,
                fontWeight = FontWeight.Bold,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth()
            )

            if (description.isNotBlank()) {
                Spacer(modifier = Modifier.height(10.dp))
                Text(
                    text = description,
                    color = ReminderTextSecondary,
                    fontSize = 16.sp,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth()
                )
            }

            Spacer(modifier = Modifier.height(40.dp))
            Button(
                onClick = onStop,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(56.dp),
                shape = RoundedCornerShape(18.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = ReminderPurple,
                    contentColor = Color.White
                )
            ) {
                Text(
                    text = "توقف آلارم",
                    fontSize = 17.sp,
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }
}
