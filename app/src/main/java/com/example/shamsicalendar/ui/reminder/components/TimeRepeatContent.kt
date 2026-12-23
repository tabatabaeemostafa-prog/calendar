package com.example.shamsicalendar.ui.reminder.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.shamsicalendar.data.reminder.RepeatUnit
import com.example.shamsicalendar.domain.model.ShamsiDate
import com.example.shamsicalendar.domain.reminder.RepeatDraft
import com.example.shamsicalendar.domain.util.DateUtils
import com.example.shamsicalendar.ui.theme.HolidayRed
import com.example.shamsicalendar.ui.theme.ReminderPurple
import com.example.shamsicalendar.ui.theme.ReminderTextPrimary

@Composable
fun TimeRepeatContent(
    draft: RepeatDraft,
    onTimeUnitSelected: (RepeatUnit) -> Unit,
    onHourIntervalSelected: (Int) -> Unit,
    onMinuteIntervalSelected: (Int) -> Unit,
    onEndDateChanged: (ShamsiDate) -> Unit,
    onOpenEndTimePicker: () -> Unit,
    onClearEndTime: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(modifier = modifier.fillMaxWidth()) {
        Text(
            text = "هر:",
            fontSize = 14.sp,
            fontWeight = FontWeight.SemiBold,
            color = ReminderTextPrimary
        )
        Spacer(modifier = Modifier.height(8.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            PrimaryActionButton(
                text = "ساعت",
                selected = draft.timeUnit == RepeatUnit.HOUR,
                onClick = { onTimeUnitSelected(RepeatUnit.HOUR) },
                modifier = Modifier.weight(1f)
            )
            PrimaryActionButton(
                text = "دقیقه",
                selected = draft.timeUnit == RepeatUnit.MINUTE,
                onClick = { onTimeUnitSelected(RepeatUnit.MINUTE) },
                modifier = Modifier.weight(1f)
            )
        }

        Spacer(modifier = Modifier.height(12.dp))
        val isHour = draft.timeUnit == RepeatUnit.HOUR
        val options = if (isHour) RepeatDraft.hourOptions else RepeatDraft.minuteOptions
        val selectedInterval = if (isHour) draft.hourInterval else draft.minuteInterval
        val unitLabel = if (isHour) "ساعت" else "دقیقه"

        options.chunked(4).forEach { rowOptions ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                rowOptions.forEach { option ->
                    SelectChip(
                        text = "${DateUtils.toPersianDigits(option)} $unitLabel",
                        selected = option == selectedInterval,
                        onClick = {
                            if (isHour) onHourIntervalSelected(option) else onMinuteIntervalSelected(option)
                        },
                        modifier = Modifier.weight(1f),
                        height = 44.dp,
                        fontSize = 11.sp
                    )
                }
                repeat(4 - rowOptions.size) {
                    Spacer(modifier = Modifier.weight(1f))
                }
            }
            Spacer(modifier = Modifier.height(8.dp))
        }

        Spacer(modifier = Modifier.height(8.dp))
        draft.endDate?.let { endDate ->
            EndDatePickerRow(
                endDate = endDate,
                error = draft.endDateError,
                onEndDateChanged = onEndDateChanged
            )
        }

        Spacer(modifier = Modifier.height(16.dp))
        Text(
            text = "تا ساعت (اختیاری):",
            fontSize = 14.sp,
            fontWeight = FontWeight.SemiBold,
            color = ReminderTextPrimary
        )
        Spacer(modifier = Modifier.height(6.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            ClickableField(
                text = draft.endTime?.formatFa() ?: "انتخاب ساعت",
                hasValue = draft.endTime != null,
                onClick = onOpenEndTimePicker,
                leadingIcon = Icons.Filled.Schedule,
                hasError = draft.endTimeError != null,
                modifier = Modifier.weight(1f)
            )
            if (draft.endTime != null) {
                TextButton(onClick = onClearEndTime) {
                    Text(
                        text = "پاک کردن",
                        color = ReminderPurple,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }
        }
        if (draft.endTimeError != null) {
            Text(
                text = draft.endTimeError,
                color = HolidayRed,
                fontSize = 12.sp,
                modifier = Modifier.padding(top = 4.dp)
            )
        }
    }
}
