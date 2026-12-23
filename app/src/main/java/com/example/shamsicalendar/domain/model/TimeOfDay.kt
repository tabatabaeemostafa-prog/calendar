package com.example.shamsicalendar.domain.model

import com.example.shamsicalendar.domain.util.DateUtils

/**
 * A 24-hour time of day.
 * @param hour 0..23
 * @param minute 0..59
 */
data class TimeOfDay(
    val hour: Int,
    val minute: Int
) : Comparable<TimeOfDay> {
    init {
        require(hour in 0..23) { "Hour must be between 0 and 23: $hour" }
        require(minute in 0..59) { "Minute must be between 0 and 59: $minute" }
    }

    fun toMinutesOfDay(): Int = hour * 60 + minute

    fun formatFa(): String {
        return DateUtils.toPersianDigits("%02d:%02d".format(hour, minute))
    }

    override fun compareTo(other: TimeOfDay): Int {
        return toMinutesOfDay().compareTo(other.toMinutesOfDay())
    }

    companion object {
        const val MINUTE_STEP = 5
        val HOUR_OPTIONS: List<Int> = (0..23).toList()
        val MINUTE_OPTIONS: List<Int> = (0..55 step MINUTE_STEP).toList()
    }
}
