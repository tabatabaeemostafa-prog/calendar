package com.example.shamsicalendar.domain.reminder

import com.example.shamsicalendar.data.reminder.RepeatUnit
import com.example.shamsicalendar.domain.model.ShamsiDate
import com.example.shamsicalendar.domain.model.TimeOfDay
import com.example.shamsicalendar.domain.util.DateUtils

object RepeatSummaryFormatter {

    const val NO_REPEAT = "بدون تکرار"

    fun format(
        repeatUnit: RepeatUnit?,
        repeatInterval: Int?,
        selectedWeekDays: List<Int>,
        endDate: ShamsiDate?,
        endTime: TimeOfDay?
    ): String {
        if (repeatUnit == null) return NO_REPEAT

        val untilPart = if (endDate != null) {
            val datePart = buildString {
                append(DateUtils.toPersianDigits(endDate.dayOfMonth))
                append(' ')
                append(DateUtils.persianMonthNames[endDate.month - 1])
                append(' ')
                append(DateUtils.toPersianDigits(endDate.year))
            }
            if (endTime != null) {
                "تا ساعت ${endTime.formatFa()} در تاریخ $datePart"
            } else {
                "تا $datePart"
            }
        } else {
            ""
        }
        val suffix = if (untilPart.isEmpty()) "" else " $untilPart"
        val interval = repeatInterval ?: 1

        return when (repeatUnit) {
            RepeatUnit.DAY -> "هر روز$suffix"
            RepeatUnit.MONTH -> "هر ماه$suffix"
            RepeatUnit.YEAR -> "هر سال$suffix"
            RepeatUnit.WEEK -> {
                val days = selectedWeekDays
                    .filter { it in 0..6 }
                    .distinct()
                    .sorted()
                    .map { DateUtils.persianWeekDayNames[it] }
                if (days.isEmpty()) {
                    "هر هفته$suffix"
                } else {
                    "هر هفته در ${joinPersian(days)}$suffix"
                }
            }
            RepeatUnit.HOUR -> "هر ${DateUtils.toPersianDigits(interval)} ساعت$suffix"
            RepeatUnit.MINUTE -> "هر ${DateUtils.toPersianDigits(interval)} دقیقه$suffix"
        }
    }

    fun joinPersian(items: List<String>): String = when (items.size) {
        0 -> ""
        1 -> items[0]
        2 -> "${items[0]} و ${items[1]}"
        else -> items.dropLast(1).joinToString("، ") + " و " + items.last()
    }
}
