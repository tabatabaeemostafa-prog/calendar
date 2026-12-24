package com.example.shamsicalendar.ui.prayer

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccessTime
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.shamsicalendar.domain.model.ShamsiDate
import com.example.shamsicalendar.domain.prayer.PrayerTime
import com.example.shamsicalendar.domain.util.DateUtils

/**
 * The «اوقات شرعی» accordion card shown directly below the selected-day
 * occasions card.
 *
 * [expectedDate] is the currently selected calendar date. Prayer times are
 * only rendered when [PrayerTimesState.selectedDate] matches it, preventing
 * stale times from a previously selected date from ever being shown.
 */
@Composable
fun PrayerTimesCard(
    state: PrayerTimesState,
    expectedDate: ShamsiDate,
    onToggleExpanded: () -> Unit,
    modifier: Modifier = Modifier
) {
    val isDataForExpectedDate = state.selectedDate == expectedDate
    val displayedDate = if (isDataForExpectedDate) state.selectedDate else expectedDate
    val isToday = displayedDate == state.today
    val dateText = DateUtils.fullShamsiDateText(displayedDate)
    val timesForDate = state.timesForDate(expectedDate)

    Card(
        modifier = modifier
            .fillMaxWidth()
            .testTag("prayer_times_card"),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
    ) {
        PrayerTimesAccordion(
            isExpanded = state.isExpanded,
            onToggle = onToggleExpanded,
            modifier = Modifier.testTag("prayer_times_accordion"),
            header = { expanded ->
                PrayerTimesHeader(
                    isExpanded = expanded,
                    cityName = state.selectedCity.name,
                    dateText = dateText,
                    isToday = isToday
                )
            },
            content = {
                PrayerTimesContent(
                    state = state,
                    isDataForExpectedDate = isDataForExpectedDate,
                    prayerTimes = timesForDate
                )
            }
        )
    }
}

@Composable
private fun PrayerTimesHeader(
    isExpanded: Boolean,
    cityName: String,
    dateText: String,
    isToday: Boolean
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("prayer_times_header")
            .padding(16.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        // In RTL, the first child is placed on the right.
        PrayerIconCircle(
            icon = Icons.Filled.AccessTime,
            tint = MaterialTheme.colorScheme.primary,
            size = 40
        )
        Spacer(modifier = Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = "اوقات شرعی",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary
                )
                if (isToday) {
                    Spacer(modifier = Modifier.width(8.dp))
                    PrayerTimesBadge(text = "امروز")
                }
            }
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = "$cityName • $dateText",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        Spacer(modifier = Modifier.width(8.dp))
        PrayerTimesArrow(isExpanded = isExpanded)
    }
}

@Composable
private fun PrayerTimesContent(
    state: PrayerTimesState,
    isDataForExpectedDate: Boolean,
    prayerTimes: List<PrayerTime>
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("prayer_times_content")
            .padding(start = 16.dp, end = 16.dp, bottom = 14.dp)
    ) {
        HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.35f))
        Spacer(modifier = Modifier.height(6.dp))

        when {
            state.errorMessage != null -> {
                Text(
                    text = state.errorMessage,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.error,
                    modifier = Modifier.padding(vertical = 12.dp)
                )
            }
            !isDataForExpectedDate || state.isLoading -> {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center
                ) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(20.dp),
                        strokeWidth = 2.dp,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Spacer(modifier = Modifier.width(10.dp))
                    Text(
                        text = "در حال محاسبه اوقات شرعی...",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            prayerTimes.isEmpty() -> {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 12.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "اطلاعات اوقات شرعی در دسترس نیست.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            else -> {
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    prayerTimes.forEachIndexed { index, prayer ->
                        PrayerTimeRow(
                            prayer = prayer,
                            isHighlighted = state.highlightedPrayer == prayer.name,
                            modifier = Modifier.testTag("prayer_time_${prayer.name.name}")
                        )
                        if (index < prayerTimes.lastIndex) {
                            HorizontalDivider(
                                modifier = Modifier.padding(horizontal = 8.dp),
                                color = MaterialTheme.colorScheme.outline.copy(alpha = 0.18f)
                            )
                        }
                    }
                }
            }
        }
    }
}
