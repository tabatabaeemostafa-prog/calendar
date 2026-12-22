package com.example.shamsicalendar.ui.calendar.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.shamsicalendar.domain.model.CalendarDay
import com.example.shamsicalendar.domain.model.DayStatus
import com.example.shamsicalendar.domain.model.ShamsiDate
import com.example.shamsicalendar.domain.util.DateUtils
import com.example.shamsicalendar.ui.theme.FridayContainer
import com.example.shamsicalendar.ui.theme.FridayContainerDark
import com.example.shamsicalendar.ui.theme.HolidayRed
import com.example.shamsicalendar.ui.theme.HolidayRedContainer
import com.example.shamsicalendar.ui.theme.HolidayRedContainerDark
import com.example.shamsicalendar.ui.theme.OutOfMonthDark
import com.example.shamsicalendar.ui.theme.OutOfMonthLight
import com.example.shamsicalendar.ui.theme.TodayBorder
import com.example.shamsicalendar.ui.theme.TodayBorderDark
import androidx.compose.foundation.isSystemInDarkTheme

@Composable
fun CalendarGrid(
    days: List<CalendarDay>,
    selectedDate: ShamsiDate,
    onDaySelected: (ShamsiDate) -> Unit
) {
    Column(modifier = Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(4.dp)) {
        days.chunked(7).forEach { week ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                week.forEach { day ->
                    DayCell(
                        day = day,
                        isSelected = day.isCurrentMonth && day.shamsiDate == selectedDate,
                        onClick = { if (day.isCurrentMonth) onDaySelected(day.shamsiDate) },
                        modifier = Modifier.weight(1f)
                    )
                }
                // pad if somehow less than 7 (shouldn't happen)
                if (week.size < 7) {
                    repeat(7 - week.size) {
                        Box(modifier = Modifier.weight(1f).aspectRatio(1f))
                    }
                }
            }
        }
    }
}

@Composable
private fun DayCell(
    day: CalendarDay,
    isSelected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val dark = isSystemInDarkTheme()
    val shape = RoundedCornerShape(10.dp)

    val isHoliday = day.dayStatus == DayStatus.OFFICIAL_HOLIDAY || day.dayStatus == DayStatus.OFFICIAL_AND_WEEKLY_HOLIDAY
    val isFriday = day.isFriday

    val baseContainer = when {
        !day.isCurrentMonth -> MaterialTheme.colorScheme.surface
        isSelected -> MaterialTheme.colorScheme.primaryContainer
        isHoliday -> if (dark) HolidayRedContainerDark else HolidayRedContainer
        isFriday -> if (dark) FridayContainerDark else FridayContainer
        else -> MaterialTheme.colorScheme.surface
    }

    val contentColor = when {
        !day.isCurrentMonth -> if (dark) OutOfMonthDark else OutOfMonthLight
        isSelected -> MaterialTheme.colorScheme.onPrimaryContainer
        isHoliday -> HolidayRed
        isFriday -> HolidayRed
        else -> MaterialTheme.colorScheme.onSurface
    }

    val border = when {
        day.isToday && isSelected -> BorderStroke(2.dp, if (dark) TodayBorderDark else TodayBorder)
        day.isToday -> BorderStroke(2.dp, if (dark) TodayBorderDark else TodayBorder)
        isSelected -> BorderStroke(1.5.dp, MaterialTheme.colorScheme.primary)
        else -> null
    }

    val dayDesc = buildString {
        append(DateUtils.fullShamsiDateText(day.shamsiDate))
        if (day.isToday) append("، امروز")
        if (isSelected) append("، انتخاب‌شده")
        if (!day.isCurrentMonth) append("، خارج از ماه جاری")
    }

    Box(
        modifier = modifier
            .aspectRatio(0.95f)
            .clip(shape)
            .then(if (border != null) Modifier.border(border, shape) else Modifier)
            .background(baseContainer)
            .then(if (day.isCurrentMonth) Modifier.clickable(onClick = onClick) else Modifier)
            .semantics { contentDescription = dayDesc }
            .padding(start = 2.dp, end = 2.dp, top = 2.dp, bottom = 0.dp),
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Text(
                text = DateUtils.toPersianDigits(day.shamsiDate.dayOfMonth),
                style = MaterialTheme.typography.titleMedium.copy(
                    fontSize = 16.sp,
                    lineHeight = 20.sp
                ),
                fontWeight = FontWeight.Bold,
                color = contentColor,
                textAlign = TextAlign.Center
            )
            Text(
                text = DateUtils.toEnglishDigits(day.gregorianDate.dayOfMonth),
                style = MaterialTheme.typography.labelSmall.copy(
                    fontSize = 10.sp,
                    lineHeight = 11.sp
                ),
                color = if (!day.isCurrentMonth) contentColor else contentColor.copy(alpha = 0.75f),
                textAlign = TextAlign.Center
            )
        }
    }
}
