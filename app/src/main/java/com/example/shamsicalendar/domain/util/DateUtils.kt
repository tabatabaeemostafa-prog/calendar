package com.example.shamsicalendar.domain.util

import com.example.shamsicalendar.domain.model.GregorianDate
import com.example.shamsicalendar.domain.model.ShamsiDate
import java.util.Calendar
import java.util.TimeZone

object DateUtils {

    val persianWeekDayNames = listOf(
        "شنبه",
        "یکشنبه",
        "دوشنبه",
        "سه‌شنبه",
        "چهارشنبه",
        "پنجشنبه",
        "جمعه"
    )

    val persianWeekDayShortNames = listOf("ش", "ی", "د", "س", "چ", "پ", "ج")

    val persianMonthNames = listOf(
        "فروردین",
        "اردیبهشت",
        "خرداد",
        "تیر",
        "مرداد",
        "شهریور",
        "مهر",
        "آبان",
        "آذر",
        "دی",
        "بهمن",
        "اسفند"
    )

    val gregorianMonthNamesFa = listOf(
        "ژانویه",
        "فوریه",
        "مارس",
        "آوریل",
        "مه",
        "ژوئن",
        "ژوئیه",
        "اوت",
        "سپتامبر",
        "اکتبر",
        "نوامبر",
        "دسامبر"
    )

    private val persianDigits = charArrayOf('۰', '۱', '۲', '۳', '۴', '۵', '۶', '۷', '۸', '۹')

    fun toPersianDigits(value: Int): String = toPersianDigits(value.toString())

    fun toPersianDigits(value: String): String {
        val sb = StringBuilder(value.length)
        for (ch in value) {
            sb.append(
                when (ch) {
                    in '0'..'9' -> persianDigits[ch - '0']
                    '-' -> '−'
                    else -> ch
                }
            )
        }
        return sb.toString()
    }

    fun toEnglishDigits(value: Int): String = value.toString()

    fun monthYearTitle(year: Int, month: Int): String {
        return "${persianMonthNames[month - 1]} ${toPersianDigits(year)}"
    }

    fun fullShamsiDateText(date: ShamsiDate): String {
        val dayName = persianWeekDayNames[JalaliConverter.dayOfWeekIranian(date)]
        return "$dayName ${toPersianDigits(date.dayOfMonth)} ${persianMonthNames[date.month - 1]} ${toPersianDigits(date.year)}"
    }

    fun fullGregorianDateText(date: GregorianDate): String {
        val monthName = gregorianMonthNamesFa[date.month - 1]
        return "${toPersianDigits(date.dayOfMonth)} $monthName ${toPersianDigits(date.year)}"
    }

    fun todayGregorian(timeZone: TimeZone = TimeZone.getDefault()): GregorianDate {
        val cal = Calendar.getInstance(timeZone)
        return GregorianDate(
            year = cal.get(Calendar.YEAR),
            month = cal.get(Calendar.MONTH) + 1,
            dayOfMonth = cal.get(Calendar.DAY_OF_MONTH)
        )
    }

    fun todayShamsi(timeZone: TimeZone = TimeZone.getDefault()): ShamsiDate {
        return JalaliConverter.gregorianToJalali(todayGregorian(timeZone))
    }
}
