package com.example.shamsicalendar.ui.prayer

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import com.example.shamsicalendar.data.prayer.DefaultPrayerTimesRepository
import com.example.shamsicalendar.data.prayer.PrayerTimesPreferences
import com.example.shamsicalendar.data.prayer.PrayerTimesRepository
import com.example.shamsicalendar.data.prayer.SharedPreferencesPrayerTimesPreferences
import com.example.shamsicalendar.domain.model.ShamsiDate
import com.example.shamsicalendar.domain.prayer.PrayerCities
import com.example.shamsicalendar.domain.prayer.PrayerCity
import com.example.shamsicalendar.domain.prayer.PrayerTime
import com.example.shamsicalendar.domain.prayer.PrayerTimeName
import com.example.shamsicalendar.domain.util.DateUtils
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.util.Calendar
import java.util.TimeZone

/**
 * Manages the selected date/city, prayer times and accordion state.
 * Accordion state and the selected city are persisted locally through
 * [PrayerTimesPreferences] and restored when the ViewModel is recreated.
 */
class PrayerTimesViewModel(
    private val repository: PrayerTimesRepository,
    private val preferences: PrayerTimesPreferences,
    private val todayProvider: () -> ShamsiDate = { DateUtils.todayShamsi() },
    private val nowProvider: () -> Long = { System.currentTimeMillis() }
) : ViewModel() {

    private val initialToday = todayProvider()

    private val _state = MutableStateFlow(
        buildState(
            date = initialToday,
            today = initialToday,
            city = PrayerCities.getOrDefault(preferences.getSelectedCityId()),
            isExpanded = preferences.isExpanded()
        )
    )
    val state: StateFlow<PrayerTimesState> = _state.asStateFlow()

    fun onDateSelected(
        date: ShamsiDate,
        today: ShamsiDate = todayProvider()
    ) {
        val current = _state.value
        _state.value = buildState(
            date = date,
            today = today,
            city = current.selectedCity,
            isExpanded = current.isExpanded
        )
    }

    fun toggleExpanded() {
        setExpanded(!_state.value.isExpanded)
    }

    fun setExpanded(isExpanded: Boolean) {
        if (_state.value.isExpanded == isExpanded) return
        preferences.setExpanded(isExpanded)
        _state.value = _state.value.copy(isExpanded = isExpanded)
    }

    fun selectCity(city: PrayerCity) {
        preferences.setSelectedCityId(city.id)
        val current = _state.value
        _state.value = buildState(
            date = current.selectedDate,
            today = current.today,
            city = city,
            isExpanded = current.isExpanded
        )
    }

    private fun buildState(
        date: ShamsiDate,
        today: ShamsiDate,
        city: PrayerCity,
        isExpanded: Boolean
    ): PrayerTimesState {
        return try {
            val times = repository.getPrayerTimes(date, city)
            val highlighted = if (date == today) {
                nextPrayerName(times, city)
            } else {
                null
            }
            PrayerTimesState(
                selectedDate = date,
                today = today,
                selectedCity = city,
                prayerTimes = times,
                isExpanded = isExpanded,
                isLoading = false,
                errorMessage = null,
                highlightedPrayer = highlighted
            )
        } catch (_: Exception) {
            PrayerTimesState(
                selectedDate = date,
                today = today,
                selectedCity = city,
                prayerTimes = emptyList(),
                isExpanded = isExpanded,
                isLoading = false,
                errorMessage = "خطا در محاسبه اوقات شرعی",
                highlightedPrayer = null
            )
        }
    }

    private fun nextPrayerName(
        times: List<PrayerTime>,
        city: PrayerCity
    ): PrayerTimeName? {
        val calendar = Calendar.getInstance(TimeZone.getTimeZone(city.timeZoneId))
        calendar.timeInMillis = nowProvider()
        val nowMinutes = calendar.get(Calendar.HOUR_OF_DAY) * 60 + calendar.get(Calendar.MINUTE)
        return times.firstOrNull { it.time.toMinutesOfDay() >= nowMinutes }?.name
    }

    class Factory(private val context: Context) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            if (modelClass.isAssignableFrom(PrayerTimesViewModel::class.java)) {
                val appContext = context.applicationContext
                return PrayerTimesViewModel(
                    repository = DefaultPrayerTimesRepository(),
                    preferences = SharedPreferencesPrayerTimesPreferences(appContext)
                ) as T
            }
            throw IllegalArgumentException("Unknown ViewModel class: ${modelClass.name}")
        }
    }
}
