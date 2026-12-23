package com.example.shamsicalendar.ui.reminder.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.shamsicalendar.domain.model.ShamsiDate
import com.example.shamsicalendar.domain.reminder.RepeatDraft
import com.example.shamsicalendar.domain.util.DateUtils
import com.example.shamsicalendar.ui.theme.HolidayRed
import com.example.shamsicalendar.ui.theme.ReminderTextPrimary

@Composable
fun WeekRepeatContent(
    draft: RepeatDraft,
    onWeekDayToggled: (Int) -> Unit,
    onEndDateChanged: (ShamsiDate) -> Unit,
    modifier: Modifier = Modifier
) {
    Column(modifier = modifier.fillMaxWidth()) {
        Text(
            text = "تکرار هر:",
            fontSize = 14.sp,
            fontWeight = FontWeight.SemiBold,
            color = ReminderTextPrimary
        )
        Spacer(modifier = Modifier.height(10.dp))

        // Two neat rows of weekday chips (RTL: Saturday starts on the right).
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            (0..3).forEach { day ->
                SelectChip(
                    text = DateUtils.persianWeekDayNames[day],
                    selected = day in draft.selectedWeekDays,
                    onClick = { onWeekDayToggled(day) },
                    modifier = Modifier.weight(1f),
                    height = 44.dp,
                    fontSize = 11.sp
                )
            }
        }
        Spacer(modifier = Modifier.height(8.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            (4..6).forEach { day ->
                SelectChip(
                    text = DateUtils.persianWeekDayNames[day],
                    selected = day in draft.selectedWeekDays,
                    onClick = { onWeekDayToggled(day) },
                    modifier = Modifier.weight(1f),
                    height = 44.dp,
                    fontSize = 11.sp
                )
            }
            Spacer(modifier = Modifier.weight(1f))
        }

        if (draft.weekDaysError != null) {
            Text(
                text = draft.weekDaysError,
                color = HolidayRed,
                fontSize = 12.sp,
                modifier = Modifier.padding(top = 6.dp)
            )
        }

        Spacer(modifier = Modifier.height(18.dp))
        draft.endDate?.let { endDate ->
            EndDatePickerRow(
                endDate = endDate,
                error = draft.endDateError,
                onEndDateChanged = onEndDateChanged
            )
        }
    }
}
