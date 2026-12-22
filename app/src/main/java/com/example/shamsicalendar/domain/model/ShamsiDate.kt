package com.example.shamsicalendar.domain.model

/**
 * Represents a date in the Jalali (Shamsi) calendar.
 * @param year Jalali year, e.g. 1405
 * @param month Jalali month, 1..12 (1 = Farvardin)
 * @param dayOfMonth Jalali day of month, 1..31
 */
data class ShamsiDate(
    val year: Int,
    val month: Int,
    val dayOfMonth: Int
) : Comparable<ShamsiDate> {
    init {
        require(month in 1..12) { "Month must be between 1 and 12: $month" }
        require(dayOfMonth in 1..31) { "Day must be between 1 and 31: $dayOfMonth" }
    }

    override fun compareTo(other: ShamsiDate): Int {
        return when {
            year != other.year -> year.compareTo(other.year)
            month != other.month -> month.compareTo(other.month)
            else -> dayOfMonth.compareTo(other.dayOfMonth)
        }
    }

    fun key(): String = "%04d-%02d-%02d".format(year, month, dayOfMonth)
}
