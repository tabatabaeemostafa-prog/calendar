package com.example.shamsicalendar.domain.model

/**
 * Represents a Gregorian date.
 * @param year Gregorian year, e.g. 2026
 * @param month Gregorian month, 1..12 (1 = January)
 * @param dayOfMonth Gregorian day of month, 1..31
 */
data class GregorianDate(
    val year: Int,
    val month: Int,
    val dayOfMonth: Int
) {
    fun key(): String = "%04d-%02d-%02d".format(year, month, dayOfMonth)
}
