package com.example.shamsicalendar.ui.reminder.components

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.shamsicalendar.domain.model.ShamsiDate
import com.example.shamsicalendar.domain.reminder.DateRepeatOption
import com.example.shamsicalendar.domain.reminder.RepeatDraft
import com.example.shamsicalendar.ui.theme.ReminderTextPrimary

@Composable
fun DateRepeatContent(
    draft: RepeatDraft,
    onDateOptionSelected: (DateRepeatOption) -> Unit,
    onEndDateChanged: (ShamsiDate) -> Unit,
    modifier: Modifier = Modifier
) {
    Column(modifier = modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "تکرار هر:",
                fontSize = 14.sp,
                fontWeight = FontWeight.SemiBold,
                color = ReminderTextPrimary
            )
            Spacer(modifier = Modifier.width(10.dp))
            DropdownField(
                selected = draft.dateOption,
                options = DateRepeatOption.entries,
                optionLabel = { it.label },
                onSelected = onDateOptionSelected,
                modifier = Modifier.weight(1f),
                fieldHeight = 48.dp,
                fontSize = 14.sp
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
