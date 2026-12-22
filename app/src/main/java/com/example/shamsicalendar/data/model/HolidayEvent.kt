package com.example.shamsicalendar.data.model

/**
 * A holiday/occasion record stored in local JSON.
 *
 * @param year Jalali year
 * @param month Jalali month (1..12)
 * @param day Jalali day of month
 * @param title Event title in Persian
 * @param isOfficial Whether the occasion is an official calendar occasion
 * @param isHoliday Whether the day is a holiday (day off)
 * @param holidayType "official" for official holiday, "weekly" for weekly holiday, null if not a holiday
 * @param gregorianDate Optional Gregorian date string (YYYY-MM-DD) for reference
 */
data class HolidayEvent(
    val year: Int,
    val month: Int,
    val day: Int,
    val title: String,
    val isOfficial: Boolean,
    val isHoliday: Boolean,
    val holidayType: String?,
    val gregorianDate: String? = null
) {
    fun key(): String = "%04d-%02d-%02d".format(year, month, day)
}
