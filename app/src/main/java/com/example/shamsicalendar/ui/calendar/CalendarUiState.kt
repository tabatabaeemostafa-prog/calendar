package com.example.shamsicalendar.ui.calendar

import com.example.shamsicalendar.domain.model.CalendarDay
import com.example.shamsicalendar.domain.model.ShamsiDate

data class CalendarUiState(
    val displayedYear: Int,
    val displayedMonth: Int,
    val today: ShamsiDate,
    val selectedDate: ShamsiDate,
    val monthDays: List<CalendarDay>,
    val selectedDay: CalendarDay?,
    val hasEventsForSelectedYear: Boolean
)
