package com.example.shamsicalendar.ui.reminder.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.shamsicalendar.domain.model.CalendarDay
import com.example.shamsicalendar.domain.model.ShamsiDate
import com.example.shamsicalendar.domain.util.CalendarMonthCalculator
import com.example.shamsicalendar.domain.util.DateUtils
import com.example.shamsicalendar.ui.calendar.components.WeekDayHeader
import com.example.shamsicalendar.ui.theme.OutOfMonthLight
import com.example.shamsicalendar.ui.theme.ReminderPurple
import com.example.shamsicalendar.ui.theme.ReminderSurface
import com.example.shamsicalendar.ui.theme.ReminderTextPrimary

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DatePickerBottomSheet(
    displayedYear: Int,
    displayedMonth: Int,
    selectedDate: ShamsiDate,
    today: ShamsiDate,
    onPreviousMonth: () -> Unit,
    onNextMonth: () -> Unit,
    onSelectDate: (ShamsiDate) -> Unit,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val grid = remember(displayedYear, displayedMonth, today) {
        CalendarMonthCalculator.buildMonthGrid(
            year = displayedYear,
            month = displayedMonth,
            today = today,
            eventsProvider = { emptyList() }
        )
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        shape = RoundedCornerShape(topStart = 26.dp, topEnd = 26.dp),
        containerColor = ReminderSurface,
        tonalElevation = 0.dp,
        scrimColor = Color.Black.copy(alpha = 0.45f),
        dragHandle = { SheetHandle() }
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 18.dp)
                .padding(bottom = 24.dp)
        ) {
            Text(
                text = "انتخاب تاریخ",
                fontSize = 17.sp,
                fontWeight = FontWeight.Bold,
                color = ReminderPurple,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(modifier = Modifier.height(8.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                IconButton(onClick = onPreviousMonth) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = "ماه قبلی",
                        tint = ReminderPurple
                    )
                }
                Text(
                    text = DateUtils.monthYearTitle(displayedYear, displayedMonth),
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold,
                    color = ReminderTextPrimary
                )
                IconButton(onClick = onNextMonth) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                        contentDescription = "ماه بعدی",
                        tint = ReminderPurple
                    )
                }
            }

            Spacer(modifier = Modifier.height(4.dp))
            WeekDayHeader()
            Spacer(modifier = Modifier.height(4.dp))

            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                grid.days.chunked(7).forEach { week ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        week.forEach { day ->
                            DatePickerCell(
                                day = day,
                                isSelected = day.isCurrentMonth && day.shamsiDate == selectedDate,
                                onClick = { onSelectDate(day.shamsiDate) },
                                modifier = Modifier.weight(1f)
                            )
                        }
                        if (week.size < 7) {
                            repeat(7 - week.size) {
                                Spacer(
                                    modifier = Modifier
                                        .weight(1f)
                                        .aspectRatio(1f)
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun DatePickerCell(
    day: CalendarDay,
    isSelected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val shape = RoundedCornerShape(10.dp)
    val background = when {
        !day.isCurrentMonth -> Color.Transparent
        isSelected -> ReminderPurple
        else -> Color.White
    }
    val textColor = when {
        !day.isCurrentMonth -> OutOfMonthLight
        isSelected -> Color.White
        day.isFriday -> com.example.shamsicalendar.ui.theme.HolidayRed
        else -> ReminderTextPrimary
    }
    val borderColor = when {
        day.isToday && !isSelected -> ReminderPurple
        isSelected -> ReminderPurple
        else -> Color(0xFFEFEAF7)
    }

    Box(
        modifier = modifier
            .aspectRatio(1f)
            .clip(shape)
            .background(background)
            .border(if (day.isToday || isSelected) 1.5.dp else 1.dp, borderColor, shape)
            .then(if (day.isCurrentMonth) Modifier.clickable(onClick = onClick) else Modifier),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = DateUtils.toPersianDigits(day.shamsiDate.dayOfMonth),
            fontSize = 13.sp,
            fontWeight = if (isSelected || day.isToday) FontWeight.Bold else FontWeight.Medium,
            color = textColor,
            textAlign = TextAlign.Center
        )
    }
}
