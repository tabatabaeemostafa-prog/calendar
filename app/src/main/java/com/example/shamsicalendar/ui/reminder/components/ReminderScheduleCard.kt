package com.example.shamsicalendar.ui.reminder.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.EditCalendar
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.shamsicalendar.domain.model.ShamsiDate
import com.example.shamsicalendar.domain.util.DateUtils
import com.example.shamsicalendar.ui.theme.HolidayRed
import com.example.shamsicalendar.ui.theme.ReminderSurface
import com.example.shamsicalendar.ui.theme.ReminderTextPrimary

@Composable
fun ReminderScheduleCard(
    date: ShamsiDate,
    timeText: String,
    hasTime: Boolean,
    timeError: String?,
    onOpenTimePicker: () -> Unit,
    onOpenDatePicker: () -> Unit,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = ReminderSurface),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Column(modifier = Modifier.padding(18.dp)) {
            ReminderCardHeader(
                icon = Icons.Filled.EditCalendar,
                title = "زمان‌بندی"
            )

            Spacer(modifier = Modifier.height(16.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // In RTL, the first child is placed on the right: hour field on the right.
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "ساعت",
                        fontSize = 13.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = ReminderTextPrimary
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    ClickableField(
                        text = timeText,
                        hasValue = hasTime,
                        onClick = onOpenTimePicker,
                        leadingIcon = Icons.Filled.Schedule,
                        hasError = timeError != null
                    )
                    if (timeError != null) {
                        Text(
                            text = timeError,
                            color = HolidayRed,
                            fontSize = 11.sp,
                            modifier = Modifier.padding(top = 4.dp)
                        )
                    }
                }

                // Date field on the left.
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "تاریخ",
                        fontSize = 13.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = ReminderTextPrimary
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    ClickableField(
                        text = DateUtils.fullShamsiDateText(date),
                        hasValue = true,
                        onClick = onOpenDatePicker,
                        leadingIcon = Icons.Filled.CalendarMonth,
                        fontSize = 11.sp
                    )
                }
            }
        }
    }
}
