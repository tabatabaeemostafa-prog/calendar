package com.example.shamsicalendar.ui.prayer

import com.example.shamsicalendar.domain.model.ShamsiDate
import com.example.shamsicalendar.domain.prayer.PrayerCity
import com.example.shamsicalendar.domain.prayer.PrayerCities
import com.example.shamsicalendar.domain.prayer.PrayerTime
import com.example.shamsicalendar.domain.prayer.PrayerTimeName

/**
 * UI state for the prayer-times card.
 *
 * [selectedDate] is the date the current [prayerTimes] were computed for;
 * the UI uses it to make sure times from a previously selected date are never
 * displayed under another date.
 */
data class PrayerTimesState(
    val selectedDate: ShamsiDate,
    val today: ShamsiDate,
    val selectedCity: PrayerCity = PrayerCities.YAZD,
    val prayerTimes: List<PrayerTime> = emptyList(),
    val isExpanded: Boolean = false,
    val isLoading: Boolean = false,
    val errorMessage: String? = null,
    val highlightedPrayer: PrayerTimeName? = null
) {
    val isToday: Boolean
        get() = selectedDate == today

    /**
     * Returns prayer times only when they were computed for [expectedDate].
     * This guarantees the card never displays times from another date.
     */
    fun timesForDate(expectedDate: ShamsiDate): List<PrayerTime> {
        return if (selectedDate == expectedDate) prayerTimes else emptyList()
    }

    val showTodayBadge: Boolean
        get() = isToday

    val dateTitle: String
        get() = com.example.shamsicalendar.domain.util.DateUtils.fullShamsiDateText(selectedDate)
}
