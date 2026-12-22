package com.example.shamsicalendar.domain.util

import com.example.shamsicalendar.domain.model.CalendarDay
import com.example.shamsicalendar.domain.model.GregorianDate
import com.example.shamsicalendar.domain.model.ShamsiDate
import com.example.shamsicalendar.domain.util.JalaliConverter.dayOfWeekIranian
import com.example.shamsicalendar.domain.util.JalaliConverter.daysInJalaliMonth
import com.example.shamsicalendar.domain.util.JalaliConverter.gregorianToJalali
import com.example.shamsicalendar.domain.util.JalaliConverter.jalaliToGregorian

object CalendarMonthCalculator {

    data class MonthGrid(
        val year: Int,
        val month: Int,
        val days: List<CalendarDay>
    ) {
        val rows: Int = (days.size + 6) / 7
    }

    /**
     * Builds a 7-column month grid starting on Saturday.
     * Includes leading/trailing days from adjacent months to fill complete weeks.
     */
    fun buildMonthGrid(
        year: Int,
        month: Int,
        today: ShamsiDate,
        eventsProvider: (ShamsiDate) -> List<com.example.shamsicalendar.domain.model.DayEvent>
    ): MonthGrid {
        val firstOfMonth = ShamsiDate(year, month, 1)
        val firstDow = dayOfWeekIranian(firstOfMonth) // 0=Sat
        val daysInMonth = daysInJalaliMonth(year, month)

        val prev = previousMonth(year, month)
        val daysInPrev = daysInJalaliMonth(prev.first, prev.second)

        val cells = mutableListOf<CalendarDay>()

        // Leading days from previous month
        for (i in firstDow - 1 downTo 0) {
            val d = daysInPrev - i
            val sh = ShamsiDate(prev.first, prev.second, d)
            cells.add(
                createDay(
                    shamsi = sh,
                    isCurrentMonth = false,
                    today = today,
                    eventsProvider = eventsProvider
                )
            )
        }

        // Current month days
        for (d in 1..daysInMonth) {
            val sh = ShamsiDate(year, month, d)
            cells.add(
                createDay(
                    shamsi = sh,
                    isCurrentMonth = true,
                    today = today,
                    eventsProvider = eventsProvider
                )
            )
        }

        // Trailing days from next month
        val next = nextMonth(year, month)
        val remainder = cells.size % 7
        val trailing = if (remainder == 0) 0 else 7 - remainder
        for (d in 1..trailing) {
            val sh = ShamsiDate(next.first, next.second, d)
            cells.add(
                createDay(
                    shamsi = sh,
                    isCurrentMonth = false,
                    today = today,
                    eventsProvider = eventsProvider
                )
            )
        }

        return MonthGrid(year = year, month = month, days = cells)
    }

    private fun createDay(
        shamsi: ShamsiDate,
        isCurrentMonth: Boolean,
        today: ShamsiDate,
        eventsProvider: (ShamsiDate) -> List<com.example.shamsicalendar.domain.model.DayEvent>
    ): CalendarDay {
        val greg = jalaliToGregorian(shamsi)
        val dow = dayOfWeekIranian(shamsi)
        return CalendarDay(
            shamsiDate = shamsi,
            gregorianDate = greg,
            isCurrentMonth = isCurrentMonth,
            isToday = shamsi == today,
            isFriday = dow == 6,
            events = eventsProvider(shamsi)
        )
    }

    fun previousMonth(year: Int, month: Int): Pair<Int, Int> {
        return if (month == 1) (year - 1) to 12 else year to (month - 1)
    }

    fun nextMonth(year: Int, month: Int): Pair<Int, Int> {
        return if (month == 12) (year + 1) to 1 else year to (month + 1)
    }
}
