package com.example.shamsicalendar.ui.calendar.components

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
import androidx.compose.material.icons.filled.Event
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.shamsicalendar.R
import com.example.shamsicalendar.domain.model.CalendarDay
import com.example.shamsicalendar.domain.model.DayStatus
import com.example.shamsicalendar.domain.util.DateUtils

/**
 * Selected-day information and occasions card, presented as an independent
 * accordion. It defaults to expanded on first launch and its persisted
 * open/closed state is managed by [com.example.shamsicalendar.ui.calendar.DayDetailsViewModel],
 * separately from the prayer-times accordion.
 */
@Composable
fun DayDetailsCard(
    selectedDay: CalendarDay?,
    showNoDataMessage: Boolean,
    isExpanded: Boolean,
    onToggleExpanded: () -> Unit,
    modifier: Modifier = Modifier
) {
    val title = stringResource(R.string.selected_day_info)

    Card(
        modifier = modifier
            .fillMaxWidth()
            .testTag("day_details_card"),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
    ) {
        DayDetailsAccordion(
            title = title,
            isExpanded = isExpanded,
            onToggle = onToggleExpanded,
            modifier = Modifier.testTag("day_details_accordion"),
            header = { expanded ->
                DayDetailsHeader(
                    title = title,
                    selectedDay = selectedDay,
                    isExpanded = expanded
                )
            },
            content = {
                DayDetailsContent(
                    selectedDay = selectedDay,
                    showNoDataMessage = showNoDataMessage
                )
            }
        )
    }
}

@Composable
private fun DayDetailsHeader(
    title: String,
    selectedDay: CalendarDay?,
    isExpanded: Boolean
) {
    val summaryText = if (selectedDay == null) {
        stringResource(R.string.no_events)
    } else {
        DateUtils.fullShamsiDateText(selectedDay.shamsiDate)
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("day_details_header")
            .padding(16.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        // In RTL, the first child is placed on the right.
        DayDetailsIconCircle(
            icon = Icons.Filled.Event,
            tint = MaterialTheme.colorScheme.primary,
            size = 40
        )
        Spacer(modifier = Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = summaryText,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        Spacer(modifier = Modifier.width(8.dp))
        DayDetailsArrow(isExpanded = isExpanded)
    }
}

@Composable
private fun DayDetailsContent(
    selectedDay: CalendarDay?,
    showNoDataMessage: Boolean
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("day_details_content")
            .padding(start = 16.dp, end = 16.dp, bottom = 14.dp)
    ) {
        HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.35f))
        Spacer(modifier = Modifier.height(12.dp))

        if (selectedDay == null) {
            Text(
                text = stringResource(R.string.no_events),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(vertical = 4.dp)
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
        HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.25f))
        Spacer(modifier = Modifier.height(12.dp))

        Text(
            text = "مناسبت‌ها:",
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.SemiBold,
            color = MaterialTheme.colorScheme.onSurface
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
    val color = if (isHoliday) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurface
    Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.Top) {
        Text(
            text = "•",
            style = MaterialTheme.typography.bodyMedium,
            color = color
        )
        Spacer(modifier = Modifier.width(8.dp))
        Text(
            text = title,
            style = MaterialTheme.typography.bodyMedium,
            color = color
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
