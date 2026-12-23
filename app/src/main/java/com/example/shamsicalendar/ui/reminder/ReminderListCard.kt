package com.example.shamsicalendar.ui.reminder

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.shamsicalendar.data.reminder.Reminder
import com.example.shamsicalendar.domain.reminder.RepeatSummaryFormatter
import com.example.shamsicalendar.domain.util.DateUtils
import com.example.shamsicalendar.ui.theme.HolidayRed
import com.example.shamsicalendar.ui.theme.ReminderFieldBorder
import com.example.shamsicalendar.ui.theme.ReminderPurple
import com.example.shamsicalendar.ui.theme.ReminderPurpleSoft
import com.example.shamsicalendar.ui.theme.ReminderTextPrimary
import com.example.shamsicalendar.ui.theme.ReminderTextSecondary

@Composable
fun ReminderListCard(
    reminders: List<Reminder>,
    onEditReminder: (Reminder) -> Unit,
    onToggleReminder: (Reminder, Boolean) -> Unit,
    onDeleteReminder: (Reminder) -> Unit,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = Color.White),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth()
            ) {
                Box(
                    modifier = Modifier
                        .size(34.dp)
                        .clip(CircleShape)
                        .background(ReminderPurpleSoft),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Filled.NotificationsActive,
                        contentDescription = null,
                        tint = ReminderPurple,
                        modifier = Modifier.size(18.dp)
                    )
                }
                Spacer(modifier = Modifier.width(10.dp))
                Text(
                    text = "یادآوری‌های ثبت‌شده",
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold,
                    color = ReminderPurple
                )
            }

            Spacer(modifier = Modifier.height(12.dp))

            if (reminders.isEmpty()) {
                Text(
                    text = "هنوز یادآوری‌ای ثبت نشده است.",
                    fontSize = 13.sp,
                    color = ReminderTextSecondary
                )
            } else {
                reminders.forEachIndexed { index, reminder ->
                    if (index > 0) {
                        HorizontalDivider(
                            modifier = Modifier.padding(vertical = 10.dp),
                            color = ReminderFieldBorder
                        )
                    }
                    ReminderListRow(
                        reminder = reminder,
                        onEdit = { onEditReminder(reminder) },
                        onToggle = { enabled -> onToggleReminder(reminder, enabled) },
                        onDelete = { onDeleteReminder(reminder) }
                    )
                }
            }
        }
    }
}

@Composable
private fun ReminderListRow(
    reminder: Reminder,
    onEdit: () -> Unit,
    onToggle: (Boolean) -> Unit,
    onDelete: () -> Unit
) {
    val dateTimeText = "${DateUtils.fullShamsiDateText(reminder.date)} - ${reminder.time.formatFa()}"
    val summary = RepeatSummaryFormatter.format(
        repeatUnit = reminder.repeatUnit,
        repeatInterval = reminder.repeatInterval,
        selectedWeekDays = reminder.selectedWeekDays,
        endDate = reminder.endDate,
        endTime = reminder.endTime
    )

    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.Top
    ) {
        Column(
            modifier = Modifier
                .weight(1f)
                .clip(RoundedCornerShape(12.dp))
                .clickable(onClick = onEdit)
                .padding(vertical = 2.dp)
        ) {
            Text(
                text = reminder.title,
                fontSize = 14.sp,
                fontWeight = FontWeight.Bold,
                color = ReminderTextPrimary
            )
            Spacer(modifier = Modifier.height(3.dp))
            Text(
                text = dateTimeText,
                fontSize = 11.sp,
                color = ReminderTextSecondary
            )
            Spacer(modifier = Modifier.height(3.dp))
            Text(
                text = summary,
                fontSize = 11.sp,
                fontWeight = FontWeight.SemiBold,
                color = ReminderPurple
            )
            Spacer(modifier = Modifier.height(6.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Switch(
                    checked = reminder.isEnabled,
                    onCheckedChange = onToggle,
                    colors = SwitchDefaults.colors(
                        checkedThumbColor = Color.White,
                        checkedTrackColor = ReminderPurple,
                        uncheckedThumbColor = Color.White,
                        uncheckedTrackColor = Color(0xFFCFC7DD),
                        uncheckedBorderColor = Color.Transparent
                    )
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = if (reminder.isEnabled) "فعال" else "غیرفعال",
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Medium,
                    color = if (reminder.isEnabled) ReminderPurple else ReminderTextSecondary
                )
            }
        }
        IconButton(onClick = onDelete) {
            Icon(
                imageVector = Icons.Filled.DeleteOutline,
                contentDescription = "حذف یادآوری",
                tint = HolidayRed
            )
        }
    }
}
