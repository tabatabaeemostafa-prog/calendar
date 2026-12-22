package com.example.shamsicalendar.domain.model

data class CalendarDay(
    val shamsiDate: ShamsiDate,
    val gregorianDate: GregorianDate,
    val isCurrentMonth: Boolean,
    val isToday: Boolean,
    val isFriday: Boolean,
    val events: List<DayEvent> = emptyList()
) {
    val isHoliday: Boolean
        get() = isFriday || events.any { it.isHoliday }

    val isOfficialHoliday: Boolean
        get() = events.any { it.isHoliday && it.holidayType == HolidayType.OFFICIAL }

    val dayStatus: DayStatus
        get() = when {
            isOfficialHoliday && isFriday -> DayStatus.OFFICIAL_AND_WEEKLY_HOLIDAY
            isOfficialHoliday -> DayStatus.OFFICIAL_HOLIDAY
            isFriday -> DayStatus.WEEKLY_HOLIDAY
            else -> DayStatus.WORKDAY
        }
}
