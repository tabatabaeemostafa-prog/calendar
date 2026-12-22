package com.example.shamsicalendar.ui.calendar.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.shamsicalendar.R
import com.example.shamsicalendar.domain.model.CalendarDay
import com.example.shamsicalendar.domain.model.DayStatus
import com.example.shamsicalendar.domain.util.DateUtils

@Composable
fun DayDetailsCard(
    selectedDay: CalendarDay?,
    showNoDataMessage: Boolean
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(
                text = stringResource(R.string.selected_day_info),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary
            )
            Spacer(modifier = Modifier.height(12.dp))

            if (selectedDay == null) {
                Text(
                    text = stringResource(R.string.no_events),
                    style = MaterialTheme.typography.bodyMedium
                )
                return@Column
            }

            val shamsiText = DateUtils.fullShamsiDateText(selectedDay.shamsiDate)
            val gregorianText = DateUtils.fullGregorianDateText(selectedDay.gregorianDate)

            InfoRow(label = "تاریخ شمسی:", value = shamsiText)
            Spacer(modifier = Modifier.height(6.dp))
            InfoRow(label = "تاریخ میلادی:", value = gregorianText)
            Spacer(modifier = Modifier.height(6.dp))
            InfoRow(label = "وضعیت:", value = statusLabel(selectedDay.dayStatus))

            Spacer(modifier = Modifier.height(12.dp))
            HorizontalDivider()
            Spacer(modifier = Modifier.height(12.dp))

            Text(
                text = "مناسبت‌ها:",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.SemiBold
            )
            Spacer(modifier = Modifier.height(8.dp))

            val events = selectedDay.events
            when {
                events.isNotEmpty() -> {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        events.forEach { event ->
                            EventRow(title = event.title, isHoliday = event.isHoliday)
                        }
                    }
                }
                showNoDataMessage -> {
                    Text(
                        text = stringResource(R.string.no_events_for_year),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                else -> {
                    Text(
                        text = stringResource(R.string.no_events),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}

@Composable
private fun InfoRow(label: String, value: String) {
    Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.Top) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = FontWeight.SemiBold,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(modifier = Modifier.width(8.dp))
        Text(
            text = value,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurface
        )
    }
}

@Composable
private fun EventRow(title: String, isHoliday: Boolean) {
    Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.Top) {
        Text(
            text = "•",
            style = MaterialTheme.typography.bodyMedium,
            color = if (isHoliday) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurface
        )
        Spacer(modifier = Modifier.width(8.dp))
        Text(
            text = title,
            style = MaterialTheme.typography.bodyMedium,
            color = if (isHoliday) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurface
        )
    }
}

@Composable
private fun statusLabel(status: DayStatus): String {
    return when (status) {
        DayStatus.WORKDAY -> stringResource(R.string.status_workday)
        DayStatus.WEEKLY_HOLIDAY -> stringResource(R.string.status_weekly_holiday)
        DayStatus.OFFICIAL_HOLIDAY -> stringResource(R.string.status_official_holiday)
        DayStatus.OFFICIAL_AND_WEEKLY_HOLIDAY -> stringResource(R.string.status_official_and_weekly_holiday)
    }
}
