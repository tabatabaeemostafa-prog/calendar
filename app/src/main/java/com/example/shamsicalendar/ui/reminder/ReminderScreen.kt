package com.example.shamsicalendar.ui.reminder

import android.Manifest
import android.app.AlarmManager
import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.CenterAlignedTopAppBar
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.shamsicalendar.data.reminder.ReminderNotificationHelper
import com.example.shamsicalendar.domain.reminder.TimePickerTarget
import com.example.shamsicalendar.ui.reminder.components.DatePickerBottomSheet
import com.example.shamsicalendar.ui.reminder.components.GradientButton
import com.example.shamsicalendar.ui.reminder.components.ReminderDetailsCard
import com.example.shamsicalendar.ui.reminder.components.ReminderNotificationCard
import com.example.shamsicalendar.ui.reminder.components.ReminderScheduleCard
import com.example.shamsicalendar.ui.reminder.components.RepeatBottomSheet
import com.example.shamsicalendar.ui.reminder.components.RepeatCard
import com.example.shamsicalendar.ui.reminder.components.TimePickerBottomSheet
import com.example.shamsicalendar.ui.theme.HolidayRed
import com.example.shamsicalendar.ui.theme.ReminderBackground
import com.example.shamsicalendar.ui.theme.ReminderPurple
import com.example.shamsicalendar.ui.theme.ReminderTextPrimary

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ReminderScreen(
    viewModel: ReminderViewModel,
    onBack: () -> Unit,
    onSaved: () -> Unit
) {
    val state by viewModel.formState.collectAsStateWithLifecycle()
    val context = LocalContext.current

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        viewModel.onNotificationPermissionResult(granted)
    }

    LaunchedEffect(Unit) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            !ReminderNotificationHelper.canPostNotifications(context)
        ) {
            permissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        }
    }

    LaunchedEffect(state.saveSuccess) {
        if (state.saveSuccess) {
            Toast.makeText(context, "یادآوری با موفقیت ثبت شد.", Toast.LENGTH_LONG).show()
            viewModel.consumeSaveSuccess()
            onSaved()
        }
    }

    var canScheduleExact by remember { mutableStateOf(canScheduleExactAlarms(context)) }

    // Re-check when returning from system settings; if exact-alarm access was
    // granted, rebuild existing alarms so they are upgraded to exact alarms.
    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) {
        val allowed = canScheduleExactAlarms(context)
        if (allowed != canScheduleExact) {
            canScheduleExact = allowed
            if (allowed) {
                viewModel.rescheduleAllReminders()
            }
        }
    }

    Scaffold(
        containerColor = ReminderBackground,
        topBar = {
            CenterAlignedTopAppBar(
                title = {
                    Text(
                        text = "ثبت یادآوری",
                        style = androidx.compose.material3.MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                        color = ReminderTextPrimary
                    )
                },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "بازگشت",
                            tint = ReminderTextPrimary
                        )
                    }
                },
                colors = TopAppBarDefaults.centerAlignedTopAppBarColors(
                    containerColor = ReminderBackground
                )
            )
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            ReminderDetailsCard(
                title = state.title,
                description = state.description,
                titleError = state.titleError,
                onTitleChanged = viewModel::onTitleChanged,
                onDescriptionChanged = viewModel::onDescriptionChanged
            )

            ReminderScheduleCard(
                date = state.date,
                timeText = state.timeText,
                hasTime = state.time != null,
                timeError = state.timeError,
                onOpenTimePicker = viewModel::onOpenTimePicker,
                onOpenDatePicker = viewModel::onOpenDatePicker
            )

            ReminderNotificationCard(
                notificationMethod = state.notificationMethod,
                remindBefore = state.remindBefore,
                onNotificationMethodSelected = viewModel::onNotificationMethodSelected,
                onRemindBeforeSelected = viewModel::onRemindBeforeSelected,
                notificationMethodError = state.notificationMethodError
            )

            RepeatCard(
                summary = state.repeatSummary,
                isRepeating = state.hasRepeat,
                error = state.repeatError,
                onOpenRepeatSheet = viewModel::onOpenRepeatSheet
            )

            if (state.permissionError != null) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .background(Color(0xFFFFF2F2))
                        .padding(12.dp)
                ) {
                    Column {
                        Text(
                            text = state.permissionError ?: "",
                            color = HolidayRed,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                        TextButton(
                            onClick = { openNotificationSettings(context) }
                        ) {
                            Text(
                                text = "فعال کردن مجوز اعلان",
                                color = ReminderPurple,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            }

            if (!canScheduleExact) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .background(Color(0xFFF3EEFF))
                        .padding(12.dp)
                ) {
                    Column {
                        Text(
                            text = "برای اعلان دقیق در زمان مقرر، مجوز زمان‌بندی دقیق را فعال کنید.",
                            color = ReminderTextPrimary,
                            fontSize = 12.sp
                        )
                        TextButton(
                            onClick = {
                                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                                    val intent = Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM).apply {
                                        data = Uri.parse("package:${context.packageName}")
                                        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                                    }
                                    try {
                                        context.startActivity(intent)
                                    } catch (_: ActivityNotFoundException) {
                                        openNotificationSettings(context)
                                    }
                                }
                            }
                        ) {
                            Text(
                                text = "فعال کردن مجوز زمان‌بندی دقیق",
                                color = ReminderPurple,
                                fontWeight = FontWeight.Bold,
                                fontSize = 12.sp
                            )
                        }
                    }
                }
            }

            GradientButton(
                text = if (state.isSaving) "در حال ثبت..." else "ثبت یادآوری",
                onClick = viewModel::submitReminder,
                enabled = !state.isSaving,
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(modifier = Modifier.height(12.dp))
        }
    }

    val draft = state.repeatDraft
    if (state.showRepeatSheet && draft != null && !state.showTimePicker) {
        RepeatBottomSheet(
            draft = draft,
            onTabSelected = viewModel::onRepeatTabSelected,
            onDateOptionSelected = viewModel::onDateRepeatOptionSelected,
            onWeekDayToggled = viewModel::onWeekDayToggled,
            onTimeUnitSelected = viewModel::onTimeUnitSelected,
            onHourIntervalSelected = viewModel::onHourIntervalSelected,
            onMinuteIntervalSelected = viewModel::onMinuteIntervalSelected,
            onEndDateChanged = viewModel::onRepeatEndDateChanged,
            onOpenEndTimePicker = viewModel::onOpenEndTimePicker,
            onClearEndTime = viewModel::onClearEndTime,
            onConfirm = viewModel::onRepeatConfirm,
            onCancel = viewModel::onRepeatCancel
        )
    }

    if (state.showDatePicker) {
        DatePickerBottomSheet(
            displayedYear = state.datePickerYear,
            displayedMonth = state.datePickerMonth,
            selectedDate = state.date,
            today = state.today,
            onPreviousMonth = viewModel::onDatePickerPreviousMonth,
            onNextMonth = viewModel::onDatePickerNextMonth,
            onSelectDate = viewModel::onDatePickerSelect,
            onDismiss = viewModel::onDatePickerDismiss
        )
    }

    if (state.showTimePicker) {
        TimePickerBottomSheet(
            hour = state.pickerHour,
            minute = state.pickerMinute,
            error = state.timePickerError,
            onHourSelected = viewModel::onPickerHourSelected,
            onMinuteSelected = viewModel::onPickerMinuteSelected,
            onConfirm = viewModel::onTimePickerConfirm,
            onCancel = viewModel::onTimePickerCancel
        )
    }
}

private fun openNotificationSettings(context: Context) {
    val intent = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
        Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).apply {
            putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
    } else {
        Intent(
            Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
            Uri.parse("package:${context.packageName}")
        ).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
    }
    try {
        context.startActivity(intent)
    } catch (_: ActivityNotFoundException) {
        val fallback = Intent(
            Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
            Uri.parse("package:${context.packageName}")
        ).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        try {
            context.startActivity(fallback)
        } catch (_: ActivityNotFoundException) {
            // Device has no settings activity to handle this intent; ignore gracefully.
        }
    }
}

private fun canScheduleExactAlarms(context: Context): Boolean {
    if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S) return true
    val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return true
    return alarmManager.canScheduleExactAlarms()
}
