package com.example.shamsicalendar.ui.calendar

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import com.example.shamsicalendar.data.repository.HolidayRepository
import com.example.shamsicalendar.domain.model.ShamsiDate
import com.example.shamsicalendar.domain.util.CalendarMonthCalculator
import com.example.shamsicalendar.domain.util.DateUtils
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.util.TimeZone

class CalendarViewModel(
    private val repository: HolidayRepository,
    private val timeZoneProvider: () -> TimeZone = { TimeZone.getDefault() }
) : ViewModel() {

    private val _uiState = MutableStateFlow(createInitialState())
    val uiState: StateFlow<CalendarUiState> = _uiState.asStateFlow()

    private fun createInitialState(): CalendarUiState {
        val today = DateUtils.todayShamsi(timeZoneProvider())
        return buildState(
            displayedYear = today.year,
            displayedMonth = today.month,
            selectedDate = today,
            today = today
        )
    }

    fun onPreviousMonth() {
        val s = _uiState.value
        val (y, m) = CalendarMonthCalculator.previousMonth(s.displayedYear, s.displayedMonth)
        val newSelected = adjustSelectedDay(s.selectedDate.dayOfMonth, y, m)
        _uiState.value = buildState(y, m, newSelected, s.today)
    }

    fun onNextMonth() {
        val s = _uiState.value
        val (y, m) = CalendarMonthCalculator.nextMonth(s.displayedYear, s.displayedMonth)
        val newSelected = adjustSelectedDay(s.selectedDate.dayOfMonth, y, m)
        _uiState.value = buildState(y, m, newSelected, s.today)
    }

    fun onToday() {
        val today = DateUtils.todayShamsi(timeZoneProvider())
        _uiState.value = buildState(today.year, today.month, today, today)
    }

    fun onSelectDate(date: ShamsiDate) {
        val s = _uiState.value
        // Only allow selecting days in the currently displayed month
        if (date.year != s.displayedYear || date.month != s.displayedMonth) return
        _uiState.value = buildState(s.displayedYear, s.displayedMonth, date, s.today)
    }

    fun refreshToday() {
        val s = _uiState.value
        val today = DateUtils.todayShamsi(timeZoneProvider())
        if (today != s.today) {
            // Keep displayed month but update today marker; if selected was today before, follow? keep selection.
            _uiState.value = buildState(s.displayedYear, s.displayedMonth, s.selectedDate, today)
        }
    }

    private fun buildState(
        displayedYear: Int,
        displayedMonth: Int,
        selectedDate: ShamsiDate,
        today: ShamsiDate
    ): CalendarUiState {
        val grid = CalendarMonthCalculator.buildMonthGrid(
            year = displayedYear,
            month = displayedMonth,
            today = today,
            eventsProvider = { repository.getEventsForDate(it) }
        )
        val selectedDay = grid.days.firstOrNull { it.isCurrentMonth && it.shamsiDate == selectedDate }
            ?: grid.days.firstOrNull { it.isCurrentMonth && it.shamsiDate.dayOfMonth == 1 }
        val resolvedSelected = selectedDay?.shamsiDate ?: selectedDate
        return CalendarUiState(
            displayedYear = displayedYear,
            displayedMonth = displayedMonth,
            today = today,
            selectedDate = resolvedSelected,
            monthDays = grid.days,
            selectedDay = selectedDay,
            hasEventsForSelectedYear = repository.isSupportedYear(displayedYear)
        )
    }

    private fun adjustSelectedDay(day: Int, year: Int, month: Int): ShamsiDate {
        val maxDay = com.example.shamsicalendar.domain.util.JalaliConverter.daysInJalaliMonth(year, month)
        return ShamsiDate(year, month, minOf(day, maxDay))
    }

    class Factory(private val repository: HolidayRepository) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            if (modelClass.isAssignableFrom(CalendarViewModel::class.java)) {
                return CalendarViewModel(repository) as T
            }
            throw IllegalArgumentException("Unknown ViewModel class: ${modelClass.name}")
        }
    }
}
