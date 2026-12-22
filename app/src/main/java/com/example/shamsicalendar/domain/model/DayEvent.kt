package com.example.shamsicalendar.domain.model

data class DayEvent(
    val title: String,
    val isOfficial: Boolean,
    val isHoliday: Boolean,
    val holidayType: HolidayType?
)

enum class HolidayType {
    OFFICIAL,
    WEEKLY
}

enum class DayStatus {
    WORKDAY,
    WEEKLY_HOLIDAY,
    OFFICIAL_HOLIDAY,
    OFFICIAL_AND_WEEKLY_HOLIDAY
}
